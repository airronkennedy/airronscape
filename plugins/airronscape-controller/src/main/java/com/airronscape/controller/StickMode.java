package com.airronscape.controller;

public enum StickMode
{
	MOUSE_CURSOR("Mouse Cursor"),
	CAMERA_LOOK("Camera Look"),
	DISABLED("Disabled");

	private final String label;

	StickMode(String label)
	{
		this.label = label;
	}

	@Override
	public String toString()
	{
		return label;
	}
}
