package com.airronscape.skillcoach;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Keybind;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

@ConfigGroup(SkillCoachConfig.GROUP)
public interface SkillCoachConfig extends Config
{
	String GROUP = "airronscapeSkillCoach";

	@ConfigSection(
		name = "Skill Tracking",
		description = "Which skill to coach and the level you are aiming for.",
		position = 0
	)
	String trackingSection = "tracking";

	@ConfigSection(
		name = "Coach Panel",
		description = "What the draggable coach panel shows.",
		position = 10
	)
	String panelSection = "panel";

	@ConfigSection(
		name = "Alerts",
		description = "Idle, inventory full, and goal reached alerts.",
		position = 20
	)
	String alertsSection = "alerts";

	@ConfigSection(
		name = "Session",
		description = "Reset the XP/hr session.",
		position = 30
	)
	String sessionSection = "session";

	@ConfigItem(
		keyName = "pinnedSkill",
		name = "Skill",
		description = "Auto-Detect follows whichever skill you last gained XP in. Pick a skill to pin the coach to it.",
		section = trackingSection,
		position = 1
	)
	default SkillChoice pinnedSkill()
	{
		return SkillChoice.AUTO_DETECT;
	}

	@Range(min = 0, max = 99)
	@ConfigItem(
		keyName = "targetLevel",
		name = "Target Level",
		description = "0 = your next level automatically. Set 1-99 for a goal such as a quest requirement like 55 or 70.",
		section = trackingSection,
		position = 2
	)
	default int targetLevel()
	{
		return 0;
	}

	@ConfigItem(
		keyName = "showPanel",
		name = "Show Coach Panel",
		description = "Shows the draggable coach panel with level progress, XP/hr, XP left, ETA, and status.",
		section = panelSection,
		position = 11
	)
	default boolean showPanel()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showXpHr",
		name = "Show XP/hr",
		description = "Shows your live XP per hour for the tracked skill.",
		section = panelSection,
		position = 12
	)
	default boolean showXpHr()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showEta",
		name = "Show XP Left and ETA",
		description = "Shows XP left to your target level and the estimated time to reach it.",
		section = panelSection,
		position = 13
	)
	default boolean showEta()
	{
		return true;
	}

	@ConfigItem(
		keyName = "idleAlert",
		name = "Idle Alert",
		description = "Alerts when you stop skilling (no animation, movement, or XP gain).",
		section = alertsSection,
		position = 21
	)
	default boolean idleAlert()
	{
		return true;
	}

	@Range(min = 1, max = 15)
	@Units(Units.SECONDS)
	@ConfigItem(
		keyName = "idleDelay",
		name = "Idle Delay",
		description = "How long you must be inactive before the idle alert triggers. Short gaps between actions will not trigger it.",
		section = alertsSection,
		position = 22
	)
	default int idleDelay()
	{
		return 3;
	}

	@ConfigItem(
		keyName = "inventoryFullAlert",
		name = "Inventory Full Alert",
		description = "Alerts when all 28 inventory slots are filled.",
		section = alertsSection,
		position = 23
	)
	default boolean inventoryFullAlert()
	{
		return true;
	}

	@ConfigItem(
		keyName = "goalAlert",
		name = "Goal Reached Alert",
		description = "Alerts when the tracked skill reaches your target level.",
		section = alertsSection,
		position = 24
	)
	default boolean goalAlert()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showBanner",
		name = "Show Big Alert Banner",
		description = "Shows a large centered banner at the top of the screen when an alert triggers.",
		section = alertsSection,
		position = 25
	)
	default boolean showBanner()
	{
		return true;
	}

	@ConfigItem(
		keyName = "flashBorder",
		name = "Flash Screen Border",
		description = "Pulses a colored highlight around the edge of the screen when an alert triggers.",
		section = alertsSection,
		position = 26
	)
	default boolean flashBorder()
	{
		return true;
	}

	@ConfigItem(
		keyName = "notifierPing",
		name = "Send RuneLite Notifier Ping",
		description = "Sends a RuneLite notification (desktop tray, sound, and flash based on your RuneLite notification settings) when an alert triggers.",
		section = alertsSection,
		position = 27
	)
	default boolean notifierPing()
	{
		return true;
	}

	@ConfigItem(
		keyName = "resetHotkey",
		name = "Reset Session Hotkey",
		description = "Restarts the XP/hr session for the tracked skill.",
		section = sessionSection,
		position = 31
	)
	default Keybind resetHotkey()
	{
		return Keybind.NOT_SET;
	}

	@ConfigItem(
		keyName = "resetSession",
		name = "Reset Session Now",
		description = "Tick to restart the XP/hr session. It unticks itself afterwards.",
		section = sessionSection,
		position = 32
	)
	default boolean resetSession()
	{
		return false;
	}
}
