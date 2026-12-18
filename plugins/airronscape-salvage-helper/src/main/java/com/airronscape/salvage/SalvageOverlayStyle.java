package com.airronscape.salvage;

public enum SalvageOverlayStyle
{
	FILLED_BOX("Filled Box"),
	FILLED_BORDER("Filled + Border");

	private final String label;

	SalvageOverlayStyle(String label)
	{
		this.label = label;
	}

	@Override
	public String toString()
	{
		return label;
	}
}
