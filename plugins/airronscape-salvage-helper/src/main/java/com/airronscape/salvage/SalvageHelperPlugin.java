package com.airronscape.salvage;

import com.google.inject.Provides;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.Item;
import net.runelite.api.ItemComposition;
import net.runelite.api.ItemContainer;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.game.ItemManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;

/**
 * Visual inventory overlay only. It never clicks, drops, alchs or moves items.
 */
@Slf4j
@PluginDescriptor(
	name = "Airronscape Salvage Inventory Helper",
	description = "Highlights salvage sorting loot in your inventory: red to drop, green to High Alch (including rings), blue for gems, seeds and herbs.",
	tags = {"airronscape", "sailing", "salvage", "salvaging", "inventory", "overlay", "alchemy", "gems", "seeds"}
)
public class SalvageHelperPlugin extends Plugin
{
	enum Category
	{
		NONE, DROP, ALCH, GEMS_SEEDS
	}

	@Inject
	private Client client;

	@Inject
	private ItemManager itemManager;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private SalvageHelperOverlay overlay;

	@Inject
	private SalvageHelperConfig config;

	private volatile Set<String> customDrop = Collections.emptySet();
	private volatile Set<String> customAlch = Collections.emptySet();
	private volatile Set<String> customBlue = Collections.emptySet();
	private volatile Set<String> ignore = Collections.emptySet();

	@Override
	protected void startUp()
	{
		reloadLists();
		overlayManager.add(overlay);
		log.debug("Airronscape Salvage Inventory Helper started");
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(overlay);
		log.debug("Airronscape Salvage Inventory Helper stopped");
	}

	@Provides
	SalvageHelperConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(SalvageHelperConfig.class);
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (SalvageHelperConfig.GROUP.equals(event.getGroup()))
		{
			reloadLists();
		}
	}

	private void reloadLists()
	{
		customDrop = parseList(config.customDrop());
		customAlch = parseList(config.customAlch());
		customBlue = parseList(config.customGemsSeeds());
		ignore = parseList(config.ignoreItems());
	}

	static Set<String> parseList(String csv)
	{
		if (csv == null || csv.trim().isEmpty())
		{
			return Collections.emptySet();
		}
		Set<String> out = new HashSet<>();
		for (String part : csv.split(","))
		{
			String n = normalize(part);
			if (!n.isEmpty())
			{
				out.add(n);
			}
		}
		return out;
	}

	static String normalize(String name)
	{
		if (name == null)
		{
			return "";
		}
		return name.replace('\u00A0', ' ').trim().toLowerCase(Locale.ROOT);
	}

	/** True when the optional "only while holding salvage" filter allows highlighting. */
	boolean isActive()
	{
		if (!config.onlyWhileSalvaging())
		{
			return true;
		}
		ItemContainer inv = client.getItemContainer(InventoryID.INV);
		if (inv == null)
		{
			return false;
		}
		for (Item item : inv.getItems())
		{
			if (item == null || item.getId() <= 0)
			{
				continue;
			}
			String name = canonicalName(item.getId());
			if (name.isEmpty())
			{
				continue;
			}
			if (SalvageLootData.RAW_SALVAGE.contains(name) && !name.equals("small salvage")
				&& !name.equals("fishy salvage") && !name.equals("barracuda salvage"))
			{
				return true;
			}
			if (name.contains("salvaging hook"))
			{
				return true;
			}
		}
		return false;
	}

	private String canonicalName(int itemId)
	{
		int canonical = itemManager.canonicalize(itemId);
		ItemComposition comp = itemManager.getItemComposition(canonical);
		return comp == null ? "" : normalize(comp.getName());
	}

	Category classify(int itemId)
	{
		if (itemId <= 0)
		{
			return Category.NONE;
		}

		ItemComposition original = itemManager.getItemComposition(itemId);
		if (original == null)
		{
			return Category.NONE;
		}
		boolean noted = original.getNote() != -1;
		if (noted && !config.highlightNoted())
		{
			return Category.NONE;
		}

		int canonical = itemManager.canonicalize(itemId);
		ItemComposition comp = canonical == itemId ? original : itemManager.getItemComposition(canonical);
		if (comp == null)
		{
			return Category.NONE;
		}
		String name = normalize(comp.getName());
		if (name.isEmpty() || name.equals("null"))
		{
			return Category.NONE;
		}

		// Ignore list always wins.
		if (ignore.contains(name))
		{
			return Category.NONE;
		}

		// Custom overrides, highest priority first: blue, green, red.
		if (customBlue.contains(name))
		{
			return config.highlightGemsSeeds() ? Category.GEMS_SEEDS : Category.NONE;
		}
		if (customAlch.contains(name))
		{
			return config.highlightAlch() ? Category.ALCH : Category.NONE;
		}
		if (customDrop.contains(name))
		{
			return config.highlightDrop() ? Category.DROP : Category.NONE;
		}

		// Raw salvage, rares, uniques, currency, cannonballs, clues and containers stay unmarked.
		if (SalvageLootData.RAW_SALVAGE.contains(name) || SalvageLootData.PROTECTED.contains(name)
			|| name.startsWith("clue scroll") || name.contains("cannonball") || name.endsWith(" salvage"))
		{
			return Category.NONE;
		}

		// Rings and bracelets follow the ring highlight setting.
		if (SalvageLootData.RINGS.contains(name))
		{
			switch (config.ringHighlight())
			{
				case GREEN:
					return config.highlightAlch() ? Category.ALCH : Category.NONE;
				case BLUE:
					return config.highlightGemsSeeds() ? Category.GEMS_SEEDS : Category.NONE;
				case RED:
					return config.highlightDrop() ? Category.DROP : Category.NONE;
				default:
					return Category.NONE;
			}
		}

		if (SalvageLootData.BLUE.contains(name))
		{
			return config.highlightGemsSeeds() ? Category.GEMS_SEEDS : Category.NONE;
		}

		if (SalvageLootData.GREEN.contains(name))
		{
			return config.highlightAlch() ? Category.ALCH : Category.NONE;
		}

		if (config.useAlchThreshold() && SalvageLootData.POOL.contains(name)
			&& !SalvageLootData.PROTECTED.contains(name)
			&& comp.getHaPrice() >= config.alchThreshold())
		{
			return config.highlightAlch() ? Category.ALCH : Category.NONE;
		}

		if (SalvageLootData.RED.contains(name))
		{
			return config.highlightDrop() ? Category.DROP : Category.NONE;
		}

		return Category.NONE;
	}
}
