package com.airronscape.salvage;

public enum SalvageRingHighlight
{
	GREEN("Green (High Alch)"),
	BLUE("Blue (Keep / Bag)"),
	RED("Red (Drop)"),
	OFF("Off (No highlight)");

	private final String label;

	SalvageRingHighlight(String label)
	{
		this.label = label;
	}

	@Override
	public String toString()
	{
		return label;
	}
}
