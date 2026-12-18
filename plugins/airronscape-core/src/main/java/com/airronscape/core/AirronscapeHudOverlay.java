package com.airronscape.core;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.time.Duration;
import java.time.Instant;
import javax.inject.Inject;
import net.runelite.client.ui.overlay.OverlayPanel;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayPriority;
import net.runelite.client.ui.overlay.components.LineComponent;
import net.runelite.client.ui.overlay.components.TitleComponent;

public class AirronscapeHudOverlay extends OverlayPanel
{
	private static final Color PANEL_BACKGROUND = new Color(11, 16, 32, 205);
	private static final Color LABEL_COLOR = new Color(158, 178, 218);
	private static final Color VALUE_COLOR = new Color(237, 242, 255);
	private static final Color STATUS_COLOR = new Color(232, 139, 58);

	private final AirronscapeHudPlugin plugin;
	private final AirronscapeHudConfig config;

	@Inject
	private AirronscapeHudOverlay(AirronscapeHudPlugin plugin, AirronscapeHudConfig config)
	{
		super(plugin);
		this.plugin = plugin;
		this.config = config;
		setPosition(OverlayPosition.TOP_LEFT);
		setPriority(OverlayPriority.LOW);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		boolean hasAnyRow = false;
		panelComponent.setBackgroundColor(PANEL_BACKGROUND);

		if (config.showBadge())
		{
			panelComponent.getChildren().add(TitleComponent.builder()
				.text("AIRRONSCAPE")
				.color(config.accentColor())
				.build());
			hasAnyRow = true;
		}

		if (config.showUptime())
		{
			Duration elapsed = Duration.between(plugin.getSessionStart(), Instant.now());
			panelComponent.getChildren().add(LineComponent.builder()
				.left("Session")
				.right(formatDuration(elapsed))
				.leftColor(LABEL_COLOR)
				.rightColor(VALUE_COLOR)
				.build());
			hasAnyRow = true;
		}

		if (config.showStatusLine())
		{
			String status = config.statusText();
			if (status != null && !status.trim().isEmpty())
			{
				panelComponent.getChildren().add(LineComponent.builder()
					.left("Status")
					.right(status.trim())
					.leftColor(LABEL_COLOR)
					.rightColor(STATUS_COLOR)
					.build());
				hasAnyRow = true;
			}
		}

		if (!hasAnyRow)
		{
			return null;
		}

		return super.render(graphics);
	}

	private static String formatDuration(Duration duration)
	{
		long totalSeconds = Math.max(0L, duration.getSeconds());
		long hours = totalSeconds / 3600;
		long minutes = (totalSeconds % 3600) / 60;
		long seconds = totalSeconds % 60;
		return String.format("%02d:%02d:%02d", hours, minutes, seconds);
	}
}
