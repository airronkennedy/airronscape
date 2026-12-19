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

/**
 * Small draggable pill that shows whether the Y-button repeat left-click is running.
 */
public class RepeatClickOverlay extends Overlay
{
	private static final Color BG_COLOR = new Color(18, 22, 28, 195);
	private static final Color ON_COLOR = new Color(0x50, 0xDC, 0x8C);
	private static final Color OFF_COLOR = new Color(0x8A, 0x94, 0xA0);
	private static final Color ON_TEXT_COLOR = new Color(238, 244, 250);
	private static final Color OFF_TEXT_COLOR = new Color(0xB4, 0xBC, 0xC6);
	private static final Font BADGE_FONT = new Font("SansSerif", Font.BOLD, 11);

	private final ControllerManager manager;
	private final AirronscapeControllerConfig config;

	@Inject
	public RepeatClickOverlay(ControllerManager manager, AirronscapeControllerConfig config)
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

		boolean on = manager.isRepeatClickActive();
		String label = on ? "Y REPEAT: ON" : "Y REPEAT: OFF";
		Color accent = on ? ON_COLOR : OFF_COLOR;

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

		graphics.setColor(on ? accent : new Color(OFF_COLOR.getRed(), OFF_COLOR.getGreen(), OFF_COLOR.getBlue(), 190));
		graphics.setStroke(new BasicStroke(1f));
		graphics.drawRoundRect(0, 0, width - 1, height - 1, 8, 8);

		int dotY = (height - dotSize) / 2;
		graphics.setColor(accent);
		graphics.fillOval(padX, dotY, dotSize, dotSize);

		graphics.setColor(on ? ON_TEXT_COLOR : OFF_TEXT_COLOR);
		graphics.drawString(label, padX + dotSize + dotGap, padY + fm.getAscent());

		return new Dimension(width, height);
	}
}
