package com.airronscape.controller;

public enum ControllerSlot
{
	AUTO("Auto", -1),
	SLOT_1("Slot 1", 0),
	SLOT_2("Slot 2", 1),
	SLOT_3("Slot 3", 2),
	SLOT_4("Slot 4", 3);

	private final String label;
	private final int index;

	ControllerSlot(String label, int index)
	{
		this.label = label;
		this.index = index;
	}

	int getIndex()
	{
		return index;
	}

	@Override
	public String toString()
	{
		return label;
	}
}
