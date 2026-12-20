package com.airronscape.realism;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum RealismPreset
{
	REALISTIC_DAY(0, "Realistic Day"),
	GOLDEN_HOUR(1, "Golden Hour"),
	MOODY_SKYRIM(2, "Moody Skyrim"),
	MOONLIT_NIGHT(3, "Moonlit Night");

	private final int id;
	private final String displayName;

	@Override
	public String toString()
	{
		return displayName;
	}
}
