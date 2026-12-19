package com.airronscape.firstperson;

import java.awt.event.KeyEvent;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Keybind;
import net.runelite.client.config.Range;

@ConfigGroup("airronscapeFirstPerson")
public interface FirstPersonConfig extends Config
{
	@ConfigSection(
		name = "Controls",
		description = "Toggle hotkey and startup behavior.",
		position = 0
	)
	String controlsSection = "controls";

	@ConfigSection(
		name = "Camera Position",
		description = "Eye height, forward offset, and look behavior.",
		position = 1
	)
	String cameraSection = "camera";

	@ConfigSection(
		name = "Visibility",
		description = "Hide your own model or followers so they do not block the view.",
		position = 2
	)
	String visibilitySection = "visibility";

	@ConfigItem(
		keyName = "toggleHotkey",
		name = "Toggle Hotkey",
		description = "Keybind to toggle First Person perspective on and off.",
		section = controlsSection,
		position = 0
	)
	default Keybind toggleHotkey()
	{
		return new Keybind(KeyEvent.VK_F8, 0);
	}

	@ConfigItem(
		keyName = "startEnabled",
		name = "Start Enabled",
		description = "Enter First Person perspective automatically when the plugin starts.",
		section = controlsSection,
		position = 1
	)
	default boolean startEnabled()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showStatusBadge",
		name = "Show Status Indicator",
		description = "Show a small on-screen FP ON badge while First Person mode is active.",
		section = controlsSection,
		position = 2
	)
	default boolean showStatusBadge()
	{
		return true;
	}

	@Range(min = 60, max = 300)
	@ConfigItem(
		keyName = "eyeHeightOffset",
		name = "Eye Height",
		description = "Height of the camera above the ground tile in OSRS units (default 160).",
		section = cameraSection,
		position = 0
	)
	default int eyeHeightOffset()
	{
		return 160;
	}

	@Range(min = -80, max = 120)
	@ConfigItem(
		keyName = "forwardOffset",
		name = "Forward Offset",
		description = "Pushes the eye point slightly forward along your view direction to prevent clipping.",
		section = cameraSection,
		position = 1
	)
	default int forwardOffset()
	{
		return 16;
	}

	@ConfigItem(
		keyName = "levelPitchOnEnable",
		name = "Level Horizon On Enable",
		description = "Automatically level the camera toward the horizon when toggling First Person on.",
		section = cameraSection,
		position = 2
	)
	default boolean levelPitchOnEnable()
	{
		return true;
	}

	@ConfigItem(
		keyName = "autoAlignCamera",
		name = "Auto-Align Behind Movement",
		description = "Smoothly turn the camera to face the direction your character is moving (off = 360 Free Look).",
		section = cameraSection,
		position = 3
	)
	default boolean autoAlignCamera()
	{
		return false;
	}

	@Range(min = 1, max = 20)
	@ConfigItem(
		keyName = "autoAlignSpeed",
		name = "Auto-Align Speed",
		description = "How quickly the camera turns behind your character when Auto-Align is enabled.",
		section = cameraSection,
		position = 4
	)
	default int autoAlignSpeed()
	{
		return 6;
	}

	@ConfigItem(
		keyName = "hideOwnCharacter",
		name = "Hide Own Character",
		description = "Hide your own 3D character model while First Person mode is active.",
		section = visibilitySection,
		position = 0
	)
	default boolean hideOwnCharacter()
	{
		return true;
	}

	@ConfigItem(
		keyName = "hideOwn2D",
		name = "Hide Own Overhead UI",
		description = "Also hide your own health bar, hitsplats, and overhead prayer icon in First Person.",
		section = visibilitySection,
		position = 1
	)
	default boolean hideOwn2D()
	{
		return false;
	}

	@ConfigItem(
		keyName = "hideOwnPet",
		name = "Hide Own Pet / Follower",
		description = "Hide your own follower pet while First Person mode is active.",
		section = visibilitySection,
		position = 2
	)
	default boolean hideOwnPet()
	{
		return true;
	}
}
