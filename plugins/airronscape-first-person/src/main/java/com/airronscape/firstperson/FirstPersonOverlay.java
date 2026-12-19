package com.airronscape.firstperson;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.inject.Inject;
import net.runelite.client.config.Keybind;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

public class FirstPersonOverlay extends Overlay
{
	private static final Color BG_COLOR = new Color(18, 22, 28, 190);
	private static final Color BORDER_COLOR = new Color(96, 195, 255, 210);
	private static final Color DOT_COLOR = new Color(80, 220, 140);
	private static final Color TEXT_COLOR = new Color(238, 244, 250);
	private static final Font BADGE_FONT = new Font("SansSerif", Font.BOLD, 11);

	private final FirstPersonPlugin plugin;
	private final FirstPersonConfig config;

	@Inject
	public FirstPersonOverlay(FirstPersonPlugin plugin, FirstPersonConfig config)
	{
		this.plugin = plugin;
		this.config = config;
		setPosition(OverlayPosition.TOP_LEFT);
		setLayer(OverlayLayer.ABOVE_WIDGETS);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (!plugin.isActive() || !config.showStatusBadge())
		{
			return null;
		}

		Keybind keybind = config.toggleHotkey();
		String keyText = (keybind != null && !Keybind.NOT_SET.equals(keybind))
			? keybind.toString()
			: "Hotkey";
		String label = plugin.isControllerConnected()
			? "FP ON [" + keyText + "] | PAD"
			: "FP ON [" + keyText + "]";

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

		graphics.setColor(BORDER_COLOR);
		graphics.setStroke(new BasicStroke(1f));
		graphics.drawRoundRect(0, 0, width - 1, height - 1, 8, 8);

		int dotY = (height - dotSize) / 2;
		graphics.setColor(DOT_COLOR);
		graphics.fillOval(padX, dotY, dotSize, dotSize);

		graphics.setColor(TEXT_COLOR);
		int textX = padX + dotSize + dotGap;
		int textY = padY + fm.getAscent();
		graphics.drawString(label, textX, textY);

		return new Dimension(width, height);
	}
}
