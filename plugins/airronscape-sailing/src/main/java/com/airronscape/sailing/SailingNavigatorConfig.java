package com.airronscape.sailing;

import java.awt.Color;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Range;

@ConfigGroup("airronscapeSailing")
public interface SailingNavigatorConfig extends Config
{
	String GROUP = "airronscapeSailing";
	String SAVED_ROUTES_KEY = "savedRoutesJson";

	@ConfigItem(
		keyName = "showArrowOverlay",
		name = "Show Navigation Arrow",
		description = "Displays the on-screen camera-aware directional arrow when a route is active.",
		position = 1
	)
	default boolean showArrowOverlay()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showHudDetails",
		name = "Show Navigation HUD Details",
		description = "Displays waypoint number, distance in tiles, heading, and hazard alert under the arrow.",
		position = 2
	)
	default boolean showHudDetails()
	{
		return true;
	}

	@Range(min = 36, max = 140)
	@ConfigItem(
		keyName = "arrowSize",
		name = "Arrow Size",
		description = "Diameter of the on-screen navigation arrow widget in pixels.",
		position = 3
	)
	default int arrowSize()
	{
		return 72;
	}

	@ConfigItem(
		keyName = "arrowColor",
		name = "Arrow Color",
		description = "Primary color of the directional navigation arrow.",
		position = 4
	)
	default Color arrowColor()
	{
		return new Color(77, 163, 255);
	}

	@ConfigItem(
		keyName = "routeLineColor",
		name = "Route Line Color",
		description = "Color of the route path drawn on the World Map.",
		position = 5
	)
	default Color routeLineColor()
	{
		return new Color(232, 139, 58);
	}

	@Range(min = 5, max = 50)
	@ConfigItem(
		keyName = "arrivalRadius",
		name = "Waypoint Arrival Radius",
		description = "Distance in tiles to automatically advance to the next waypoint.",
		position = 6
	)
	default int arrivalRadius()
	{
		return 15;
	}

	@ConfigItem(
		keyName = "showMapHazardZones",
		name = "Show World Map Hazard Zones",
		description = "Highlights high-level monster zones and environmental sailing hazards on the World Map.",
		position = 7
	)
	default boolean showMapHazardZones()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showSalvageMarkers",
		name = "Show Shipwreck Markers on Map",
		description = "Displays major shipwreck salvaging clusters on the World Map.",
		position = 8
	)
	default boolean showSalvageMarkers()
	{
		return true;
	}

	@ConfigItem(
		keyName = "shiftClickDraw",
		name = "Allow Shift+Click Route Drawing",
		description = "Allows adding waypoints on the World Map with Shift+Left-Click even when Draw Mode is off.",
		position = 9
	)
	default boolean shiftClickDraw()
	{
		return true;
	}
}
