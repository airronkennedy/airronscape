package com.airronscape.controller;

import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

public enum ControllerAction
{
	NONE("None", Kind.NONE, 0),
	LEFT_CLICK("Left Click", Kind.MOUSE, InputEvent.BUTTON1_DOWN_MASK),
	RIGHT_CLICK("Right Click", Kind.MOUSE, InputEvent.BUTTON3_DOWN_MASK),
	MIDDLE_CLICK("Middle Click", Kind.MOUSE, InputEvent.BUTTON2_DOWN_MASK),
	PRECISION_HOLD("Precision Hold (Slow Cursor)", Kind.PRECISION, 0),
	TOGGLE_CROSSHAIR_AIM("Toggle Crosshair Aim (Skyrim Mode)", Kind.CROSSHAIR_AIM, 0),
	TOGGLE_CURSOR_LOCK("Toggle Cursor Lock", Kind.CURSOR_LOCK, 0),
	REPEAT_LEFT_CLICK("Repeat Left Click (3.0-3.5s)", Kind.REPEAT_CLICK, 0),
	SCROLL_UP("Scroll Up (Zoom In)", Kind.SCROLL, -1),
	SCROLL_DOWN("Scroll Down (Zoom Out)", Kind.SCROLL, 1),
	KEY_ESC("Esc Key", Kind.KEY, KeyEvent.VK_ESCAPE),
	KEY_SPACE("Space Key", Kind.KEY, KeyEvent.VK_SPACE),
	KEY_SHIFT("Hold Shift", Kind.KEY, KeyEvent.VK_SHIFT),
	DROP_ITEM("Drop Item (Shift+Click)", Kind.DROP, 0),
	KEY_ENTER("Enter Key", Kind.KEY, KeyEvent.VK_ENTER),
	KEY_1("1 Key", Kind.KEY, KeyEvent.VK_1),
	KEY_2("2 Key", Kind.KEY, KeyEvent.VK_2),
	KEY_3("3 Key", Kind.KEY, KeyEvent.VK_3),
	KEY_4("4 Key", Kind.KEY, KeyEvent.VK_4),
	KEY_F1("F1 Key", Kind.KEY, KeyEvent.VK_F1),
	KEY_F2("F2 Key", Kind.KEY, KeyEvent.VK_F2),
	KEY_F3("F3 Key", Kind.KEY, KeyEvent.VK_F3),
	KEY_F4("F4 Key", Kind.KEY, KeyEvent.VK_F4),
	KEY_F5("F5 Key", Kind.KEY, KeyEvent.VK_F5),
	KEY_F6("F6 Key", Kind.KEY, KeyEvent.VK_F6),
	KEY_F7("F7 Key", Kind.KEY, KeyEvent.VK_F7),
	KEY_F8("F8 Key", Kind.KEY, KeyEvent.VK_F8);

	enum Kind
	{
		NONE,
		MOUSE,
		KEY,
		SCROLL,
		PRECISION,
		CROSSHAIR_AIM,
		CURSOR_LOCK,
		DROP,
		REPEAT_CLICK
	}

	private final String label;
	private final Kind kind;
	private final int code;

	ControllerAction(String label, Kind kind, int code)
	{
		this.label = label;
		this.kind = kind;
		this.code = code;
	}

	Kind getKind()
	{
		return kind;
	}

	int getCode()
	{
		return code;
	}

	@Override
	public String toString()
	{
		return label;
	}
}
