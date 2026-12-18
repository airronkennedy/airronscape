package com.airronscape.core;

import java.awt.Color;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup("airronscapeHud")
public interface AirronscapeHudConfig extends Config
{
	@ConfigItem(
		keyName = "showBadge",
		name = "Show Airronscape Header",
		description = "Displays the Airronscape title header in the HUD overlay.",
		position = 1
	)
	default boolean showBadge()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showUptime",
		name = "Show Session Uptime",
		description = "Displays how long the current session has been running.",
		position = 2
	)
	default boolean showUptime()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showStatusLine",
		name = "Show Custom Status",
		description = "Displays your custom status note inside the HUD overlay.",
		position = 3
	)
	default boolean showStatusLine()
	{
		return true;
	}

	@ConfigItem(
		keyName = "statusText",
		name = "Custom Status Line",
		description = "Optional custom text shown on the Airronscape HUD.",
		position = 4
	)
	default String statusText()
	{
		return "Mods Synced";
	}

	@ConfigItem(
		keyName = "accentColor",
		name = "Accent Color",
		description = "Color used for the Airronscape HUD header.",
		position = 5
	)
	default Color accentColor()
	{
		return new Color(77, 163, 255);
	}
}
