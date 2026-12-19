package com.airronscape.firstperson;

import java.awt.Color;

public enum ArmStyle
{
	AUTO_ADVENTURER(
		"Auto / Adventurer",
		new Color(122, 82, 54),
		new Color(88, 56, 36),
		new Color(62, 46, 36),
		new Color(216, 174, 138),
		new Color(176, 134, 100),
		true
	),
	KNIGHT_STEEL(
		"Knight Steel",
		new Color(86, 94, 108),
		new Color(56, 62, 74),
		new Color(164, 176, 192),
		new Color(142, 154, 170),
		new Color(98, 108, 124),
		false
	),
	WOODLAND_RANGER(
		"Woodland Ranger",
		new Color(56, 96, 58),
		new Color(38, 68, 42),
		new Color(108, 72, 44),
		new Color(92, 64, 42),
		new Color(64, 44, 28),
		false
	),
	ROBED_MAGE(
		"Robed Mage",
		new Color(54, 62, 132),
		new Color(36, 42, 94),
		new Color(204, 168, 72),
		new Color(214, 174, 140),
		new Color(174, 134, 102),
		false
	);

	private final String label;
	private final Color sleeveLight;
	private final Color sleeveShadow;
	private final Color cuffColor;
	private final Color handLight;
	private final Color handShadow;
	private final boolean sampleEquipment;

	ArmStyle(
		String label,
		Color sleeveLight,
		Color sleeveShadow,
		Color cuffColor,
		Color handLight,
		Color handShadow,
		boolean sampleEquipment
	)
	{
		this.label = label;
		this.sleeveLight = sleeveLight;
		this.sleeveShadow = sleeveShadow;
		this.cuffColor = cuffColor;
		this.handLight = handLight;
		this.handShadow = handShadow;
		this.sampleEquipment = sampleEquipment;
	}

	public Color getSleeveLight()
	{
		return sleeveLight;
	}

	public Color getSleeveShadow()
	{
		return sleeveShadow;
	}

	public Color getCuffColor()
	{
		return cuffColor;
	}

	public Color getHandLight()
	{
		return handLight;
	}

	public Color getHandShadow()
	{
		return handShadow;
	}

	public boolean isSampleEquipment()
	{
		return sampleEquipment;
	}

	@Override
	public String toString()
	{
		return label;
	}
}
