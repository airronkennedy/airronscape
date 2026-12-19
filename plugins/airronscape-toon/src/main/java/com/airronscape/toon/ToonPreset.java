package com.airronscape.toon;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ToonPreset
{
	COMIC_BORDERLANDS(0, "Comic / Borderlands"),
	WIND_WAKER(1, "Wind Waker"),
	COZY_STORYBOOK(2, "Cozy Storybook");

	private final int id;
	private final String displayName;

	@Override
	public String toString()
	{
		return displayName;
	}
}
