package com.airronscape.controller;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.inject.Inject;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

public class ControllerStatusOverlay extends Overlay
{
	private static final Color BG_COLOR = new Color(18, 22, 28, 195);
	private static final Color AIM_BORDER_COLOR = new Color(255, 214, 102, 220);
	private static final Color FREE_BORDER_COLOR = new Color(96, 195, 255, 210);
	private static final Color LOCK_BORDER_COLOR = new Color(255, 184, 77, 220);
	private static final Color REPEAT_BORDER_COLOR = new Color(255, 112, 82, 235);

	private static final Color AIM_DOT_COLOR = new Color(255, 214, 102);
	private static final Color FREE_DOT_COLOR = new Color(80, 220, 140);
	private static final Color LOCK_DOT_COLOR = new Color(255, 184, 77);
	private static final Color REPEAT_DOT_COLOR = new Color(255, 112, 82);

	private static final Color TEXT_COLOR = new Color(238, 244, 250);
	private static final Font BADGE_FONT = new Font("SansSerif", Font.BOLD, 11);

	private final ControllerManager manager;
	private final AirronscapeControllerConfig config;

	@Inject
	public ControllerStatusOverlay(ControllerManager manager, AirronscapeControllerConfig config)
	{
		this.manager = manager;
		this.config = config;
		setPosition(OverlayPosition.TOP_LEFT);
		setLayer(OverlayLayer.ABOVE_WIDGETS);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (!config.showStatusOverlay() || !manager.isControllerConnected())
		{
			return null;
		}

		boolean locked = manager.isCursorLocked();
		boolean aim = manager.isCrosshairAim();
		boolean repeating = manager.isRepeatClickActive();

		StringBuilder sb = new StringBuilder();
		if (locked)
		{
			sb.append("PAD | LOCKED");
		}
		else if (aim)
		{
			sb.append("PAD | AIM");
		}
		else
		{
			sb.append("PAD | FREE");
		}
		if (repeating)
		{
			sb.append(" | AUTO CLICK ON");
		}
		String label = sb.toString();

		Color borderColor;
		Color dotColor;
		if (repeating)
		{
			borderColor = REPEAT_BORDER_COLOR;
			dotColor = REPEAT_DOT_COLOR;
		}
		else if (locked)
		{
			borderColor = LOCK_BORDER_COLOR;
			dotColor = LOCK_DOT_COLOR;
		}
		else if (aim)
		{
			borderColor = AIM_BORDER_COLOR;
			dotColor = AIM_DOT_COLOR;
		}
		else
		{
			borderColor = FREE_BORDER_COLOR;
			dotColor = FREE_DOT_COLOR;
		}

		graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		graphics.setFont(BADGE_FONT);
		FontMetrics fm = graphics.getFontMetrics();

		int padX = 8;
		int padY = 4;
		int dotSize = 6;
		int dotGap = 6;
		int width = padX * 2 + dotSize + dotGap + fm.stringWidth(label);
		int height = padY * 2 + fm.getHeight();

		graphics.setColor(BG_COLOR);
		graphics.fillRoundRect(0, 0, width, height, 8, 8);

		graphics.setColor(borderColor);
		graphics.setStroke(new BasicStroke(1f));
		graphics.drawRoundRect(0, 0, width - 1, height - 1, 8, 8);

		int dotY = (height - dotSize) / 2;
		graphics.setColor(dotColor);
		graphics.fillOval(padX, dotY, dotSize, dotSize);

		graphics.setColor(TEXT_COLOR);
		graphics.drawString(label, padX + dotSize + dotGap, padY + fm.getAscent());

		return new Dimension(width, height);
	}
}
