package com.airronscape.sailing;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayPriority;

public class SailingArrowOverlay extends Overlay
{
	private static final Color PANEL_BG = new Color(11, 16, 32, 210);
	private static final Color PANEL_BORDER = new Color(40, 58, 98, 220);
	private static final Color TEXT_PRIMARY = new Color(237, 242, 255);
	private static final Color TEXT_MUTED = new Color(156, 174, 212);
	private static final Color WARN_BG = new Color(110, 26, 26, 225);
	private static final Color WARN_BORDER = new Color(255, 96, 96, 235);
	private static final Color CAUTION_BG = new Color(96, 68, 18, 225);
	private static final Color CAUTION_BORDER = new Color(245, 184, 65, 235);

	private static final String[] CARDINALS = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};

	private final Client client;
	private final SailingNavigatorPlugin plugin;
	private final SailingNavigatorConfig config;

	@Inject
	private SailingArrowOverlay(Client client, SailingNavigatorPlugin plugin, SailingNavigatorConfig config)
	{
		this.client = client;
		this.plugin = plugin;
		this.config = config;
		setPosition(OverlayPosition.TOP_CENTER);
		setPriority(OverlayPriority.HIGH);
	}

	@Override
	public Dimension render(Graphics2D g)
	{
		if (!config.showArrowOverlay())
		{
			return null;
		}

		WorldPoint target = plugin.getActiveWaypoint();
		WorldPoint playerPos = plugin.getPlayerOverworldLocation();
		if (target == null || playerPos == null)
		{
			return null;
		}

		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

		int dx = target.getX() - playerPos.getX();
		int dy = target.getY() - playerPos.getY();
		int distance = (int) Math.round(Math.hypot(dx, dy));

		// Compass bearing clockwise from North (0 = N, PI/2 = E, PI = S, -PI/2 = W)
		double bearingRad = Math.atan2(dx, dy);
		// RuneLite cameraYaw is JAU14 (0..16383): 0 = N, 4096 = W, 8192 = S, 12288 = E
		double cameraRad = client.getCameraYaw() * (2.0 * Math.PI / 16384.0);
		double screenAngleRad = bearingRad + cameraRad;

		String heading = toCardinal(bearingRad);
		int wpNum = plugin.getActiveWaypointIndex() + 1;
		int wpTotal = plugin.getWaypoints().size();

		SailingData.HazardZone activeHazard = SailingData.findActiveHazardAt(
			playerPos, plugin.getSailingLevel(), plugin.getCombatLevel());

		int dialSize = config.arrowSize();
		boolean showDetails = config.showHudDetails();

		int boxWidth = Math.max(dialSize + 28, showDetails ? 210 : dialSize + 20);
		int boxHeight = dialSize + 22;
		if (showDetails)
		{
			boxHeight += 44;
		}
		if (activeHazard != null)
		{
			boxHeight += 28;
		}

		// Panel background
		g.setColor(PANEL_BG);
		g.fillRoundRect(0, 0, boxWidth, boxHeight, 10, 10);
		g.setColor(PANEL_BORDER);
		g.setStroke(new BasicStroke(1.5f));
		g.drawRoundRect(0, 0, boxWidth - 1, boxHeight - 1, 10, 10);

		// Circular compass dial
		int cx = boxWidth / 2;
		int cy = 12 + dialSize / 2;
		int radius = dialSize / 2 - 2;

		g.setColor(new Color(18, 28, 52, 230));
		g.fillOval(cx - radius, cy - radius, radius * 2, radius * 2);
		g.setColor(new Color(55, 80, 130, 220));
		g.setStroke(new BasicStroke(1.8f));
		g.drawOval(cx - radius, cy - radius, radius * 2, radius * 2);

		// Rotated vector arrow pointing toward waypoint relative to camera
		AffineTransform oldTx = g.getTransform();
		g.translate(cx, cy);
		g.rotate(screenAngleRad);

		int tipY = -(radius - 7);
		int tailY = radius - 10;
		int wingX = Math.max(10, (int) (radius * 0.48));
		int notchY = (int) (radius * 0.25);

		Polygon arrow = new Polygon(
			new int[]{0, wingX, 0, -wingX},
			new int[]{tipY, tailY, notchY, tailY},
			4
		);

		g.setColor(config.arrowColor());
		g.fillPolygon(arrow);
		g.setColor(TEXT_PRIMARY);
		g.setStroke(new BasicStroke(1.4f));
		g.drawPolygon(arrow);
		g.setTransform(oldTx);

		int nextY = dialSize + 24;

		if (showDetails)
		{
			g.setFont(new Font("SansSerif", Font.BOLD, 12));
			String line1 = "WP " + wpNum + "/" + wpTotal + "  |  " + distance + " tiles  |  " + heading;
			FontMetrics fm1 = g.getFontMetrics();
			g.setColor(TEXT_PRIMARY);
			g.drawString(line1, (boxWidth - fm1.stringWidth(line1)) / 2, nextY + 6);

			g.setFont(new Font("SansSerif", Font.PLAIN, 11));
			String line2 = "Target (" + target.getX() + ", " + target.getY() + ")";
			FontMetrics fm2 = g.getFontMetrics();
			g.setColor(TEXT_MUTED);
			g.drawString(line2, (boxWidth - fm2.stringWidth(line2)) / 2, nextY + 23);

			nextY += 36;
		}

		if (activeHazard != null)
		{
			SailingData.RiskLevel risk = activeHazard.evaluateRisk(plugin.getSailingLevel(), plugin.getCombatLevel());
			boolean isAvoid = risk == SailingData.RiskLevel.AVOID;
			g.setColor(isAvoid ? WARN_BG : CAUTION_BG);
			g.fillRoundRect(8, nextY, boxWidth - 16, 22, 5, 5);
			g.setColor(isAvoid ? WARN_BORDER : CAUTION_BORDER);
			g.drawRoundRect(8, nextY, boxWidth - 16, 22, 5, 5);

			g.setFont(new Font("SansSerif", Font.BOLD, 10));
			String alert = (isAvoid ? "AVOID: " : "CAUTION: ") + activeHazard.name;
			FontMetrics fm = g.getFontMetrics();
			if (fm.stringWidth(alert) > boxWidth - 24)
			{
				alert = (isAvoid ? "AVOID: " : "CAUTION: ") + activeHazard.hazardType;
			}
			g.setColor(TEXT_PRIMARY);
			g.drawString(alert, (boxWidth - fm.stringWidth(alert)) / 2, nextY + 15);
		}

		return new Dimension(boxWidth, boxHeight);
	}

	private static String toCardinal(double bearingRad)
	{
		double deg = Math.toDegrees(bearingRad);
		if (deg < 0)
		{
			deg += 360.0;
		}
		int idx = (int) Math.round(deg / 45.0) % 8;
		return CARDINALS[idx];
	}
}
