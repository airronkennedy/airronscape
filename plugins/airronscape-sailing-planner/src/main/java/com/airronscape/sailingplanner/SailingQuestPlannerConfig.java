package com.airronscape.sailingplanner;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup("airronscapeSailingPlanner")
public interface SailingQuestPlannerConfig extends Config
{
	@ConfigItem(
		keyName = "hideCompletedQuests",
		name = "Hide Completed Quests",
		description = "Hide Sailing quests you have already finished from the Quests checklist.",
		position = 1
	)
	default boolean hideCompletedQuests()
	{
		return false;
	}

	@ConfigItem(
		keyName = "preferAfkMethods",
		name = "Highlight AFK Methods First",
		description = "Show the low-effort AFK training recommendation above the fast method in the Level Next tab.",
		position = 2
	)
	default boolean preferAfkMethods()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showStartLocations",
		name = "Show Quest Start & Rewards",
		description = "Display each Sailing quest's start NPC/location and Sailing XP reward on its card.",
		position = 3
	)
	default boolean showStartLocations()
	{
		return true;
	}
}
