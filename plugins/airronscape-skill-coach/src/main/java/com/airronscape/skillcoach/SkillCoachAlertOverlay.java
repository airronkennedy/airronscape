package com.airronscape.skillcoach;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/**
 * Big alert: pulsing colored screen-edge highlight plus a centered top banner.
 */
public class SkillCoachAlertOverlay extends Overlay
{
	private static final Color IDLE_COLOR = new Color(240, 150, 40);
	private static final Color FULL_COLOR = new Color(235, 80, 60);
	private static final Color GOAL_COLOR = new Color(240, 196, 72);

	private static final Font BANNER_FONT = new Font("SansSerif", Font.BOLD, 26);

	private final Client client;
	private final SkillCoachPlugin plugin;
	private final SkillCoachConfig config;

	@Inject
	SkillCoachAlertOverlay(Client client, SkillCoachPlugin plugin, SkillCoachConfig config)
	{
		this.client = client;
		this.plugin = plugin;
		this.config = config;
		setPosition(OverlayPosition.DYNAMIC);
		setPreferredLocation(new java.awt.Point(0, 0));
		setLayer(OverlayLayer.ABOVE_WIDGETS);
	}

	@Override
	public Dimension render(Graphics2D g)
	{
		SkillCoachPlugin.Status alert = plugin.alertStatus();
		if (alert == null)
		{
			return null;
		}
		boolean border = config.flashBorder();
		boolean banner = config.showBanner();
		if (!border && !banner)
		{
			return null;
		}

		int w = client.getCanvasWidth();
		int h = client.getCanvasHeight();
		if (w <= 0 || h <= 0)
		{
			return null;
		}

		Color base;
		String text;
		switch (alert)
		{
			case IDLE:
				base = IDLE_COLOR;
				text = "IDLE - CLICK TO RESUME";
				break;
			case INVENTORY_FULL:
				base = FULL_COLOR;
				text = "INVENTORY FULL";
				break;
			case TARGET_REACHED:
				base = GOAL_COLOR;
				text = "GOAL REACHED!";
				break;
			default:
				return null;
		}

		double pulse = (Math.sin(System.currentTimeMillis() / 1000.0 * Math.PI * 1.6) + 1) / 2;

		Object oldAA = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
		Object oldText = g.getRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING);
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

		if (border)
		{
			int thickness = 10;
			int alpha = (int) Math.round(70 + 150 * pulse);
			g.setColor(new Color(base.getRed(), base.getGreen(), base.getBlue(), alpha));
			g.setStroke(new BasicStroke(thickness));
			g.drawRect(thickness / 2, thickness / 2, w - thickness, h - thickness);
			// Soft inner glow
			g.setColor(new Color(base.getRed(), base.getGreen(), base.getBlue(), alpha / 3));
			g.setStroke(new BasicStroke(thickness * 2f));
			g.drawRect(thickness, thickness, w - thickness * 2, h - thickness * 2);
		}

		if (banner)
		{
			g.setFont(BANNER_FONT);
			FontMetrics fm = g.getFontMetrics();
			int padX = 26;
			int padY = 10;
			int bw = fm.stringWidth(text) + padX * 2;
			int bh = fm.getHeight() + padY * 2;
			int bx = (w - bw) / 2;
			int by = Math.max(20, h / 12);

			int bgAlpha = (int) Math.round(190 + 50 * pulse);
			g.setColor(new Color(12, 14, 18, bgAlpha));
			g.fillRoundRect(bx, by, bw, bh, 16, 16);
			g.setColor(base);
			g.setStroke(new BasicStroke(3f));
			g.drawRoundRect(bx, by, bw - 1, bh - 1, 16, 16);
			g.setColor(base);
			g.drawString(text, bx + padX, by + padY + fm.getAscent());
		}

		if (oldAA != null)
		{
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, oldAA);
		}
		if (oldText != null)
		{
			g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, oldText);
		}
		return null;
	}
}
