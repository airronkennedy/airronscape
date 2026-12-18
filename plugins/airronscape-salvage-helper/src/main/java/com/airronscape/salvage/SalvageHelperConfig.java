package com.airronscape.salvage;

import java.awt.Color;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

@ConfigGroup(SalvageHelperConfig.GROUP)
public interface SalvageHelperConfig extends Config
{
	String GROUP = "airronscapeSalvageHelper";

	@ConfigSection(
		name = "Highlights",
		description = "Turn each colour on or off.",
		position = 0
	)
	String highlightsSection = "highlights";

	@ConfigSection(
		name = "Appearance",
		description = "Opacity, colours and overlay style.",
		position = 10
	)
	String appearanceSection = "appearance";

	@ConfigSection(
		name = "High Alchemy",
		description = "Dynamic High Alchemy value threshold.",
		position = 20
	)
	String alchSection = "alch";

	@ConfigSection(
		name = "Custom Lists",
		description = "Comma-separated item names that override the built-in lists.",
		position = 30,
		closedByDefault = true
	)
	String customSection = "custom";

	@ConfigSection(
		name = "Behaviour",
		description = "Noted items and when the overlay is active.",
		position = 40
	)
	String behaviourSection = "behaviour";

	@ConfigItem(
		keyName = "highlightDrop",
		name = "Highlight Drop items (Red)",
		description = "Marks low-value junk from sorting Large salvage and above in red.",
		section = highlightsSection,
		position = 1
	)
	default boolean highlightDrop()
	{
		return true;
	}

	@ConfigItem(
		keyName = "highlightAlch",
		name = "Highlight High Alch items (Green)",
		description = "Marks profitable High Alchemy items from sorting Large salvage and above in green.",
		section = highlightsSection,
		position = 2
	)
	default boolean highlightAlch()
	{
		return true;
	}

	@ConfigItem(
		keyName = "highlightGemsSeeds",
		name = "Highlight Gems, Seeds and Herbs (Blue)",
		description = "Marks gems, seeds, frags and herbs for the gem bag, seed box and herb sack in blue.",
		section = highlightsSection,
		position = 3
	)
	default boolean highlightGemsSeeds()
	{
		return true;
	}

	@Range(min = 10, max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "ringHighlight",
		name = "Rings and Bracelets",
		description = "Colour for rings and bracelets from salvage: Gold, Sapphire, Emerald, Ruby, Diamond and Dragonstone rings, and Emerald, Ruby and Diamond bracelets. The wiki money making guides alch all of these, so the default is green.",
		section = highlightsSection,
		position = 4
	)
	default SalvageRingHighlight ringHighlight()
	{
		return SalvageRingHighlight.GREEN;
	}

	@ConfigItem(
		keyName = "opacity",
		name = "Overlay Opacity",
		description = "Opacity of the inventory overlay, from 10 to 100 percent.",
		section = appearanceSection,
		position = 11
	)
	default int opacity()
	{
		return 50;
	}

	@ConfigItem(
		keyName = "dropColor",
		name = "Drop Colour (Red)",
		description = "Colour used for items to drop.",
		section = appearanceSection,
		position = 12
	)
	default Color dropColor()
	{
		return new Color(230, 45, 45);
	}

	@ConfigItem(
		keyName = "alchColor",
		name = "High Alch Colour (Green)",
		description = "Colour used for High Alchemy items.",
		section = appearanceSection,
		position = 13
	)
	default Color alchColor()
	{
		return new Color(35, 200, 75);
	}

	@ConfigItem(
		keyName = "gemsSeedsColor",
		name = "Gems and Seeds Colour (Blue)",
		description = "Colour used for gems and seeds.",
		section = appearanceSection,
		position = 14
	)
	default Color gemsSeedsColor()
	{
		return new Color(45, 130, 245);
	}

	@ConfigItem(
		keyName = "overlayStyle",
		name = "Overlay Style",
		description = "Filled Box draws a translucent box. Filled + Border adds a solid outline in the same colour.",
		section = appearanceSection,
		position = 15
	)
	default SalvageOverlayStyle overlayStyle()
	{
		return SalvageOverlayStyle.FILLED_BOX;
	}

	@ConfigItem(
		keyName = "useAlchThreshold",
		name = "Use High Alch Threshold",
		description = "Also marks salvage loot green when its High Alchemy value meets the threshold below.",
		section = alchSection,
		position = 21
	)
	default boolean useAlchThreshold()
	{
		return true;
	}

	@ConfigItem(
		keyName = "alchThreshold",
		name = "Minimum High Alch Value",
		description = "Salvage loot with a High Alchemy value at or above this amount is marked green.",
		section = alchSection,
		position = 22
	)
	default int alchThreshold()
	{
		return 1000;
	}

	@ConfigItem(
		keyName = "customDrop",
		name = "Custom Drop Items",
		description = "Comma-separated item names to always mark red.",
		section = customSection,
		position = 31
	)
	default String customDrop()
	{
		return "";
	}

	@ConfigItem(
		keyName = "customAlch",
		name = "Custom High Alch Items",
		description = "Comma-separated item names to always mark green.",
		section = customSection,
		position = 32
	)
	default String customAlch()
	{
		return "";
	}

	@ConfigItem(
		keyName = "customGemsSeeds",
		name = "Custom Blue / Bag Items",
		description = "Comma-separated item names to always mark blue.",
		section = customSection,
		position = 33
	)
	default String customGemsSeeds()
	{
		return "";
	}

	@ConfigItem(
		keyName = "ignoreItems",
		name = "Ignore / Never Highlight",
		description = "Comma-separated item names to never highlight, even if they are on another list.",
		section = customSection,
		position = 34
	)
	default String ignoreItems()
	{
		return "";
	}

	@ConfigItem(
		keyName = "highlightNoted",
		name = "Highlight Noted Items",
		description = "Also highlights noted versions of matching items.",
		section = behaviourSection,
		position = 41
	)
	default boolean highlightNoted()
	{
		return true;
	}

	@ConfigItem(
		keyName = "onlyWhileSalvaging",
		name = "Only While Holding Salvage",
		description = "Only shows highlights while your inventory holds Large salvage or higher, or a salvaging hook.",
		section = behaviourSection,
		position = 42
	)
	default boolean onlyWhileSalvaging()
	{
		return false;
	}
}
