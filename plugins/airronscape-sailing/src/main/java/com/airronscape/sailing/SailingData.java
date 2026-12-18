package com.airronscape.sailing;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.runelite.api.coords.WorldPoint;

public final class SailingData
{
	private SailingData()
	{
	}

	public enum RiskLevel
	{
		SAFE,
		CAUTION,
		AVOID
	}

	public static final class SalvageTier
	{
		public final int sailingLevel;
		public final String shipwreckName;
		public final String salvageName;
		public final double salvageXp;
		public final double sortXp;
		public final String duration;
		public final String regions;
		public final String notableLoot;
		public final String usefulItems;
		public final WorldPoint sampleLocation;

		public SalvageTier(
			int sailingLevel,
			String shipwreckName,
			String salvageName,
			double salvageXp,
			double sortXp,
			String duration,
			String regions,
			String notableLoot,
			String usefulItems,
			WorldPoint sampleLocation)
		{
			this.sailingLevel = sailingLevel;
			this.shipwreckName = shipwreckName;
			this.salvageName = salvageName;
			this.salvageXp = salvageXp;
			this.sortXp = sortXp;
			this.duration = duration;
			this.regions = regions;
			this.notableLoot = notableLoot;
			this.usefulItems = usefulItems;
			this.sampleLocation = sampleLocation;
		}
	}

	public static final class SalvagingHookTier
	{
		public final String name;
		public final int sailingLevel;
		public final int constructionLevel;
		public final String materials;

		public SalvagingHookTier(String name, int sailingLevel, int constructionLevel, String materials)
		{
			this.name = name;
			this.sailingLevel = sailingLevel;
			this.constructionLevel = constructionLevel;
			this.materials = materials;
		}
	}

	public static final class SeaMonster
	{
		public final String name;
		public final int combatLevel;
		public final boolean aggressive;
		public final String note;

		public SeaMonster(String name, int combatLevel, boolean aggressive, String note)
		{
			this.name = name;
			this.combatLevel = combatLevel;
			this.aggressive = aggressive;
			this.note = note;
		}
	}

	public static final class HazardZone
	{
		public final String id;
		public final String name;
		public final String ocean;
		public final String hazardType;
		public final int reqSailing;
		public final int reqConstruction;
		public final int recommendedCombat;
		public final boolean unpassable;
		public final String requiredEquipment;
		public final String monsters;
		public final String effects;
		public final int minX;
		public final int minY;
		public final int maxX;
		public final int maxY;

		public HazardZone(
			String id,
			String name,
			String ocean,
			String hazardType,
			int reqSailing,
			int reqConstruction,
			int recommendedCombat,
			boolean unpassable,
			String requiredEquipment,
			String monsters,
			String effects,
			int minX,
			int minY,
			int maxX,
			int maxY)
		{
			this.id = id;
			this.name = name;
			this.ocean = ocean;
			this.hazardType = hazardType;
			this.reqSailing = reqSailing;
			this.reqConstruction = reqConstruction;
			this.recommendedCombat = recommendedCombat;
			this.unpassable = unpassable;
			this.requiredEquipment = requiredEquipment;
			this.monsters = monsters;
			this.effects = effects;
			this.minX = minX;
			this.minY = minY;
			this.maxX = maxX;
			this.maxY = maxY;
		}

		public boolean contains(WorldPoint p)
		{
			return p != null
				&& p.getX() >= minX && p.getX() <= maxX
				&& p.getY() >= minY && p.getY() <= maxY;
		}

		public boolean isNear(WorldPoint p, int margin)
		{
			return p != null
				&& p.getX() >= (minX - margin) && p.getX() <= (maxX + margin)
				&& p.getY() >= (minY - margin) && p.getY() <= (maxY + margin);
		}

		public RiskLevel evaluateRisk(int sailingLevel, int combatLevel)
		{
			if (unpassable)
			{
				return RiskLevel.AVOID;
			}
			boolean sailingShort = reqSailing > 0 && sailingLevel < reqSailing;
			boolean combatMuchShort = recommendedCombat > 0 && combatLevel < (recommendedCombat - 15);
			boolean combatSlightlyShort = recommendedCombat > 0 && combatLevel < recommendedCombat;

			if (sailingShort || combatMuchShort)
			{
				return RiskLevel.AVOID;
			}
			if (combatSlightlyShort || (reqSailing > 0 && sailingLevel < reqSailing + 5))
			{
				return RiskLevel.CAUTION;
			}
			return RiskLevel.SAFE;
		}
	}

	public static final List<SalvageTier> SALVAGE_TIERS = Collections.unmodifiableList(Arrays.asList(
		new SalvageTier(
			15, "Small shipwreck", "Small salvage", 10.0, 5.5, "~1 min",
			"Ardent Ocean (Bay of Sarim / Mudskipper Sound), Sunset Coast",
			"Rusty locket, Boat bottle (empty), Beginner clue scrolls",
			"Plank sack, Log basket (if banking)",
			new WorldPoint(3120, 2989, 0)),
		new SalvageTier(
			26, "Fisherman's shipwreck", "Fishy salvage", 17.0, 9.0, "~3 min",
			"Ardent Ocean (Catherby Bay, Brimhaven Passage), Northern Kourend",
			"Mouldy block, Boat bottle (empty), Easy clue scrolls",
			"Tackle box, Fish barrel, Plank sack, Knife (fish offcuts)",
			new WorldPoint(2779, 3324, 0)),
		new SalvageTier(
			35, "Barracuda shipwreck", "Barracuda salvage", 31.0, 15.5, "~3 min",
			"Ardent Ocean (The Storm Tempor - needs Oak mast), Western Ocean",
			"Dull knife, Boat bottle, Sailors' amulet (inert), Hemp & Flax seeds, Medium clues",
			"Seed box, Plank sack, Fish barrel, Oak mast+ in Storm Tempor",
			new WorldPoint(2990, 2924, 0)),
		new SalvageTier(
			53, "Large shipwreck", "Large salvage", 48.0, 24.0, "~3 min",
			"Shrouded Ocean, Unquiet Ocean, Northern Fremennik waters",
			"Broken compass, Facility bottle, Hemp/Cotton/Camphor seeds, Elkhorn & Pillar frags",
			"Seed box, Gem sack, Chisel, High Alch runes, Ring of suffering",
			new WorldPoint(2457, 2146, 0)),
		new SalvageTier(
			64, "Pirate shipwreck", "Plundered salvage", 76.0, 31.5, "~3 min",
			"Western Ocean (Piscatoris/Tirannwn), Shrouded Ocean",
			"Rusty coin, Facility bottle (empty), Dragon cannonballs",
			"Gem sack, Chisel, High Alch runes, Adamant keel in crystal waters",
			new WorldPoint(2109, 3669, 0)),
		new SalvageTier(
			73, "Mercenary shipwreck", "Martial salvage", 138.0, 63.5, "~3:15 min",
			"Shrouded Ocean (Southern Expanse / Rainbow Reef - Tangled kelp)",
			"Broken sextant, Facility bottle, Camphor/Ironwood seeds, Dragon cannonballs, Salvor's paint, Umbral frags, Hard clues",
			"Seed box, High Alch runes, Adamant helm+ for Tangled kelp",
			new WorldPoint(1697, 2422, 0)),
		new SalvageTier(
			80, "Fremennik shipwreck", "Fremennik salvage", 162.0, 75.0, "~3:40 min",
			"Northern Ocean (Icy seas - Lunar / Everwinter / Weissmere)",
			"Smashed mirror, Facility bottle, Cotton/Ironwood/Rosewood seeds, Umbral frags",
			"Eternal brazier required, Seed box, Soul bearer, High Alch runes",
			new WorldPoint(2257, 4147, 0)),
		new SalvageTier(
			87, "Merchant shipwreck", "Opulent salvage", 200.0, 95.0, "~4 min",
			"Deep Western Ocean, Northern Ocean (Icy seas), Deep Shrouded Ocean",
			"Mouldy doll, Facility bottle, Dragon cannonballs, Dragon nails, Dragon cannon barrel",
			"Seed box, Silklined herb sack, Gem sack, Ring of wealth, High Alch runes",
			new WorldPoint(1060, 2967, 0))
	));

	public static final List<SalvagingHookTier> SALVAGING_HOOKS = Collections.unmodifiableList(Arrays.asList(
		new SalvagingHookTier("Bronze salvaging hook", 15, 1, "4 Plank, 16 Bronze nails, 6 Bronze bars, 1 Rope"),
		new SalvagingHookTier("Iron salvaging hook", 21, 9, "4 Oak plank, 16 Iron nails, 6 Iron bars, 1 Rope"),
		new SalvagingHookTier("Steel salvaging hook", 27, 18, "4 Teak plank, 16 Steel nails, 6 Steel bars, 3 Lead bars, 1 Rope"),
		new SalvagingHookTier("Mithril salvaging hook", 44, 30, "4 Mahogany plank, 16 Mithril nails, 6 Mithril bars, 3 Lead bars, 1 Rope"),
		new SalvagingHookTier("Adamant salvaging hook", 59, 52, "4 Camphor plank, 16 Adamantite nails, 6 Adamantite bars, 3 Lead bars, 1 Rope"),
		new SalvagingHookTier("Rune salvaging hook", 74, 66, "4 Ironwood plank, 16 Rune nails, 6 Runite bars, 4 Lead & 4 Cupronickel bars, 1 Rope"),
		new SalvagingHookTier("Dragon salvaging hook", 86, 78, "4 Rosewood plank, 16 Dragon nails, 6 Dragon metal sheets, Broken dragon hook, 4 Cupronickel bars, 1 Rope")
	));

	public static final List<SeaMonster> SEA_MONSTERS = Collections.unmodifiableList(Arrays.asList(
		new SeaMonster("Hammerhead shark", 125, true, "Aggressive mid-high sea predator; hits hard on light hulls."),
		new SeaMonster("Pygmy kraken", 150, true, "Aggressive kraken; watch hull HP in deeper oceans."),
		new SeaMonster("Tiger shark", 174, true, "Aggressive deep-sea shark; bring upgraded hull and repair kits."),
		new SeaMonster("Spined kraken", 177, true, "Aggressive kraken; dangerous without strong hull/cannons."),
		new SeaMonster("Veiled kraken", 225, true, "High-level aggressive kraken; avoid at low combat/hull tiers."),
		new SeaMonster("Armoured kraken", 231, true, "High-level aggressive kraken; heavy boat damage."),
		new SeaMonster("Great white shark", 243, true, "High-level aggressive apex predator in deep/outer oceans."),
		new SeaMonster("Vampyre kraken", 311, true, "Extreme-level kraken; avoid unless geared for endgame boat combat."),
		new SeaMonster("Orca", 370, false, "Non-aggressive unless provoked; massive combat level."),
		new SeaMonster("Manta ray", 194, false, "Non-aggressive deep water creature."),
		new SeaMonster("Narwhal", 187, false, "Non-aggressive Northern Ocean creature."),
		new SeaMonster("Albatross", 135, false, "Non-aggressive sea bird."),
		new SeaMonster("Stingray", 106, false, "Non-aggressive."),
		new SeaMonster("Butterfly ray", 83, false, "Non-aggressive."),
		new SeaMonster("Bull shark", 81, false, "Non-aggressive.")
	));

	public static final List<HazardZone> HAZARD_ZONES = Collections.unmodifiableList(Arrays.asList(
		new HazardZone(
			"crandor-reefs",
			"Crandor Jagged Reefs",
			"Ardent Ocean",
			"Jagged reefs",
			0, 0, 0, true,
			"None (no hull or keel can withstand reefs - steer around)",
			"None",
			"Slows boat and deals 5 damage every few ticks (20 at Aehecatl). Always avoid.",
			2810, 3230, 2875, 3305),
		new HazardZone(
			"storm-tempor",
			"The Storm Tempor & Kharazi Strait",
			"Ardent Ocean",
			"Stormy seas",
			24, 11, 50, false,
			"Oak mast and linen sails (or better)",
			"Mid-tier sea creatures",
			"Without Oak mast+: 10 ship damage every few seconds, slowed, crew panic, cannot salvage.",
			2950, 2730, 3160, 2945),
		new HazardZone(
			"shrouded-fetid",
			"Shrouded Ocean - Fetid Waters",
			"Shrouded Ocean",
			"Fetid waters",
			40, 37, 75, false,
			"Inoculation station facility",
			"Hammerhead sharks (125), Pygmy krakens (150)",
			"Without Inoculation station: slowed, 5 damage/few ticks, rapid disease, crew panic.",
			2050, 2450, 2700, 2960),
		new HazardZone(
			"western-crystal",
			"Western Ocean - Crystal-Flecked Waters",
			"Western Ocean",
			"Crystal-flecked waters",
			66, 62, 95, false,
			"Adamant keel (or better)",
			"Hammerhead sharks (125), Tiger sharks (174), Spined krakens (177)",
			"Without Adamant keel+: slowed, 20 ship damage every few seconds, crew panic.",
			1980, 3050, 2350, 3900),
		new HazardZone(
			"shrouded-kelp",
			"Shrouded Ocean - Tangled Kelp & Deep South",
			"Shrouded Ocean",
			"Tangled kelp",
			72, 59, 105, false,
			"Adamant helm (or better)",
			"Tiger sharks (174), Spined krakens (177), Veiled/Armoured krakens (225-231)",
			"Without Adamant helm+: slowed, 4 damage every few ticks, crew panic, aggressive krakens.",
			1600, 2050, 2520, 2440),
		new HazardZone(
			"northern-icy",
			"Northern Ocean - Icy Seas",
			"Northern Ocean",
			"Icy seas",
			78, 72, 110, false,
			"Eternal brazier facility",
			"Great white sharks (243), Armoured krakens (231), Narwhals (187)",
			"Without Eternal brazier: crew freezes, player locks in place, escalating damage to player and boat.",
			1700, 3920, 2920, 4250),
		new HazardZone(
			"deep-western-monsters",
			"Deep Western Ocean - Apex Predators",
			"Western Ocean",
			"High-level aggressive sea monsters",
			80, 66, 115, false,
			"High-tier hull, keel, and repair kits",
			"Great white sharks (243), Veiled/Armoured/Vampyre krakens (225-311)",
			"Dense high-level aggressive predators around Merchant shipwreck waters.",
			960, 2750, 1350, 3200),
		new HazardZone(
			"forgotten-eternal-cold",
			"Forgotten Ocean - Eternal Cold",
			"Forgotten Ocean",
			"Eternal cold (Unpassable)",
			99, 99, 126, true,
			"Not currently bypassable in OSRS",
			"Endgame / unpassable waters",
			"Cannot be safely traversed yet. Steer clear of the far northern Forgotten Ocean.",
			2920, 3950, 3600, 4300)
	));

	/**
	 * Checks if any segment of the given route intersects or passes near a hazard zone
	 * that is CAUTION or AVOID for the player's current Sailing and Combat levels.
	 */
	public static List<HazardZone> findRouteHazards(List<WorldPoint> route, int sailingLevel, int combatLevel)
	{
		if (route == null || route.isEmpty())
		{
			return Collections.emptyList();
		}

		List<HazardZone> hits = new ArrayList<>();
		for (HazardZone zone : HAZARD_ZONES)
		{
			RiskLevel risk = zone.evaluateRisk(sailingLevel, combatLevel);
			if (risk == RiskLevel.SAFE)
			{
				continue;
			}

			boolean touches = false;
			for (int i = 0; i < route.size(); i++)
			{
				WorldPoint a = route.get(i);
				if (zone.isNear(a, 20))
				{
					touches = true;
					break;
				}
				if (i + 1 < route.size())
				{
					WorldPoint b = route.get(i + 1);
					if (segmentIntersectsRect(a.getX(), a.getY(), b.getX(), b.getY(),
						zone.minX - 15, zone.minY - 15, zone.maxX + 15, zone.maxY + 15))
					{
						touches = true;
						break;
					}
				}
			}

			if (touches)
			{
				hits.add(zone);
			}
		}
		return hits;
	}

	public static HazardZone findActiveHazardAt(WorldPoint pos, int sailingLevel, int combatLevel)
	{
		if (pos == null)
		{
			return null;
		}
		HazardZone worst = null;
		for (HazardZone zone : HAZARD_ZONES)
		{
			if (!zone.isNear(pos, 25))
			{
				continue;
			}
			RiskLevel risk = zone.evaluateRisk(sailingLevel, combatLevel);
			if (risk == RiskLevel.AVOID)
			{
				return zone;
			}
			if (risk == RiskLevel.CAUTION && worst == null)
			{
				worst = zone;
			}
		}
		return worst;
	}

	private static boolean segmentIntersectsRect(int x1, int y1, int x2, int y2, int minX, int minY, int maxX, int maxY)
	{
		// Sample points along the segment (simple, fast, exact enough for tile grids).
		int dx = x2 - x1;
		int dy = y2 - y1;
		int steps = Math.max(1, Math.max(Math.abs(dx), Math.abs(dy)) / 10);
		for (int s = 0; s <= steps; s++)
		{
			double t = (double) s / steps;
			int x = (int) Math.round(x1 + dx * t);
			int y = (int) Math.round(y1 + dy * t);
			if (x >= minX && x <= maxX && y >= minY && y <= maxY)
			{
				return true;
			}
		}
		return false;
	}
}
