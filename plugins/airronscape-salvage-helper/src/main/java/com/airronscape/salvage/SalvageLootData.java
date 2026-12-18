package com.airronscape.salvage;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Sorting loot from Large salvage and every tier above it, taken from the OSRS Wiki loot tables:
 * Large salvage, Plundered salvage, Martial salvage, Fremennik salvage and Opulent salvage
 * (including the casket, rare seed, herb and gem drop tables those roll).
 * Names are stored lower case and matched against the canonical (unnoted) item name.
 */
final class SalvageLootData
{
	private SalvageLootData()
	{
	}

	private static Set<String> set(String... names)
	{
		Set<String> s = new HashSet<>();
		for (String n : names)
		{
			s.add(n.toLowerCase(Locale.ROOT));
		}
		return Collections.unmodifiableSet(s);
	}

	/** Raw unsorted salvage of every tier. Never highlighted. */
	static final Set<String> RAW_SALVAGE = set(
		"Small salvage", "Fishy salvage", "Barracuda salvage", "Large salvage",
		"Plundered salvage", "Martial salvage", "Fremennik salvage", "Opulent salvage"
	);

	/**
	 * Rare uniques, collection log items, valuables, currency, cannonballs, clues and containers.
	 * Never highlighted in any colour so they are never mistaken for something to drop.
	 */
	static final Set<String> PROTECTED = set(
		// Collection log and rare uniques
		"Sailors' amulet (inert)", "Sailors' amulet", "Facility bottle (empty)", "Facility bottle",
		"Broken compass", "Rusty coin", "Broken sextant", "Salvor's paint", "Smashed mirror",
		"Mouldy doll", "Dragon cannon barrel", "Dragon nails", "Soup",
		// Clues and treasure trail keys
		"Clue scroll (easy)", "Clue scroll (medium)", "Clue scroll (hard)", "Clue scroll (elite)",
		"Clue scroll (master)", "Clue scroll (beginner)", "Clue bottle (easy)", "Clue bottle (medium)",
		"Clue bottle (hard)", "Clue bottle (elite)", "Clue bottle (beginner)", "Clue geode (easy)",
		"Clue geode (medium)", "Clue geode (hard)", "Clue geode (elite)", "Clue geode (beginner)",
		"Clue nest (easy)", "Clue nest (medium)", "Clue nest (hard)", "Clue nest (elite)", "Clue nest (beginner)",
		"Loop half of key", "Tooth half of key", "Crystal key",
		"Scroll box (beginner)", "Scroll box (easy)", "Scroll box (medium)", "Scroll box (hard)",
		"Scroll box (elite)", "Scroll box (master)", "Clue box",
		// Currency
		"Coins", "Platinum token",
		// Cannonballs (kept for boat combat)
		"Bronze cannonball", "Iron cannonball", "Steel cannonball", "Mithril cannonball",
		"Adamant cannonball", "Rune cannonball", "Dragon cannonball",
		// Mega-rare table
		"Rune spear", "Dragon spear", "Shield left half",
		// Containers and storage
		"Casket", "Gem bag", "Open gem bag", "Seed box", "Open seed box", "Plank sack",
		"Log basket", "Open log basket", "Herb sack", "Open herb sack",
		// Teleports
		"Ectophial", "Teleport crystal", "Eternal teleport crystal"
	);

	/** Blue: gems (uncut and cut) and seeds and frags that go in the gem bag or seed box. */
	static final Set<String> BLUE = set(
		// Gems from caskets, the gem drop table and Opulent salvage
		"Uncut sapphire", "Uncut emerald", "Uncut ruby", "Uncut diamond", "Uncut dragonstone",
		"Uncut opal", "Uncut jade", "Uncut red topaz", "Uncut onyx", "Uncut zenyte",
		"Sapphire", "Emerald", "Ruby", "Diamond", "Dragonstone", "Opal", "Jade", "Red topaz", "Onyx", "Zenyte",
		// Sailing seeds and frags (the wiki notes frags can be stored in the seed box)
		"Hemp seed", "Cotton seed", "Camphor seed", "Ironwood seed", "Rosewood seed",
		"Elkhorn frag", "Pillar frag", "Umbral frag",
		// Rare seed drop table (Opulent salvage)
		"Toadflax seed", "Irit seed", "Belladonna seed", "Poison ivy seed", "Avantoe seed",
		"Cactus seed", "Potato cactus seed", "Kwuarm seed", "Snapdragon seed", "Cadantine seed",
		"Lantadyme seed", "Snape grass seed", "Dwarf weed seed", "Torstol seed",
		// Grimy herbs from the useful and combat herb tables (Opulent salvage), kept in the herb sack
		"Grimy avantoe", "Grimy ranarr weed", "Grimy snapdragon", "Grimy torstol", "Grimy kwuarm",
		"Grimy dwarf weed", "Grimy cadantine", "Grimy lantadyme",
		// Clean and grimy variants in case herbs are cleaned while sorting
		"Avantoe", "Ranarr weed", "Snapdragon", "Torstol", "Kwuarm", "Dwarf weed", "Cadantine", "Lantadyme"
	);

	/**
	 * Rings and bracelets from salvage jewellery tables. Controlled by the ring highlight setting:
	 * green (High Alch, default), blue, red, or off.
	 */
	static final Set<String> RINGS = set(
		"Gold ring", "Sapphire ring", "Emerald ring", "Ruby ring", "Diamond ring", "Dragonstone ring",
		"Emerald bracelet", "Ruby bracelet", "Diamond bracelet"
	);

	/**
	 * Green: salvage loot whose High Alchemy value is at least 1,000 gp on the wiki.
	 * The dynamic threshold in settings can add more salvage loot on top of this list.
	 */
	static final Set<String> GREEN = set(
		"Sapphire ring", "Emerald ring", "Emerald bracelet", "Oyster pearls",
		"Mithril scimitar", "Mithril longsword",
		"Mahogany plank",
		"Mahogany repair kit", "Ironwood repair kit",
		"Rune scimitar", "Rune longsword", "Adamant longsword", "Adamant 2h sword", "Green d'hide body",
		"Amulet of power",
		"Archer helm", "Berserker helm", "Farseer helm", "Warrior helm", "Fremennik helm"
	);

	/** Red: low-value junk from sorting Large+ salvage that is normally dropped. */
	static final Set<String> RED = set(
		// Large salvage
		"Steel nails", "Mithril nails", "Teak logs", "Oak plank", "Giant seaweed", "Oyster pearl",
		// Plundered salvage
		"Rum",
		// Martial salvage
		"Adamant arrowtips", "Mithril dart tip", "Adamant dart tip", "Adamant arrow", "Adamant bolts (unf)",
		"Rune arrow", "Mahogany logs", "Camphor logs", "Ironwood logs", "Adamantite nails",
		// Fremennik salvage
		"Raw salmon", "Raw tuna", "Raw lobster", "Raw monkfish", "Mithril ore", "Arctic pine logs",
		"Rune nails", "Rosewood logs", "Astral rune", "Ensouled troll head",
		// Opulent salvage
		"Fish offcuts", "Silver ore", "Silver bar", "Tiara", "Jug of wine", "Spice", "Grey wolf fur", "Silk",
		"Nature talisman", "Chaos talisman", "Cosmic talisman", "Rune javelin",
		// Alternate in-game spelling
		"Adamant bolts(unf)"
	);

	/**
	 * Everything that can come out of sorting Large salvage and above, plus cut gems.
	 * The dynamic High Alchemy threshold only applies to items in this pool, so unrelated
	 * high value items carried in the inventory are left alone.
	 */
	static final Set<String> POOL;

	static
	{
		Set<String> pool = new HashSet<>();
		pool.addAll(BLUE);
		pool.addAll(GREEN);
		pool.addAll(RED);
		pool.addAll(RINGS);
		pool.addAll(PROTECTED);
		POOL = Collections.unmodifiableSet(pool);
	}

	static boolean isSalvageName(String lowerName)
	{
		return RAW_SALVAGE.contains(lowerName);
	}
}
