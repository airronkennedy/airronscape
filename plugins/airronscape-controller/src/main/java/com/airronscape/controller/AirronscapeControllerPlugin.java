package com.airronscape.controller;

import com.google.inject.Provides;
import java.awt.event.KeyEvent;
import javax.inject.Inject;
import net.runelite.api.events.BeforeRender;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.input.KeyListener;
import net.runelite.client.input.KeyManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.HotkeyListener;

@PluginDescriptor(
	name = "Airronscape Controller",
	description = "Customizable Windows XInput controller support with optional Skyrim-style Crosshair Aim (F9 toggle), precision cursor, and cursor lock.",
	tags = {"airronscape", "controller", "gamepad", "xinput", "cursor", "crosshair"}
)
public class AirronscapeControllerPlugin extends Plugin
{
	private static final String CONFIG_GROUP = "airronscapeController";
	private static final String KEY_CROSSHAIR_AIM = "crosshairAimEnabled";
	private static final String KEY_DEFAULT_OFF_MIGRATION = "crosshairAimDefaultOff103";
	private static final String KEY_BIND_Y = "bindY";
	private static final String KEY_BIND_Y_REPEAT_MIGRATION = "bindYRepeatDefault104";

	@Inject
	private AirronscapeControllerConfig config;

	@Inject
	private ConfigManager configManager;

	@Inject
	private KeyManager keyManager;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private ControllerStatusOverlay overlay;

	@Inject
	private RepeatClickOverlay repeatClickOverlay;

	@Inject
	private ControllerManager manager;

	private final HotkeyListener crosshairAimHotkey = new HotkeyListener(() -> config.crosshairAimToggleKey())
	{
		@Override
		public void hotkeyPressed()
		{
			setCrosshairAim(!manager.isCrosshairAim());
		}
	};

	/**
	 * Esc turns Crosshair Aim off. It never consumes the key, so Esc still works normally in game,
	 * and it does nothing while Crosshair Aim is already off.
	 */
	private final KeyListener escapeListener = new KeyListener()
	{
		@Override
		public void keyTyped(KeyEvent e)
		{
		}

		@Override
		public void keyPressed(KeyEvent e)
		{
			if (e.getKeyCode() == KeyEvent.VK_ESCAPE && manager.isCrosshairAim())
			{
				setCrosshairAim(false);
			}
		}

		@Override
		public void keyReleased(KeyEvent e)
		{
		}
	};

	@Provides
	AirronscapeControllerConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(AirronscapeControllerConfig.class);
	}

	@Override
	protected void startUp()
	{
		// One-time migration for v1.0.3: Crosshair Aim used to default on, which locked the
		// mouse cursor to the screen center. Turn it off once so the update never hijacks the mouse.
		if (!"true".equals(configManager.getConfiguration(CONFIG_GROUP, KEY_DEFAULT_OFF_MIGRATION)))
		{
			configManager.unsetConfiguration(CONFIG_GROUP, KEY_CROSSHAIR_AIM);
			configManager.setConfiguration(CONFIG_GROUP, KEY_DEFAULT_OFF_MIGRATION, "true");
		}
		// One-time migration for v1.0.4: make Y default to Repeat Left Click even if an older
		// binding was saved. It only runs once, so Y can still be rebound afterwards.
		if (!"true".equals(configManager.getConfiguration(CONFIG_GROUP, KEY_BIND_Y_REPEAT_MIGRATION)))
		{
			configManager.unsetConfiguration(CONFIG_GROUP, KEY_BIND_Y);
			configManager.setConfiguration(CONFIG_GROUP, KEY_BIND_Y_REPEAT_MIGRATION, "true");
		}
		manager.startUp();
		manager.setCrosshairAim(config.crosshairAimEnabled());
		keyManager.registerKeyListener(crosshairAimHotkey);
		keyManager.registerKeyListener(escapeListener);
		overlayManager.add(overlay);
		overlayManager.add(repeatClickOverlay);
	}


	@Override
	protected void shutDown()
	{
		keyManager.unregisterKeyListener(crosshairAimHotkey);
		keyManager.unregisterKeyListener(escapeListener);
		manager.shutDown();
		overlayManager.remove(overlay);
		overlayManager.remove(repeatClickOverlay);
	}

	private void setCrosshairAim(boolean enabled)
	{
		manager.setCrosshairAim(enabled);
		configManager.setConfiguration(CONFIG_GROUP, KEY_CROSSHAIR_AIM, enabled);
	}

	@Subscribe
	public void onBeforeRender(BeforeRender event)
	{
		manager.poll();
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (!CONFIG_GROUP.equals(event.getGroup()))
		{
			return;
		}
		if ("cursorLockEnabled".equals(event.getKey()))
		{
			manager.setCursorLocked(config.cursorLockEnabled());
		}
		else if (KEY_CROSSHAIR_AIM.equals(event.getKey()))
		{
			manager.setCrosshairAim(config.crosshairAimEnabled());
		}
	}
}
