package com.airronscape.skillcoach;

import net.runelite.api.Skill;

/**
 * Skill pin options for the coach. AUTO_DETECT follows whichever skill last gained XP.
 */
public enum SkillChoice
{
	AUTO_DETECT("Auto-Detect", null),
	ATTACK("Attack", Skill.ATTACK),
	STRENGTH("Strength", Skill.STRENGTH),
	DEFENCE("Defence", Skill.DEFENCE),
	RANGED("Ranged", Skill.RANGED),
	PRAYER("Prayer", Skill.PRAYER),
	MAGIC("Magic", Skill.MAGIC),
	RUNECRAFT("Runecraft", Skill.RUNECRAFT),
	CONSTRUCTION("Construction", Skill.CONSTRUCTION),
	HITPOINTS("Hitpoints", Skill.HITPOINTS),
	AGILITY("Agility", Skill.AGILITY),
	HERBLORE("Herblore", Skill.HERBLORE),
	THIEVING("Thieving", Skill.THIEVING),
	CRAFTING("Crafting", Skill.CRAFTING),
	FLETCHING("Fletching", Skill.FLETCHING),
	SLAYER("Slayer", Skill.SLAYER),
	HUNTER("Hunter", Skill.HUNTER),
	MINING("Mining", Skill.MINING),
	SMITHING("Smithing", Skill.SMITHING),
	FISHING("Fishing", Skill.FISHING),
	COOKING("Cooking", Skill.COOKING),
	FIREMAKING("Firemaking", Skill.FIREMAKING),
	WOODCUTTING("Woodcutting", Skill.WOODCUTTING),
	FARMING("Farming", Skill.FARMING),
	SAILING("Sailing", Skill.SAILING);

	private final String label;
	private final Skill skill;

	SkillChoice(String label, Skill skill)
	{
		this.label = label;
		this.skill = skill;
	}

	public Skill getSkill()
	{
		return skill;
	}

	@Override
	public String toString()
	{
		return label;
	}
}
