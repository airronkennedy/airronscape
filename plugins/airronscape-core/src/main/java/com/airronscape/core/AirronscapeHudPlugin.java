package com.airronscape.core;

import com.google.inject.Provides;
import java.time.Instant;
import javax.inject.Inject;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;

@Slf4j
@PluginDescriptor(
	name = "Airronscape HUD",
	description = "Displays the Airronscape badge, session uptime timer, and optional custom status line.",
	tags = {"airronscape", "hud", "overlay", "session"}
)
public class AirronscapeHudPlugin extends Plugin
{
	@Inject
	private OverlayManager overlayManager;

	@Inject
	private AirronscapeHudOverlay overlay;

	@Inject
	private AirronscapeHudConfig config;

	@Getter
	private Instant sessionStart = Instant.now();

	@Override
	protected void startUp()
	{
		sessionStart = Instant.now();
		overlayManager.add(overlay);
		log.info("Airronscape HUD started");
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(overlay);
		log.info("Airronscape HUD stopped");
	}

	@Provides
	AirronscapeHudConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(AirronscapeHudConfig.class);
	}
}
