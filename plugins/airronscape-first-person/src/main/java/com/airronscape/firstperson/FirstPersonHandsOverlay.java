package com.airronscape.firstperson;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.EquipmentInventorySlot;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemComposition;
import net.runelite.api.ItemContainer;
import net.runelite.api.Player;
import net.runelite.api.gameval.InventoryID;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.util.AsyncBufferedImage;

public class FirstPersonHandsOverlay extends Overlay
{
	private static final Color INK_COLOR = new Color(20, 17, 24, 240);
	private static final Color HIGHLIGHT_COLOR = new Color(255, 255, 255, 42);

	private final Client client;
	private final FirstPersonPlugin plugin;
	private final FirstPersonConfig config;
	private final ItemManager itemManager;

	private long lastFrameNanos = 0L;
	private double idlePhase = 0.0;
	private double walkPhase = 0.0;
	private double smoothedSpeed = 0.0;
	private double smoothedStrafe = 0.0;

	private int lastAnimationId = -1;
	private double swingProgress = 1.0;

	private int cachedWeaponId = -1;
	private AsyncBufferedImage cachedWeaponImage;
	private BufferedImage cachedWeaponOutline;
	private boolean cachedWeaponIs2H;

	private int cachedShieldId = -1;
	private AsyncBufferedImage cachedShieldImage;
	private BufferedImage cachedShieldOutline;

	private int cachedBodyId = -1;
	private Color sampledSleeveColor;
	private int cachedGlovesId = -1;
	private Color sampledGloveColor;

	@Inject
	public FirstPersonHandsOverlay(
		Client client,
		FirstPersonPlugin plugin,
		FirstPersonConfig config,
		ItemManager itemManager
	)
	{
		this.client = client;
		this.plugin = plugin;
		this.config = config;
		this.itemManager = itemManager;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.UNDER_WIDGETS);
	}

	@Override
	public Dimension render(Graphics2D g)
	{
		if (!plugin.isActive() || !config.showFirstPersonArms())
		{
			return null;
		}
		if (client.getGameState() != GameState.LOGGED_IN)
		{
			return null;
		}
		Player localPlayer = client.getLocalPlayer();
		if (localPlayer == null)
		{
			return null;
		}

		int vx = client.getViewportXOffset();
		int vy = client.getViewportYOffset();
		int vw = client.getViewportWidth();
		int vh = client.getViewportHeight();
		if (vw <= 100 || vh <= 100)
		{
			return null;
		}

		updateMotionState(localPlayer);
		refreshEquippedGear();

		Shape prevClip = g.getClip();
		AffineTransform prevTransform = g.getTransform();

		try
		{
			g.clipRect(vx, vy, vw, vh);
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

			double scale = Math.max(0.45, Math.min(2.2, (vh / 600.0) * (config.armsScale() / 100.0)));
			boolean ink = config.cartoonInkOutlines();

			Color[] palette = resolveArmPalette();
			Color sleeveLight = palette[0];
			Color sleeveShadow = palette[1];
			Color cuffColor = palette[2];
			Color handLight = palette[3];
			Color handShadow = palette[4];

			double speedFactor = Math.min(1.0, smoothedSpeed / 9.0);
			double idleBob = Math.sin(idlePhase) * 3.2;
			double walkBobX = Math.cos(walkPhase) * 11.0 * speedFactor;
			double walkBobY = Math.abs(Math.sin(walkPhase)) * 15.0 * speedFactor;

			// Strafe tilt & sway when running left or right relative to camera look
			double strafeNorm = Math.max(-1.0, Math.min(1.0, smoothedStrafe / 8.0));
			double strafeShiftX = -strafeNorm * 18.0;
			double strafeRot = strafeNorm * 0.14;

			// Action / attack / skilling swing curve
			double swingX = 0.0;
			double swingY = 0.0;
			double swingRot = 0.0;
			double leftBraceX = 0.0;
			double leftBraceY = 0.0;
			double leftBraceRot = 0.0;
			if (swingProgress < 1.0)
			{
				double t = swingProgress;
				if (t < 0.22)
				{
					double p = t / 0.22;
					swingX = 10.0 * p;
					swingY = -16.0 * p;
					swingRot = 0.18 * p;
				}
				else if (t < 0.56)
				{
					double p = (t - 0.22) / 0.34;
					double ease = Math.sin(p * Math.PI * 0.5);
					swingX = 10.0 - 54.0 * ease;
					swingY = -16.0 + 44.0 * ease;
					swingRot = 0.18 - 0.72 * ease;
				}
				else
				{
					double p = (t - 0.56) / 0.44;
					double ease = 1.0 - p;
					swingX = -44.0 * ease;
					swingY = 28.0 * ease;
					swingRot = -0.54 * ease;
				}
				double brace = Math.sin(t * Math.PI);
				leftBraceX = 12.0 * brace;
				leftBraceY = -10.0 * brace;
				leftBraceRot = 0.11 * brace;
			}

			// Left Arm (off-hand / shield / 2H support)
			boolean hasShield = cachedShieldId > 0 && cachedShieldImage != null;
			double leftAnchorX = vx + vw * (hasShield ? 0.17 : (cachedWeaponIs2H ? 0.24 : 0.15));
			double leftAnchorY = vy + vh + (hasShield ? 10.0 : (cachedWeaponIs2H ? 34.0 : 28.0)) * scale;
			AffineTransform leftTx = new AffineTransform(prevTransform);
			leftTx.translate(
				leftAnchorX + (-walkBobX * 0.75 + strafeShiftX + leftBraceX) * scale,
				leftAnchorY + (idleBob + walkBobY * 0.75 + leftBraceY) * scale
			);
			leftTx.scale(scale, scale);
			leftTx.rotate(strafeRot * 0.85 + leftBraceRot + (cachedWeaponIs2H && !hasShield ? 0.16 : 0.0));
			g.setTransform(leftTx);
			drawLeftArmAndShield(g, sleeveLight, sleeveShadow, cuffColor, handLight, handShadow, ink, hasShield);

			// Right Arm (main hand / weapon)
			double rightAnchorX = vx + vw * 0.83;
			double rightAnchorY = vy + vh + 8.0 * scale;
			AffineTransform rightTx = new AffineTransform(prevTransform);
			rightTx.translate(
				rightAnchorX + (walkBobX + strafeShiftX + swingX) * scale,
				rightAnchorY + (idleBob + walkBobY + swingY) * scale
			);
			rightTx.scale(scale, scale);
			rightTx.rotate(strafeRot + swingRot);
			g.setTransform(rightTx);
			drawRightArmAndWeapon(g, sleeveLight, sleeveShadow, cuffColor, handLight, handShadow, ink);
		}
		finally
		{
			g.setTransform(prevTransform);
			g.setClip(prevClip);
		}

		return null;
	}

	private void updateMotionState(Player localPlayer)
	{
		long now = System.nanoTime();
		double dt = lastFrameNanos == 0L ? 0.016 : (now - lastFrameNanos) / 1_000_000_000.0;
		lastFrameNanos = now;
		dt = Math.max(0.001, Math.min(0.05, dt));

		idlePhase += dt * 2.1;

		double instSpeed = plugin.getPlayerMoveSpeed();
		double instStrafe = plugin.getPlayerStrafeSpeed();
		double lerp = Math.min(1.0, dt * 11.0);
		smoothedSpeed += (instSpeed - smoothedSpeed) * lerp;
		smoothedStrafe += (instStrafe - smoothedStrafe) * lerp;

		if (smoothedSpeed > 0.35)
		{
			double speedFactor = Math.min(1.0, smoothedSpeed / 9.0);
			walkPhase += dt * (7.2 + speedFactor * 4.8);
		}

		int anim = localPlayer.getAnimation();
		if (anim != -1 && (anim != lastAnimationId || swingProgress >= 0.98))
		{
			swingProgress = 0.0;
		}
		lastAnimationId = anim;

		if (swingProgress < 1.0)
		{
			swingProgress = Math.min(1.0, swingProgress + dt / 0.42);
		}
	}

	private void refreshEquippedGear()
	{
		ItemContainer worn = client.getItemContainer(InventoryID.WORN);
		int weaponId = getEquippedId(worn, EquipmentInventorySlot.WEAPON);
		int shieldId = getEquippedId(worn, EquipmentInventorySlot.SHIELD);
		int bodyId = getEquippedId(worn, EquipmentInventorySlot.BODY);
		int glovesId = getEquippedId(worn, EquipmentInventorySlot.GLOVES);

		if (weaponId != cachedWeaponId)
		{
			cachedWeaponId = weaponId;
			cachedWeaponOutline = null;
			cachedWeaponIs2H = false;
			if (weaponId > 0)
			{
				cachedWeaponImage = itemManager.getImage(weaponId);
				ItemComposition comp = itemManager.getItemComposition(weaponId);
				cachedWeaponIs2H = comp != null && isTwoHandedName(comp.getName());
			}
			else
			{
				cachedWeaponImage = null;
			}
		}
		if (cachedWeaponImage != null && cachedWeaponOutline == null && isImageLoaded(cachedWeaponImage))
		{
			cachedWeaponOutline = buildInkSilhouette(cachedWeaponImage);
		}

		if (shieldId != cachedShieldId)
		{
			cachedShieldId = shieldId;
			cachedShieldOutline = null;
			cachedShieldImage = shieldId > 0 ? itemManager.getImage(shieldId) : null;
		}
		if (cachedShieldImage != null && cachedShieldOutline == null && isImageLoaded(cachedShieldImage))
		{
			cachedShieldOutline = buildInkSilhouette(cachedShieldImage);
		}

		if (bodyId != cachedBodyId)
		{
			cachedBodyId = bodyId;
			sampledSleeveColor = null;
		}
		if (bodyId > 0 && sampledSleeveColor == null && config.armStyle().isSampleEquipment())
		{
			AsyncBufferedImage img = itemManager.getImage(bodyId);
			if (isImageLoaded(img))
			{
				sampledSleeveColor = sampleDominantColor(img);
			}
		}

		if (glovesId != cachedGlovesId)
		{
			cachedGlovesId = glovesId;
			sampledGloveColor = null;
		}
		if (glovesId > 0 && sampledGloveColor == null && config.armStyle().isSampleEquipment())
		{
			AsyncBufferedImage img = itemManager.getImage(glovesId);
			if (isImageLoaded(img))
			{
				sampledGloveColor = sampleDominantColor(img);
			}
		}
	}

	private Color[] resolveArmPalette()
	{
		ArmStyle style = config.armStyle();
		Color sleeveLight = style.getSleeveLight();
		Color sleeveShadow = style.getSleeveShadow();
		Color cuff = style.getCuffColor();
		Color handLight = style.getHandLight();
		Color handShadow = style.getHandShadow();

		if (style.isSampleEquipment())
		{
			if (sampledSleeveColor != null)
			{
				sleeveLight = sampledSleeveColor;
				sleeveShadow = darken(sampledSleeveColor, 0.70);
				cuff = darken(sampledSleeveColor, 0.52);
			}
			if (sampledGloveColor != null)
			{
				handLight = sampledGloveColor;
				handShadow = darken(sampledGloveColor, 0.72);
			}
		}

		return new Color[] {sleeveLight, sleeveShadow, cuff, handLight, handShadow};
	}

	private void drawRightArmAndWeapon(
		Graphics2D g,
		Color sleeveLight,
		Color sleeveShadow,
		Color cuffColor,
		Color handLight,
		Color handShadow,
		boolean ink
	)
	{
		// Draw equipped weapon behind fingers, anchored in the grip
		if (cachedWeaponId > 0 && cachedWeaponImage != null)
		{
			drawEquipmentSprite(g, cachedWeaponImage, cachedWeaponOutline, -64, -196, 132, 132, -0.32, ink);
		}

		// Forearm sleeve (bottom-right angling up-left toward grip)
		Path2D sleeve = new Path2D.Double();
		sleeve.moveTo(68, 42);
		sleeve.lineTo(14, -76);
		sleeve.lineTo(-42, -52);
		sleeve.lineTo(-6, 56);
		sleeve.closePath();

		Path2D sleeveShade = new Path2D.Double();
		sleeveShade.moveTo(68, 42);
		sleeveShade.lineTo(14, -76);
		sleeveShade.lineTo(-8, -66);
		sleeveShade.lineTo(32, 48);
		sleeveShade.closePath();

		drawCelShape(g, sleeve, sleeveShade, sleeveLight, sleeveShadow, ink, 3.2f);

		// Bracer / cuff band
		Path2D cuff = new Path2D.Double();
		cuff.moveTo(18, -68);
		cuff.lineTo(4, -96);
		cuff.lineTo(-50, -72);
		cuff.lineTo(-36, -44);
		cuff.closePath();
		drawCelShape(g, cuff, null, cuffColor, cuffColor, ink, 2.8f);

		// Hand / fist gripping weapon
		RoundRectangle2D fist = new RoundRectangle2D.Double(-52, -124, 52, 46, 18, 18);
		RoundRectangle2D fistShade = new RoundRectangle2D.Double(-22, -122, 22, 42, 12, 12);
		drawCelShape(g, fist, fistShade, handLight, handShadow, ink, 3.0f);

		// Knuckle lines & thumb wrap
		RoundRectangle2D thumb = new RoundRectangle2D.Double(-58, -108, 22, 16, 10, 10);
		drawCelShape(g, thumb, null, handLight, handShadow, ink, 2.6f);
	}

	private void drawLeftArmAndShield(
		Graphics2D g,
		Color sleeveLight,
		Color sleeveShadow,
		Color cuffColor,
		Color handLight,
		Color handShadow,
		boolean ink,
		boolean hasShield
	)
	{
		// Forearm sleeve (bottom-left angling up-right)
		Path2D sleeve = new Path2D.Double();
		sleeve.moveTo(-66, 42);
		sleeve.lineTo(-14, -74);
		sleeve.lineTo(42, -50);
		sleeve.lineTo(6, 56);
		sleeve.closePath();

		Path2D sleeveShade = new Path2D.Double();
		sleeveShade.moveTo(-66, 42);
		sleeveShade.lineTo(-14, -74);
		sleeveShade.lineTo(8, -64);
		sleeveShade.lineTo(-30, 48);
		sleeveShade.closePath();

		drawCelShape(g, sleeve, sleeveShade, sleeveLight, sleeveShadow, ink, 3.2f);

		// Bracer / cuff
		Path2D cuff = new Path2D.Double();
		cuff.moveTo(-18, -66);
		cuff.lineTo(-4, -94);
		cuff.lineTo(50, -70);
		cuff.lineTo(36, -42);
		cuff.closePath();
		drawCelShape(g, cuff, null, cuffColor, cuffColor, ink, 2.8f);

		// Off-hand fist
		RoundRectangle2D fist = new RoundRectangle2D.Double(0, -120, 50, 44, 18, 18);
		RoundRectangle2D fistShade = new RoundRectangle2D.Double(0, -118, 20, 40, 12, 12);
		drawCelShape(g, fist, fistShade, handLight, handShadow, ink, 3.0f);

		// Draw equipped shield / defender / book in front of forearm
		if (hasShield)
		{
			drawEquipmentSprite(g, cachedShieldImage, cachedShieldOutline, -28, -182, 128, 128, 0.16, ink);
		}
	}

	private void drawCelShape(
		Graphics2D g,
		Shape mainShape,
		Shape shadowShape,
		Color light,
		Color shadow,
		boolean ink,
		float strokeWidth
	)
	{
		g.setColor(light);
		g.fill(mainShape);

		if (shadowShape != null)
		{
			Shape oldClip = g.getClip();
			g.clip(mainShape);
			g.setColor(shadow);
			g.fill(shadowShape);
			g.setColor(HIGHLIGHT_COLOR);
			g.setStroke(new BasicStroke(2.0f));
			g.draw(mainShape);
			g.setClip(oldClip);
		}

		if (ink)
		{
			g.setColor(INK_COLOR);
			g.setStroke(new BasicStroke(strokeWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			g.draw(mainShape);
		}
	}

	private void drawEquipmentSprite(
		Graphics2D g,
		BufferedImage img,
		BufferedImage outline,
		int x,
		int y,
		int w,
		int h,
		double rotation,
		boolean ink
	)
	{
		AffineTransform saved = g.getTransform();
		Object savedInterp = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
		try
		{
			g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
			g.rotate(rotation, x + w * 0.5, y + h * 0.5);

			if (ink && outline != null)
			{
				int o = 3;
				g.drawImage(outline, x - o, y, w, h, null);
				g.drawImage(outline, x + o, y, w, h, null);
				g.drawImage(outline, x, y - o, w, h, null);
				g.drawImage(outline, x, y + o, w, h, null);
			}
			g.drawImage(img, x, y, w, h, null);
		}
		finally
		{
			g.setTransform(saved);
			if (savedInterp != null)
			{
				g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, savedInterp);
			}
		}
	}

	private static int getEquippedId(ItemContainer worn, EquipmentInventorySlot slot)
	{
		if (worn == null)
		{
			return -1;
		}
		Item item = worn.getItem(slot.getSlotIdx());
		return item != null ? item.getId() : -1;
	}

	private static boolean isImageLoaded(BufferedImage img)
	{
		if (img == null || img.getWidth() <= 0 || img.getHeight() <= 0)
		{
			return false;
		}
		for (int y = 0; y < img.getHeight(); y += 2)
		{
			for (int x = 0; x < img.getWidth(); x += 2)
			{
				if (((img.getRGB(x, y) >>> 24) & 0xFF) > 20)
				{
					return true;
				}
			}
		}
		return false;
	}

	private static BufferedImage buildInkSilhouette(BufferedImage src)
	{
		int w = src.getWidth();
		int h = src.getHeight();
		BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		int inkRgb = INK_COLOR.getRGB();
		for (int y = 0; y < h; y++)
		{
			for (int x = 0; x < w; x++)
			{
				if (((src.getRGB(x, y) >>> 24) & 0xFF) > 40)
				{
					out.setRGB(x, y, inkRgb);
				}
			}
		}
		return out;
	}

	private static Color sampleDominantColor(BufferedImage src)
	{
		long rSum = 0;
		long gSum = 0;
		long bSum = 0;
		int count = 0;
		for (int y = 0; y < src.getHeight(); y++)
		{
			for (int x = 0; x < src.getWidth(); x++)
			{
				int argb = src.getRGB(x, y);
				int a = (argb >>> 24) & 0xFF;
				if (a < 140)
				{
					continue;
				}
				int r = (argb >>> 16) & 0xFF;
				int g = (argb >>> 8) & 0xFF;
				int b = argb & 0xFF;
				// Skip pure black outlines
				if (r + g + b < 45)
				{
					continue;
				}
				rSum += r;
				gSum += g;
				bSum += b;
				count++;
			}
		}
		if (count < 8)
		{
			return null;
		}
		return new Color(
			(int) (rSum / count),
			(int) (gSum / count),
			(int) (bSum / count)
		);
	}

	private static Color darken(Color c, double factor)
	{
		return new Color(
			Math.max(0, (int) Math.round(c.getRed() * factor)),
			Math.max(0, (int) Math.round(c.getGreen() * factor)),
			Math.max(0, (int) Math.round(c.getBlue() * factor))
		);
	}

	private static boolean isTwoHandedName(String name)
	{
		if (name == null)
		{
			return false;
		}
		String lower = name.toLowerCase();
		return lower.contains("2h")
			|| lower.contains("godsword")
			|| lower.contains("shortbow")
			|| lower.contains("longbow")
			|| lower.contains("dark bow")
			|| lower.contains("twisted bow")
			|| lower.contains("crystal bow")
			|| lower.contains("bow of faerdhinen")
			|| lower.contains("halberd")
			|| lower.contains("scythe")
			|| lower.contains("maul")
			|| lower.contains("greataxe")
			|| lower.contains("bulwark")
			|| lower.contains("bludgeon")
			|| lower.contains("claws");
	}
}
