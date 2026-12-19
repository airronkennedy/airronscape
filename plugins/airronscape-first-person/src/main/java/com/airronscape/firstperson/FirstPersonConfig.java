package com.airronscape.firstperson;

import java.awt.event.KeyEvent;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Keybind;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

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
		name = "Crosshair & Targeting",
		description = "Skyrim-style center crosshair and hovered object prompt.",
		position = 1
	)
	String crosshairSection = "crosshair";

	@ConfigSection(
		name = "Camera Position",
		description = "Eye height, forward offset, and look behavior.",
		position = 2
	)
	String cameraSection = "camera";

	@ConfigSection(
		name = "First-Person Arms",
		description = "Animated first-person arms and equipped weapon/shield viewmodel.",
		position = 3
	)
	String armsSection = "arms";

	@ConfigSection(
		name = "Controller / Gamepad",
		description = "Legacy built-in controller support (use standalone Airronscape Controller instead).",
		position = 4,
		closedByDefault = true
	)
	String controllerSection = "controller";

	@ConfigSection(
		name = "Visibility",
		description = "Hide your own model or followers so they do not block the view.",
		position = 5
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

	@ConfigItem(
		keyName = "showCrosshair",
		name = "Show Center Crosshair",
		description = "Show a crisp Skyrim-style crosshair at the exact center of the 3D viewport while in First Person.",
		section = crosshairSection,
		position = 0
	)
	default boolean showCrosshair()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showTargetPrompt",
		name = "Show Target Prompt",
		description = "Display the top interactable action (such as Open Chest or Talk-to Banker) directly below the crosshair.",
		section = crosshairSection,
		position = 1
	)
	default boolean showTargetPrompt()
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
		keyName = "showFirstPersonArms",
		name = "Show First-Person Arms",
		description = "Render animated first-person arms holding your currently equipped weapon and shield.",
		section = armsSection,
		position = 0
	)
	default boolean showFirstPersonArms()
	{
		return true;
	}

	@Range(min = 60, max = 160)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "armsScale",
		name = "Arms Scale",
		description = "Scale of the first-person arms and equipped gear viewmodel (60% to 160%).",
		section = armsSection,
		position = 1
	)
	default int armsScale()
	{
		return 100;
	}

	@ConfigItem(
		keyName = "cartoonInkOutlines",
		name = "Cartoon Ink Outlines",
		description = "Draw bold dark comic ink outlines on arms and held equipment to match Airronscape Toon.",
		section = armsSection,
		position = 2
	)
	default boolean cartoonInkOutlines()
	{
		return true;
	}

	@ConfigItem(
		keyName = "armStyle",
		name = "Arm Style",
		description = "Sleeve and gauntlet style (Auto adapts subtly to your equipped torso and gloves).",
		section = armsSection,
		position = 3
	)
	default ArmStyle armStyle()
	{
		return ArmStyle.AUTO_ADVENTURER;
	}

	@ConfigItem(
		keyName = "enableControllerSupport",
		name = "Enable Controller Support",
		description = "Legacy built-in controller support (off by default - use the standalone Airronscape Controller plugin instead so buttons don't double-fire).",
		section = controllerSection,
		position = 0
	)
	default boolean enableControllerSupport()
	{
		return false;
	}

	@Range(min = 20, max = 200)
	@ConfigItem(
		keyName = "controllerLookSensitivity",
		name = "Look Sensitivity",
		description = "Right-stick camera rotation speed.",
		section = controllerSection,
		position = 1
	)
	default int controllerLookSensitivity()
	{
		return 100;
	}

	@Range(min = 100, max = 1400)
	@ConfigItem(
		keyName = "controllerCursorSpeed",
		name = "Cursor Speed",
		description = "Left-stick mouse cursor speed in pixels per second.",
		section = controllerSection,
		position = 2
	)
	default int controllerCursorSpeed()
	{
		return 650;
	}

	@Range(min = 5, max = 40)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "stickDeadzone",
		name = "Stick Deadzone",
		description = "Analog stick deadzone percentage to prevent drift.",
		section = controllerSection,
		position = 3
	)
	default int stickDeadzone()
	{
		return 18;
	}

	@ConfigItem(
		keyName = "invertLookY",
		name = "Invert Look Y",
		description = "Invert vertical camera look on the right analog stick.",
		section = controllerSection,
		position = 4
	)
	default boolean invertLookY()
	{
		return false;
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
