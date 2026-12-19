package com.airronscape.controller;

import com.google.inject.Provides;
import javax.inject.Inject;
import net.runelite.api.events.BeforeRender;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;

@PluginDescriptor(
	name = "Airronscape Controller",
	description = "Customizable, strictly 1:1 Windows XInput controller support for any RuneLite camera mode, with precision cursor and cursor lock for High Alchemy.",
	tags = {"airronscape", "controller", "gamepad", "xinput", "cursor", "high alch"}
)
public class AirronscapeControllerPlugin extends Plugin
{
	@Inject
	private AirronscapeControllerConfig config;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private ControllerStatusOverlay overlay;

	@Inject
	private ControllerManager manager;

	@Provides
	AirronscapeControllerConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(AirronscapeControllerConfig.class);
	}

	@Override
	protected void startUp()
	{
		manager.startUp();
		overlayManager.add(overlay);
	}

	@Override
	protected void shutDown()
	{
		manager.shutDown();
		overlayManager.remove(overlay);
	}

	@Subscribe
	public void onBeforeRender(BeforeRender event)
	{
		manager.poll();
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if ("airronscapeController".equals(event.getGroup()) && "cursorLockEnabled".equals(event.getKey()))
		{
			manager.setCursorLocked(config.cursorLockEnabled());
		}
	}
}
