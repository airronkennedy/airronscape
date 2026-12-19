package com.airronscape.firstperson;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

public class FirstPersonCrosshairOverlay extends Overlay
{
	private static final Color SHADOW_COLOR = new Color(10, 12, 16, 200);
	private static final Color SHADOW_DIM = new Color(10, 12, 16, 95);
	private static final Color IDLE_COLOR = new Color(242, 246, 252, 215);
	private static final Color IDLE_DIM = new Color(242, 246, 252, 105);
	private static final Color TARGET_COLOR = new Color(255, 214, 102, 245);

	private static final Color PROMPT_BG = new Color(14, 18, 24, 210);
	private static final Color PROMPT_BORDER = new Color(255, 214, 102, 200);
	private static final Color PROMPT_OPTION_COLOR = new Color(255, 224, 130);
	private static final Color PROMPT_TARGET_COLOR = new Color(244, 248, 252);
	private static final Font PROMPT_FONT = new Font("SansSerif", Font.BOLD, 12);

	private final Client client;
	private final FirstPersonPlugin plugin;
	private final FirstPersonConfig config;

	@Inject
	public FirstPersonCrosshairOverlay(
		Client client,
		FirstPersonPlugin plugin,
		FirstPersonConfig config
	)
	{
		this.client = client;
		this.plugin = plugin;
		this.config = config;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.UNDER_WIDGETS);
		setPriority(Overlay.PRIORITY_HIGH);
	}

	@Override
	public Dimension render(Graphics2D g)
	{
		if (!plugin.isActive() || !config.showCrosshair() || client.getGameState() != GameState.LOGGED_IN)
		{
			return null;
		}

		int vw = client.getViewportWidth();
		int vh = client.getViewportHeight();
		if (vw <= 100 || vh <= 100)
		{
			return null;
		}

		int cx = client.getViewportXOffset() + vw / 2;
		int cy = client.getViewportYOffset() + vh / 2;

		FirstPersonPlugin.CrosshairState state = plugin.getCrosshairState();
		boolean engaged = state.hasTarget && state.cursorNearCenter && !state.menuOpen;
		boolean dim = !state.cursorNearCenter || state.menuOpen;

		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

		int gap = engaged ? 6 : 4;
		int arm = engaged ? 7 : 5;
		Color mainColor = engaged ? TARGET_COLOR : (dim ? IDLE_DIM : IDLE_COLOR);
		Color shadowColor = dim ? SHADOW_DIM : SHADOW_COLOR;

		// Outer shadow for contrast over bright sky or dark interiors.
		g.setStroke(new BasicStroke(3.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.setColor(shadowColor);
		drawReticleLines(g, cx, cy, gap, arm);
		g.fillOval(cx - 2, cy - 2, 5, 5);

		// Crisp foreground reticle.
		g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.setColor(mainColor);
		drawReticleLines(g, cx, cy, gap, arm);
		g.fillOval(cx - 1, cy - 1, 3, 3);

		if (engaged && config.showTargetPrompt() && !state.option.isEmpty())
		{
			drawTargetPrompt(g, cx, cy + 20, state.option, state.target);
		}

		return null;
	}

	private static void drawReticleLines(Graphics2D g, int cx, int cy, int gap, int arm)
	{
		g.drawLine(cx - gap - arm, cy, cx - gap, cy);
		g.drawLine(cx + gap, cy, cx + gap + arm, cy);
		g.drawLine(cx, cy - gap - arm, cx, cy - gap);
		g.drawLine(cx, cy + gap, cx, cy + gap + arm);
	}

	private static void drawTargetPrompt(Graphics2D g, int cx, int topY, String option, String target)
	{
		g.setFont(PROMPT_FONT);
		FontMetrics fm = g.getFontMetrics();

		boolean hasTargetText = target != null && !target.isEmpty();
		String optionPart = hasTargetText ? option + " " : option;
		int optWidth = fm.stringWidth(optionPart);
		int tgtWidth = hasTargetText ? fm.stringWidth(target) : 0;
		int textWidth = optWidth + tgtWidth;

		int padX = 10;
		int padY = 4;
		int pillW = textWidth + padX * 2;
		int pillH = fm.getHeight() + padY * 2;
		int pillX = cx - pillW / 2;

		g.setColor(PROMPT_BG);
		g.fillRoundRect(pillX, topY, pillW, pillH, 10, 10);

		g.setColor(PROMPT_BORDER);
		g.setStroke(new BasicStroke(1.1f));
		g.drawRoundRect(pillX, topY, pillW - 1, pillH - 1, 10, 10);

		int textY = topY + padY + fm.getAscent();
		int textX = pillX + padX;
		g.setColor(PROMPT_OPTION_COLOR);
		g.drawString(optionPart, textX, textY);
		if (hasTargetText)
		{
			g.setColor(PROMPT_TARGET_COLOR);
			g.drawString(target, textX + optWidth, textY);
		}
	}
}
