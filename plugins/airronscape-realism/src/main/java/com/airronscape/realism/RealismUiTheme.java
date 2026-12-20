package com.airronscape.realism;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum RealismUiTheme
{
	COSMIC_OBSIDIAN(1, "Cosmic Obsidian & Gold"),
	DARK_GLASS(2, "Modern Dark Glass"),
	CLASSIC_OSRS(0, "Classic OSRS (Off)");

	private final int id;
	private final String displayName;

	@Override
	public String toString()
	{
		return displayName;
	}
}
