package com.airronscape.sailingplanner;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.runelite.api.Quest;
import net.runelite.api.Skill;

/**
 * Verified OSRS Sailing quest requirements and curated Fast vs. Low-Effort AFK training methods.
 */
public final class SailingQuestData
{
	private SailingQuestData()
	{
	}

	public static final class QuestSpec
	{
		private final Quest quest;
		private final String name;
		private final String difficulty;
		private final String length;
		private final int sailingXpReward;
		private final String startLocation;
		private final String unlockSummary;
		private final Map<Skill, Integer> skillRequirements;
		private final List<Quest> questPrerequisites;

		public QuestSpec(
			Quest quest,
			String name,
			String difficulty,
			String length,
			int sailingXpReward,
			String startLocation,
			String unlockSummary,
			Map<Skill, Integer> skillRequirements,
			List<Quest> questPrerequisites)
		{
			this.quest = quest;
			this.name = name;
			this.difficulty = difficulty;
			this.length = length;
			this.sailingXpReward = sailingXpReward;
			this.startLocation = startLocation;
			this.unlockSummary = unlockSummary;
			this.skillRequirements = Collections.unmodifiableMap(skillRequirements);
			this.questPrerequisites = Collections.unmodifiableList(questPrerequisites);
		}

		public Quest getQuest()
		{
			return quest;
		}

		public String getName()
		{
			return name;
		}

		public String getDifficulty()
		{
			return difficulty;
		}

		public String getLength()
		{
			return length;
		}

		public int getSailingXpReward()
		{
			return sailingXpReward;
		}

		public String getStartLocation()
		{
			return startLocation;
		}

		public String getUnlockSummary()
		{
			return unlockSummary;
		}

		public Map<Skill, Integer> getSkillRequirements()
		{
			return skillRequirements;
		}

		public List<Quest> getQuestPrerequisites()
		{
			return questPrerequisites;
		}
	}

	public static final class TrainingMethod
	{
		private final int minLevel;
		private final String afkMethod;
		private final int afkXpPerHour;
		private final String fastMethod;
		private final int fastXpPerHour;

		public TrainingMethod(int minLevel, String afkMethod, int afkXpPerHour, String fastMethod, int fastXpPerHour)
		{
			this.minLevel = minLevel;
			this.afkMethod = afkMethod;
			this.afkXpPerHour = afkXpPerHour;
			this.fastMethod = fastMethod;
			this.fastXpPerHour = fastXpPerHour;
		}

		public int getMinLevel()
		{
			return minLevel;
		}

		public String getAfkMethod()
		{
			return afkMethod;
		}

		public int getAfkXpPerHour()
		{
			return afkXpPerHour;
		}

		public String getFastMethod()
		{
			return fastMethod;
		}

		public int getFastXpPerHour()
		{
			return fastXpPerHour;
		}
	}

	public static final List<QuestSpec> SAILING_QUESTS = Collections.unmodifiableList(Arrays.asList(
		new QuestSpec(
			Quest.PANDEMONIUM,
			"Pandemonium",
			"Novice",
			"Short",
			300,
			"Will & Anne, Port Sarim docks",
			"Unlocks the Sailing skill",
			skills(),
			Collections.emptyList()
		),
		new QuestSpec(
			Quest.PRYING_TIMES,
			"Prying Times",
			"Intermediate",
			"Short",
			800,
			"'Squawking' Steve Beanie, Pandemonium pub",
			"Unlocks the Crowbar Sailing tool",
			skills(Skill.SAILING, 12, Skill.SMITHING, 30),
			Arrays.asList(Quest.PANDEMONIUM, Quest.THE_KNIGHTS_SWORD)
		),
		new QuestSpec(
			Quest.CURRENT_AFFAIRS,
			"Current Affairs",
			"Novice",
			"Short",
			1400,
			"Arhein, Catherby docks",
			"Unlocks the Current Duck Sailing tool",
			skills(Skill.SAILING, 22, Skill.FISHING, 10),
			Collections.singletonList(Quest.PANDEMONIUM)
		),
		new QuestSpec(
			Quest.CRAB_QUEST,
			"Crab Quest",
			"Intermediate",
			"Short",
			10000,
			"Strange bottle, Dognose Island (NW of Great Conch)",
			"10,000 Sailing XP reward",
			skills(Skill.SAILING, 40, Skill.FISHING, 30),
			Collections.emptyList()
		),
		new QuestSpec(
			Quest.TROUBLED_TORTUGANS,
			"Troubled Tortugans",
			"Experienced",
			"Medium",
			10000,
			"Injured tortugan, Remote Island (Unquiet Ocean)",
			"Unlocks access to the Great Conch",
			skills(
				Skill.SAILING, 45,
				Skill.SLAYER, 51,
				Skill.CONSTRUCTION, 48,
				Skill.HUNTER, 45,
				Skill.WOODCUTTING, 40,
				Skill.CRAFTING, 34
			),
			Collections.singletonList(Quest.PANDEMONIUM)
		),
		new QuestSpec(
			Quest.THE_RED_REEF,
			"The Red Reef",
			"Experienced",
			"Medium",
			15000,
			"Elder Raley, Great Conch",
			"Unlocks Red Reef trees & 15k Sailing XP",
			skills(Skill.SAILING, 52, Skill.SMITHING, 48),
			Arrays.asList(Quest.TROUBLED_TORTUGANS, Quest.PANDEMONIUM)
		),
		new QuestSpec(
			Quest.FALLEN_FROM_GRACE,
			"Fallen From Grace",
			"Experienced",
			"Short",
			12500,
			"Cormac, Auchrie (Wyrmscraig)",
			"Unlocks Wyrmscraig training & repeatable boss",
			skills(
				Skill.SAILING, 62,
				Skill.CRAFTING, 60,
				Skill.MINING, 53,
				Skill.RUNECRAFT, 47
			),
			Collections.singletonList(Quest.PANDEMONIUM)
		),
		new QuestSpec(
			Quest.THE_GRAVEYARD,
			"The Graveyard",
			"Master",
			"Medium",
			35000,
			"Olaf Hradson, east of Rellekka",
			"Unlocks new Agility area & 35k Sailing XP",
			skills(
				Skill.SAILING, 65,
				Skill.AGILITY, 65,
				Skill.WOODCUTTING, 56,
				Skill.FLETCHING, 54
			),
			Arrays.asList(Quest.THE_FREMENNIK_EXILES, Quest.OLAFS_QUEST, Quest.PANDEMONIUM)
		)
	));

	private static final Map<Skill, List<TrainingMethod>> TRAINING_METHODS = buildTrainingMethods();

	private static Map<Skill, Integer> skills(Object... pairs)
	{
		Map<Skill, Integer> map = new LinkedHashMap<>();
		for (int i = 0; i + 1 < pairs.length; i += 2)
		{
			map.put((Skill) pairs[i], (Integer) pairs[i + 1]);
		}
		return map;
	}

	private static Map<Skill, List<TrainingMethod>> buildTrainingMethods()
	{
		Map<Skill, List<TrainingMethod>> m = new EnumMap<>(Skill.class);

		m.put(Skill.SAILING, Arrays.asList(
			new TrainingMethod(1, "Port tasks & early sea charting", 15000, "Pandemonium + port deliveries", 22000),
			new TrainingMethod(15, "Shipwreck salvaging (AFK hook)", 25000, "Barracuda Trials & charting", 40000),
			new TrainingMethod(35, "Barracuda / Large shipwreck salvage", 38000, "Sailing quests + Jubbly Jive trials", 65000),
			new TrainingMethod(50, "Pirate / Mercenary shipwreck salvage", 52000, "High-tier Barracuda Trials", 85000)
		));

		m.put(Skill.SMITHING, Arrays.asList(
			new TrainingMethod(1, "The Knight's Sword quest (1-29 instant)", 60000, "The Knight's Sword -> Iron/Steel bars", 65000),
			new TrainingMethod(30, "Cannonballs or Iron/Steel dart tips", 22000, "Giants' Foundry or Blast Furnace Steel", 110000),
			new TrainingMethod(40, "Goldsmith gauntlets / Cannonballs", 28000, "Blast Furnace Gold bars (with gauntlets)", 250000)
		));

		m.put(Skill.FISHING, Arrays.asList(
			new TrainingMethod(1, "Sea Slug quest (1-24) or Shrimp/Sardine", 18000, "Sea Slug quest -> Fly fishing trout", 35000),
			new TrainingMethod(20, "Fly fishing at Barbarian Village", 32000, "Fly fishing (drop) or Tempoross at 35+", 55000)
		));

		m.put(Skill.CONSTRUCTION, Arrays.asList(
			new TrainingMethod(1, "Daddy's Home miniquest + Mahogany Homes", 45000, "Crude/Wooden chairs -> Oak chairs (19)", 120000),
			new TrainingMethod(33, "Mahogany Homes (Oak/Teak contracts)", 95000, "Oak larders in POH (33-48)", 280000)
		));

		m.put(Skill.CRAFTING, Arrays.asList(
			new TrainingMethod(1, "Flax spinning / Gold bracelets at Edgeville", 28000, "Cutting sapphires/emeralds at bank", 140000),
			new TrainingMethod(34, "Molten glass blowing (unpowered orbs at 46)", 65000, "Cutting rubies/diamonds or D'hide bodies", 240000)
		));

		m.put(Skill.HUNTER, Arrays.asList(
			new TrainingMethod(1, "Varrock Museum quiz (1-9) + Birdhouse runs", 35000, "Copper longtails -> Ruby harvest / Lizards", 45000),
			new TrainingMethod(29, "Birdhouse runs (passive) / Swamp lizards", 40000, "Swamp lizards (29) -> Falconry (43)", 75000)
		));

		m.put(Skill.SLAYER, Arrays.asList(
			new TrainingMethod(1, "Auto-retaliate tasks at Mazchna/Vannaka + Cannon", 16000, "Wilderness Slayer or Konar/Nieve tasks", 28000),
			new TrainingMethod(35, "Vannaka / Chaeldar AFK melee or safespot tasks", 20000, "Cannonable tasks + Expeditious bracelets", 35000)
		));

		m.put(Skill.WOODCUTTING, Arrays.asList(
			new TrainingMethod(1, "Trees -> Oaks (15) -> Willows (30) at Draynor", 28000, "Teak trees at 35 (drop logs)", 55000),
			new TrainingMethod(35, "Willow/Maple trees at Seers' or Forestry", 38000, "Teak trees (35-56) at Castle Wars/Fossil Island", 75000)
		));

		m.put(Skill.MINING, Arrays.asList(
			new TrainingMethod(1, "Shooting Stars (super AFK, 10+)", 22000, "Powermining Iron ore at Al Kharid / Guild", 45000),
			new TrainingMethod(30, "Motherlode Mine or Shooting Stars", 28000, "Powermining Iron ore (3-rock spot)", 60000)
		));

		m.put(Skill.RUNECRAFT, Arrays.asList(
			new TrainingMethod(1, "Guardians of the Rift (casual) + Temple of the Eye", 26000, "Temple of the Eye -> Lava runes (23+)", 50000),
			new TrainingMethod(27, "Guardians of the Rift (low-effort portals)", 34000, "Lava runes (Binding necklace + Magic Imbue)", 65000)
		));

		m.put(Skill.AGILITY, Arrays.asList(
			new TrainingMethod(1, "Tourist Trap + Rooftop courses (Draynor/Varrock)", 18000, "Canifis (40) -> Falador (50) rooftops", 30000),
			new TrainingMethod(52, "Wilderness / Seers' Village Rooftop (60+)", 42000, "Hallowed Sepulchre (52+) or Seers' w/ Kandarin Hard", 56000)
		));

		m.put(Skill.FLETCHING, Arrays.asList(
			new TrainingMethod(1, "Stringing/cutting Oak/Willow/Maple longbows", 55000, "Mithril/Adamant darts (zero-bank)", 350000),
			new TrainingMethod(35, "Willow (35) -> Maple (50) longbows (u) at bank", 70000, "Broad arrows (52) or Steel/Mithril darts", 400000)
		));

		return Collections.unmodifiableMap(m);
	}

	public static TrainingMethod getTrainingMethod(Skill skill, int currentLevel)
	{
		List<TrainingMethod> list = TRAINING_METHODS.get(skill);
		if (list == null || list.isEmpty())
		{
			return new TrainingMethod(1, "Standard low-effort training", 25000, "Fastest skilling method for your bracket", 50000);
		}
		TrainingMethod best = list.get(0);
		for (TrainingMethod tm : list)
		{
			if (currentLevel >= tm.getMinLevel())
			{
				best = tm;
			}
		}
		return best;
	}

	public static String formatQuestName(Quest quest)
	{
		for (QuestSpec spec : SAILING_QUESTS)
		{
			if (spec.getQuest() == quest)
			{
				return spec.getName();
			}
		}
		String raw = quest.getName();
		return (raw != null && !raw.isEmpty()) ? raw : quest.name().replace('_', ' ');
	}
}
