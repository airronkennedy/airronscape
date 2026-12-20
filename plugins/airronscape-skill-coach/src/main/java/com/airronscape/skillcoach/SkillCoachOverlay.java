package com.airronscape.skillcoach;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.text.NumberFormat;
import java.util.Locale;
import javax.inject.Inject;
import net.runelite.api.Skill;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/**
 * Compact draggable coach card: skill and levels, progress bar, XP/hr, XP left, ETA, status pill.
 */
public class SkillCoachOverlay extends Overlay
{
	private static final Color BG = new Color(14, 17, 23, 205);
	private static final Color BORDER = new Color(255, 255, 255, 35);
	private static final Color TITLE = new Color(236, 240, 246);
	private static final Color LABEL = new Color(160, 170, 184);
	private static final Color VALUE = new Color(226, 232, 240);
	private static final Color BAR_BG = new Color(40, 46, 58);
	private static final Color BAR_FG = new Color(86, 156, 255);
	private static final Color GOLD = new Color(240, 196, 72);

	private static final Color GREEN = new Color(70, 200, 120);
	private static final Color AMBER = new Color(245, 176, 60);
	private static final Color RED = new Color(232, 76, 70);
	private static final Color ORANGE = new Color(240, 130, 50);

	private static final Font TITLE_FONT = new Font("SansSerif", Font.BOLD, 13);
	private static final Font BODY_FONT = new Font("SansSerif", Font.PLAIN, 12);
	private static final Font PILL_FONT = new Font("SansSerif", Font.BOLD, 11);

	private static final int WIDTH = 190;
	private static final int PAD = 8;

	private final SkillCoachPlugin plugin;
	private final SkillCoachConfig config;
	private final NumberFormat numbers = NumberFormat.getIntegerInstance(Locale.US);

	@Inject
	SkillCoachOverlay(SkillCoachPlugin plugin, SkillCoachConfig config)
	{
		this.plugin = plugin;
		this.config = config;
		setPosition(OverlayPosition.TOP_LEFT);
		setLayer(OverlayLayer.ABOVE_WIDGETS);
	}

	@Override
	public Dimension render(Graphics2D g)
	{
		if (!config.showPanel() || !plugin.isLoggedIn())
		{
			return null;
		}

		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

		Skill skill = plugin.getTrackedSkill();
		SkillCoachPlugin.Status status = plugin.getStatus();

		String title;
		String levels = "";
		double progress = 0;
		String pct = "";
		String xpHr = "-";
		String xpLeft = "-";
		String eta = "-";

		if (skill == null)
		{
			title = "AFK Skill Coach";
			levels = "Waiting for XP";
		}
		else
		{
			int level = plugin.getLevel(skill);
			int target = plugin.getTargetLevel(skill);
			boolean reached = plugin.isTargetReached(skill);
			title = skill.getName();
			levels = reached ? "Level " + level : "Level " + level + " to " + target;
			progress = plugin.getProgress(skill);
			pct = (int) Math.floor(progress * 100) + "%";

			double rate = plugin.getXpPerHour(skill);
			if (rate >= 0)
			{
				xpHr = numbers.format(Math.round(rate));
			}
			int left = plugin.getXpLeft(skill);
			xpLeft = numbers.format(left);
			if (reached)
			{
				eta = "Done";
			}
			else if (rate > 0)
			{
				eta = formatDuration((long) Math.ceil(left / rate * 3600.0));
			}
		}

		g.setFont(BODY_FONT);
		FontMetrics body = g.getFontMetrics();
		int lineH = body.getHeight() + 2;

		int height = PAD + 18 + 6 + 12 + 8;
		if (skill == null)
		{
			height = PAD + 18 + 4 + lineH + 6;
		}
		else
		{
			if (config.showXpHr())
			{
				height += lineH;
			}
			if (config.showEta())
			{
				height += lineH * 2;
			}
		}
		height += 20 + PAD;

		// Card
		g.setColor(BG);
		g.fillRoundRect(0, 0, WIDTH, height, 10, 10);
		g.setColor(BORDER);
		g.drawRoundRect(0, 0, WIDTH - 1, height - 1, 10, 10);

		int y = PAD;
		g.setFont(TITLE_FONT);
		FontMetrics tf = g.getFontMetrics();
		g.setColor(TITLE);
		g.drawString(title, PAD, y + tf.getAscent());
		if (skill != null)
		{
			g.setFont(BODY_FONT);
			g.setColor(VALUE);
			g.drawString(levels, WIDTH - PAD - body.stringWidth(levels), y + tf.getAscent());
		}
		y += 18;

		if (skill == null)
		{
			y += 4;
			g.setFont(BODY_FONT);
			g.setColor(LABEL);
			g.drawString(levels, PAD, y + body.getAscent());
			y += lineH + 6;
		}
		else
		{
			y += 6;
			int barW = WIDTH - PAD * 2;
			int barH = 12;
			g.setColor(BAR_BG);
			g.fillRoundRect(PAD, y, barW, barH, 6, 6);
			int fill = (int) Math.round(barW * progress);
			if (fill > 0)
			{
				g.setColor(status == SkillCoachPlugin.Status.TARGET_REACHED ? GOLD : BAR_FG);
				g.fillRoundRect(PAD, y, Math.max(fill, 6), barH, 6, 6);
			}
			g.setFont(PILL_FONT);
			FontMetrics pf = g.getFontMetrics();
			g.setColor(Color.WHITE);
			g.drawString(pct, PAD + (barW - pf.stringWidth(pct)) / 2, y + (barH + pf.getAscent() - pf.getDescent()) / 2);
			y += barH + 8;

			if (config.showXpHr())
			{
				y = drawRow(g, "XP/hr", xpHr, y, lineH, body);
			}
			if (config.showEta())
			{
				y = drawRow(g, "XP Left", xpLeft, y, lineH, body);
				y = drawRow(g, "ETA", eta, y, lineH, body);
			}
			y += 2;
		}

		drawStatusPill(g, status, y);
		return new Dimension(WIDTH, height);
	}

	private int drawRow(Graphics2D g, String label, String value, int y, int lineH, FontMetrics fm)
	{
		g.setFont(BODY_FONT);
		g.setColor(LABEL);
		g.drawString(label, PAD, y + fm.getAscent());
		g.setColor(VALUE);
		g.drawString(value, WIDTH - PAD - fm.stringWidth(value), y + fm.getAscent());
		return y + lineH;
	}

	private void drawStatusPill(Graphics2D g, SkillCoachPlugin.Status status, int y)
	{
		Color color;
		switch (status)
		{
			case SKILLING:
				color = GREEN;
				break;
			case IDLE:
				color = pulse(AMBER, RED);
				break;
			case INVENTORY_FULL:
				color = pulse(ORANGE, RED);
				break;
			case TARGET_REACHED:
				color = GOLD;
				break;
			default:
				color = LABEL;
				break;
		}
		g.setFont(PILL_FONT);
		FontMetrics pf = g.getFontMetrics();
		String text = status.label;
		int pillW = WIDTH - PAD * 2;
		int pillH = 18;
		g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 60));
		g.fillRoundRect(PAD, y, pillW, pillH, pillH, pillH);
		g.setColor(color);
		g.drawRoundRect(PAD, y, pillW - 1, pillH - 1, pillH, pillH);
		g.drawString(text, PAD + (pillW - pf.stringWidth(text)) / 2, y + (pillH + pf.getAscent() - pf.getDescent()) / 2);
	}

	static Color pulse(Color a, Color b)
	{
		double t = (Math.sin(System.currentTimeMillis() / 1000.0 * Math.PI * 1.6) + 1) / 2;
		return new Color(
			(int) Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
			(int) Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
			(int) Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t));
	}

	static String formatDuration(long seconds)
	{
		if (seconds < 0)
		{
			return "-";
		}
		long days = seconds / 86400;
		long hours = (seconds % 86400) / 3600;
		long minutes = (seconds % 3600) / 60;
		long secs = seconds % 60;
		if (days > 0)
		{
			return days + "d " + String.format(Locale.US, "%02d", hours) + "h";
		}
		if (hours > 0)
		{
			return hours + "h " + String.format(Locale.US, "%02d", minutes) + "m";
		}
		if (minutes > 0)
		{
			return minutes + "m " + String.format(Locale.US, "%02d", secs) + "s";
		}
		return secs + "s";
	}
}
