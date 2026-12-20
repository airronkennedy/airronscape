package com.airronscape.realism;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;
import net.runelite.client.plugins.gpu.config.AntiAliasingMode;
import net.runelite.client.plugins.gpu.config.ColorBlindMode;
import net.runelite.client.plugins.gpu.config.UIScalingMode;

@ConfigGroup(AirronscapeRealismConfig.GROUP)
public interface AirronscapeRealismConfig extends Config
{
	String GROUP = "airronscapeRealism";

	@ConfigSection(
		name = "Realism & Atmosphere",
		description = "Ultra-realistic PBR materials, SSAO contact shadows, filmic bloom, atmospheric sky, and time-of-day presets. Automatically turns off RuneLite GPU, 117 HD, or Airronscape Toon when enabled.",
		position = 0
	)
	String realismSection = "realismSection";

	@ConfigSection(
		name = "UI & Menus",
		description = "Re-skins OSRS panels, inventory, chatbox, minimap frames, orbs, bank/GE/dialog windows, and right-click menus.",
		position = 1
	)
	String uiSection = "uiSection";

	@ConfigSection(
		name = "GPU & Performance",
		description = "Draw distance, anti-aliasing, fog, and frame rate settings.",
		position = 2,
		closedByDefault = true
	)
	String gpuSection = "gpuSection";

	@ConfigItem(
		keyName = "uiTheme",
		name = "UI Theme",
		description = "Choose the interface and menu visual theme: Cosmic Obsidian & Gold (default), Modern Dark Glass, or Classic OSRS.",
		section = uiSection,
		position = 0
	)
	default RealismUiTheme uiTheme()
	{
		return RealismUiTheme.COSMIC_OBSIDIAN;
	}

	@ConfigItem(
		keyName = "preset",
		name = "Atmosphere Preset",
		description = "Choose the time-of-day and lighting mood: Realistic Day, Golden Hour, Moody Skyrim, or Moonlit Night.",
		section = realismSection,
		position = 0
	)
	default RealismPreset preset()
	{
		return RealismPreset.REALISTIC_DAY;
	}

	@ConfigItem(
		keyName = "hdTexturePack",
		name = "HD Texture Pack",
		description = "Applies bundled seamless CC0 HD PBR albedo and normal maps to grass, stone, boat timber, earth, armor, and ocean water via triplanar mapping.",
		section = realismSection,
		position = 1
	)
	default boolean hdTexturePack()
	{
		return true;
	}

	@Range(min = 0, max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "hdTextureStrength",
		name = "HD Texture Strength",
		description = "Blend strength of the HD PBR surface albedo and normal maps on top of OSRS geometry.",
		section = realismSection,
		position = 2
	)
	default int hdTextureStrength()
	{
		return 80;
	}

	@ConfigItem(
		keyName = "pbrMaterials",
		name = "Procedural PBR Materials",
		description = "Applies world-space PBR lighting, animated ocean reflections, natural foliage shading, wet boat timber, metallic GGX speculars, and radiant magic glow.",
		section = realismSection,
		position = 3
	)
	default boolean pbrMaterials()
	{
		return true;
	}

	@Range(min = 0, max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "materialDetailStrength",
		name = "Material Detail Strength",
		description = "Intensity of PBR micro-bump normals, ocean wave ripples, and surface material response.",
		section = realismSection,
		position = 4
	)
	default int materialDetailStrength()
	{
		return 85;
	}

	@ConfigItem(
		keyName = "enableSsao",
		name = "Ambient Occlusion (SSAO)",
		description = "Adds depth-based contact shadows under characters, trees, furniture, doorways, and stone corners.",
		section = realismSection,
		position = 5
	)
	default boolean enableSsao()
	{
		return true;
	}

	@Range(min = 0, max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "ssaoStrength",
		name = "AO Strength",
		description = "Darkness and prominence of screen-space ambient occlusion contact shadows.",
		section = realismSection,
		position = 6
	)
	default int ssaoStrength()
	{
		return 75;
	}

	@ConfigItem(
		keyName = "enableBloom",
		name = "Filmic Bloom",
		description = "Adds soft realistic light bloom around magic spells, High Alch sparkles, fires, torches, sun glare, and water highlights.",
		section = realismSection,
		position = 7
	)
	default boolean enableBloom()
	{
		return true;
	}

	@Range(min = 0, max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "bloomStrength",
		name = "Bloom Strength",
		description = "Intensity of soft cinematic bloom on magic spells, High Alch, fires, and bright highlights.",
		section = realismSection,
		position = 8
	)
	default int bloomStrength()
	{
		return 50;
	}

	@ConfigItem(
		keyName = "atmosphericSky",
		name = "Space & Planets Sky",
		description = "Renders a 3D camera-anchored cosmic sky with stars, nebulae, a ringed gas giant, distant planets, and wisps of cloud at all times while keeping caves dark.",
		section = realismSection,
		position = 9
	)
	default boolean atmosphericSky()
	{
		return true;
	}

	@Range(min = 0, max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "atmosphericHaze",
		name = "Atmospheric Haze",
		description = "Strength of Rayleigh/Mie aerial perspective distance haze blending far terrain and ocean into the horizon.",
		section = realismSection,
		position = 10
	)
	default int atmosphericHaze()
	{
		return 55;
	}

	@ConfigItem(
		keyName = "keepUiCrisp",
		name = "Keep UI Crisp",
		description = "Keeps chatbox, inventory, minimap, and menus razor-sharp and unfiltered while enhancing only the 3D world.",
		section = realismSection,
		position = 11
	)
	default boolean keepUiCrisp()
	{
		return true;
	}

	// --- GPU & Performance Settings ---

	@Range(max = AirronscapeRealismPlugin.MAX_DISTANCE)
	@ConfigItem(
		keyName = "drawDistance",
		name = "Draw Distance",
		description = "Draw distance in tiles.",
		section = gpuSection,
		position = 10
	)
	default int drawDistance()
	{
		return 60;
	}

	@ConfigItem(
		keyName = "smoothBanding",
		name = "Remove Color Banding",
		description = "Smooths raw OSRS vertex color banding before PBR shading is applied.",
		section = gpuSection,
		position = 11
	)
	default boolean smoothBanding()
	{
		return true;
	}

	@ConfigItem(
		keyName = "antiAliasingMode",
		name = "Anti Aliasing",
		description = "Configures multisample anti-aliasing on the 3D scene.",
		section = gpuSection,
		position = 12
	)
	default AntiAliasingMode antiAliasingMode()
	{
		return AntiAliasingMode.MSAA_4;
	}

	@ConfigItem(
		keyName = "uiScalingMode",
		name = "UI Scaling",
		description = "Sampling function used when scaling the 2D UI.",
		section = gpuSection,
		position = 13
	)
	default UIScalingMode uiScalingMode()
	{
		return UIScalingMode.LINEAR;
	}

	@Range(max = AirronscapeRealismPlugin.MAX_FOG_DEPTH)
	@ConfigItem(
		keyName = "fogDepth",
		name = "Fog Depth",
		description = "Distance from the scene edge that atmospheric fog starts.",
		section = gpuSection,
		position = 14
	)
	default int fogDepth()
	{
		return 8;
	}

	@Range(min = 0, max = 16)
	@ConfigItem(
		keyName = "anisotropicFilteringLevel",
		name = "Anisotropic Filtering",
		description = "Configures anisotropic filtering level for textured surfaces.",
		section = gpuSection,
		position = 15
	)
	default int anisotropicFilteringLevel()
	{
		return 8;
	}

	@ConfigItem(
		keyName = "colorBlindMode",
		name = "Colorblindness Correction",
		description = "Adjusts colors to account for colorblindness.",
		section = gpuSection,
		position = 16
	)
	default ColorBlindMode colorBlindMode()
	{
		return ColorBlindMode.NONE;
	}

	@Range(min = 0, max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "colorBlindIntensity",
		name = "Colorblind Intensity",
		description = "Adjusts intensity of colorblindness correction.",
		section = gpuSection,
		position = 17
	)
	default int colorBlindIntensity()
	{
		return 100;
	}

	@ConfigItem(
		keyName = "unlockFps",
		name = "Unlock FPS",
		description = "Removes the 50 FPS cap for smoother camera movement.",
		section = gpuSection,
		position = 18
	)
	default boolean unlockFps()
	{
		return false;
	}

	enum SyncMode
	{
		OFF,
		ON,
		ADAPTIVE
	}

	@ConfigItem(
		keyName = "vsyncMode",
		name = "VSync Mode",
		description = "Method used to synchronize frame rate with refresh rate.",
		section = gpuSection,
		position = 19
	)
	default SyncMode syncMode()
	{
		return SyncMode.ADAPTIVE;
	}

	@ConfigItem(
		keyName = "fpsTarget",
		name = "FPS Target",
		description = "Target FPS when Unlock FPS is enabled and VSync is off.",
		section = gpuSection,
		position = 20
	)
	@Range(min = 1, max = 999)
	default int fpsTarget()
	{
		return 60;
	}

	@ConfigItem(
		keyName = "expandedMapLoadingChunks",
		name = "Extended Map Loading",
		description = "Extra map chunks to load beyond the standard scene.",
		section = gpuSection,
		position = 21
	)
	@Range(min = 0, max = 5)
	default int expandedMapLoadingZones()
	{
		return 3;
	}

	@ConfigItem(
		keyName = "brightTextures",
		name = "Bright Textures",
		description = "Uses brighter texture lighting.",
		section = gpuSection,
		position = 22
	)
	default boolean brightTextures()
	{
		return false;
	}

	@ConfigItem(
		keyName = "removeVertexSnapping",
		name = "Remove Vertex Snapping",
		description = "Smooths out vertex snapping on animations.",
		section = gpuSection,
		position = 23
	)
	default boolean removeVertexSnapping()
	{
		return true;
	}

	@ConfigItem(
		keyName = "numThreads",
		name = "Render Threads",
		description = "Number of render threads (0 = automatic).",
		section = gpuSection,
		position = 24,
		hidden = true
	)
	default int numThreads()
	{
		return 0;
	}

	@ConfigItem(
		keyName = "hideUnrelatedMaps",
		name = "Hide Unrelated Maps",
		description = "Hides unrelated underground or instance map areas.",
		section = gpuSection,
		position = 25
	)
	default boolean hideUnrelatedMaps()
	{
		return true;
	}
}
