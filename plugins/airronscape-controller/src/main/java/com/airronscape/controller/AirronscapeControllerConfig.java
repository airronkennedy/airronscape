package com.airronscape.controller;

import java.awt.event.KeyEvent;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Keybind;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

@ConfigGroup("airronscapeController")
public interface AirronscapeControllerConfig extends Config
{
	@ConfigSection(name = "Controller", description = "Controller slot and status overlay.", position = 0)
	String controllerSection = "controller";

	@ConfigSection(name = "Sticks", description = "Stick modes, Crosshair Aim, cursor speed, precision, and cursor lock.", position = 1)
	String sticksSection = "sticks";

	@ConfigSection(name = "Button Bindings", description = "Choose the action for each controller button.", position = 2, closedByDefault = true)
	String bindingsSection = "bindings";

	@ConfigItem(
		keyName = "controllerSlot",
		name = "Controller Slot",
		description = "Auto uses the first connected controller (slots 1-4).",
		section = controllerSection,
		position = 0
	)
	default ControllerSlot controllerSlot()
	{
		return ControllerSlot.AUTO;
	}

	@ConfigItem(
		keyName = "showStatusOverlay",
		name = "Show Status Overlay",
		description = "Show a small on-screen PAD badge with the active mode (AIM, FREE, LOCKED) and the Y REPEAT on/off pill.",
		section = controllerSection,
		position = 1
	)
	default boolean showStatusOverlay()
	{
		return true;
	}

	@ConfigItem(
		keyName = "crosshairAimEnabled",
		name = "Crosshair Aim (Skyrim Mode)",
		description = "Snaps the cursor to the exact 3D viewport center so looking at a chest, NPC, or object with the right stick highlights it and pressing A interacts immediately. Press Back/View to toggle Free Cursor for inventory and menus.",
		section = sticksSection,
		position = 0
	)
	default boolean crosshairAimEnabled()
	{
		return false;
	}

	@ConfigItem(
		keyName = "crosshairAimToggleKey",
		name = "Crosshair Aim Hotkey",
		description = "Keyboard hotkey that toggles Skyrim-style Crosshair Aim on or off. Pressing Esc also turns Crosshair Aim off.",
		section = sticksSection,
		position = 1
	)
	default Keybind crosshairAimToggleKey()
	{
		return new Keybind(KeyEvent.VK_F9, 0);
	}

	@ConfigItem(
		keyName = "leftStickMode",
		name = "Left Stick Mode",
		description = "What the left analog stick controls (used in Free Cursor mode or when a right-click menu is open).",
		section = sticksSection,
		position = 2
	)
	default StickMode leftStickMode()
	{
		return StickMode.MOUSE_CURSOR;
	}

	@ConfigItem(
		keyName = "rightStickMode",
		name = "Right Stick Mode",
		description = "What the right analog stick controls.",
		section = sticksSection,
		position = 3
	)
	default StickMode rightStickMode()
	{
		return StickMode.CAMERA_LOOK;
	}

	@Range(min = 100, max = 1600)
	@ConfigItem(
		keyName = "cursorSpeed",
		name = "Cursor Speed",
		description = "Mouse cursor speed in pixels per second at full stick tilt.",
		section = sticksSection,
		position = 4
	)
	default int cursorSpeed()
	{
		return 650;
	}

	@Range(min = 10, max = 75)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "precisionMultiplier",
		name = "Precision Slow-Down",
		description = "Cursor speed while holding the Precision Hold button, as a percentage of normal speed.",
		section = sticksSection,
		position = 5
	)
	default int precisionMultiplier()
	{
		return 30;
	}

	@ConfigItem(
		keyName = "cursorLockEnabled",
		name = "Cursor Lock",
		description = "Locks the cursor in place so stick movement cannot move it (toggleable with the Toggle Cursor Lock button, default L3).",
		section = sticksSection,
		position = 6
	)
	default boolean cursorLockEnabled()
	{
		return false;
	}

	@Range(min = 20, max = 200)
	@ConfigItem(
		keyName = "lookSensitivity",
		name = "Camera Look Sensitivity",
		description = "Camera rotation speed for sticks set to Camera Look.",
		section = sticksSection,
		position = 7
	)
	default int lookSensitivity()
	{
		return 100;
	}

	@Range(min = 5, max = 40)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "stickDeadzone",
		name = "Stick Deadzone",
		description = "Analog stick deadzone percentage to prevent drift.",
		section = sticksSection,
		position = 8
	)
	default int stickDeadzone()
	{
		return 18;
	}

	@ConfigItem(
		keyName = "invertCameraY",
		name = "Invert Camera Y",
		description = "Invert vertical camera look.",
		section = sticksSection,
		position = 9
	)
	default boolean invertCameraY()
	{
		return false;
	}

	@ConfigItem(
		keyName = "bindA",
		name = "A Button",
		description = "Action for A Button.",
		section = bindingsSection,
		position = 0
	)
	default ControllerAction bindA()
	{
		return ControllerAction.LEFT_CLICK;
	}

	@ConfigItem(
		keyName = "bindB",
		name = "B Button",
		description = "Action for B Button.",
		section = bindingsSection,
		position = 1
	)
	default ControllerAction bindB()
	{
		return ControllerAction.RIGHT_CLICK;
	}

	@ConfigItem(
		keyName = "bindX",
		name = "X Button",
		description = "Action for X Button. Drop Item needs OSRS setting Shift click to drop items turned on.",
		section = bindingsSection,
		position = 2
	)
	default ControllerAction bindX()
	{
		return ControllerAction.DROP_ITEM;
	}

	@ConfigItem(
		keyName = "bindY",
		name = "Y Button",
		description = "Action for Y Button. Repeat Left Click toggles randomized 3.0-3.5s left-clicking while focused.",
		section = bindingsSection,
		position = 3
	)
	default ControllerAction bindY()
	{
		return ControllerAction.REPEAT_LEFT_CLICK;
	}

	@ConfigItem(
		keyName = "bindLB",
		name = "LB (Left Bumper)",
		description = "Action for LB (Left Bumper).",
		section = bindingsSection,
		position = 4
	)
	default ControllerAction bindLB()
	{
		return ControllerAction.SCROLL_DOWN;
	}

	@ConfigItem(
		keyName = "bindRB",
		name = "RB (Right Bumper)",
		description = "Action for RB (Right Bumper).",
		section = bindingsSection,
		position = 5
	)
	default ControllerAction bindRB()
	{
		return ControllerAction.SCROLL_UP;
	}

	@ConfigItem(
		keyName = "bindLT",
		name = "LT (Left Trigger)",
		description = "Action for LT (Left Trigger).",
		section = bindingsSection,
		position = 6
	)
	default ControllerAction bindLT()
	{
		return ControllerAction.PRECISION_HOLD;
	}

	@ConfigItem(
		keyName = "bindRT",
		name = "RT (Right Trigger)",
		description = "Action for RT (Right Trigger).",
		section = bindingsSection,
		position = 7
	)
	default ControllerAction bindRT()
	{
		return ControllerAction.LEFT_CLICK;
	}

	@ConfigItem(
		keyName = "bindL3",
		name = "L3 (Left Stick Click)",
		description = "Action for L3 (Left Stick Click).",
		section = bindingsSection,
		position = 8
	)
	default ControllerAction bindL3()
	{
		return ControllerAction.TOGGLE_CURSOR_LOCK;
	}

	@ConfigItem(
		keyName = "bindR3",
		name = "R3 (Right Stick Click)",
		description = "Action for R3 (Right Stick Click).",
		section = bindingsSection,
		position = 9
	)
	default ControllerAction bindR3()
	{
		return ControllerAction.KEY_F8;
	}

	@ConfigItem(
		keyName = "bindStart",
		name = "Start / Menu",
		description = "Action for Start / Menu.",
		section = bindingsSection,
		position = 10
	)
	default ControllerAction bindStart()
	{
		return ControllerAction.KEY_ESC;
	}

	@ConfigItem(
		keyName = "bindBack",
		name = "Back / View",
		description = "Action for Back / View. Default toggles between Skyrim Crosshair Aim and Free Cursor.",
		section = bindingsSection,
		position = 11
	)
	default ControllerAction bindBack()
	{
		return ControllerAction.TOGGLE_CROSSHAIR_AIM;
	}

	@ConfigItem(
		keyName = "bindDpadUp",
		name = "D-Pad Up",
		description = "Action for D-Pad Up.",
		section = bindingsSection,
		position = 12
	)
	default ControllerAction bindDpadUp()
	{
		return ControllerAction.KEY_F1;
	}

	@ConfigItem(
		keyName = "bindDpadRight",
		name = "D-Pad Right",
		description = "Action for D-Pad Right.",
		section = bindingsSection,
		position = 13
	)
	default ControllerAction bindDpadRight()
	{
		return ControllerAction.KEY_F2;
	}

	@ConfigItem(
		keyName = "bindDpadDown",
		name = "D-Pad Down",
		description = "Action for D-Pad Down.",
		section = bindingsSection,
		position = 14
	)
	default ControllerAction bindDpadDown()
	{
		return ControllerAction.KEY_F3;
	}

	@ConfigItem(
		keyName = "bindDpadLeft",
		name = "D-Pad Left",
		description = "Action for D-Pad Left.",
		section = bindingsSection,
		position = 15
	)
	default ControllerAction bindDpadLeft()
	{
		return ControllerAction.KEY_F4;
	}
}
