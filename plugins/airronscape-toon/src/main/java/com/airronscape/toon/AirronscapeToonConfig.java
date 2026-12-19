package com.airronscape.toon;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;
import net.runelite.client.plugins.gpu.config.AntiAliasingMode;
import net.runelite.client.plugins.gpu.config.ColorBlindMode;
import net.runelite.client.plugins.gpu.config.UIScalingMode;

@ConfigGroup(AirronscapeToonConfig.GROUP)
public interface AirronscapeToonConfig extends Config
{
	String GROUP = "airronscapeToon";

	@ConfigSection(
		name = "Toon Style",
		description = "Cartoon cel-shading, ink outline, and stylized sky controls. Turn off RuneLite GPU or 117 HD when using Airronscape Toon (handled automatically).",
		position = 0
	)
	String toonSection = "toonSection";

	@ConfigSection(
		name = "GPU & Performance",
		description = "Draw distance, anti-aliasing, fog, and frame rate settings.",
		position = 1,
		closedByDefault = true
	)
	String gpuSection = "gpuSection";

	@ConfigItem(
		keyName = "preset",
		name = "Visual Preset",
		description = "Choose the cartoon visual style: Comic / Borderlands (default), Wind Waker, or Cozy Storybook.",
		section = toonSection,
		position = 0
	)
	default ToonPreset preset()
	{
		return ToonPreset.COMIC_BORDERLANDS;
	}

	@Range(min = 0, max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "outlineStrength",
		name = "Outline Strength",
		description = "Opacity and boldness of ink outlines on 3D geometry edges (0 disables outlines).",
		section = toonSection,
		position = 1
	)
	default int outlineStrength()
	{
		return 100;
	}

	@Range(min = 1, max = 6)
	@Units(Units.PIXELS)
	@ConfigItem(
		keyName = "outlineThickness",
		name = "Outline Thickness",
		description = "Pixel thickness of ink outlines (1 = crisp fine lines, 3 = bold comic ink, 4-6 = heavy graphic novel ink).",
		section = toonSection,
		position = 2
	)
	default int outlineThickness()
	{
		return 3;
	}

	@Range(min = 0, max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "celIntensity",
		name = "Cel-Shading Intensity",
		description = "Strength of stepped cartoon cel-shading on 3D lighting (0 = smooth, 100 = hard flat bands).",
		section = toonSection,
		position = 3
	)
	default int celIntensity()
	{
		return 100;
	}

	@Range(min = 2, max = 6)
	@ConfigItem(
		keyName = "celBands",
		name = "Cel-Shading Bands",
		description = "Number of stepped lighting bands (2-3 for bold comic and Wind Waker look, 4-5 for softer storybook).",
		section = toonSection,
		position = 4
	)
	default int celBands()
	{
		return 3;
	}

	@Range(min = 50, max = 220)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "saturation",
		name = "Color Saturation",
		description = "Color vibrancy multiplier applied on top of the active preset.",
		section = toonSection,
		position = 5
	)
	default int saturation()
	{
		return 140;
	}

	@Range(min = 60, max = 200)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "contrast",
		name = "Contrast",
		description = "Tonal contrast multiplier applied on top of the active preset.",
		section = toonSection,
		position = 6
	)
	default int contrast()
	{
		return 130;
	}

	@ConfigItem(
		keyName = "comicHalftone",
		name = "Comic Shadow Crosshatch",
		description = "Adds comic-book crosshatch and halftone dots inside dark shadow bands for the Comic / Borderlands preset.",
		section = toonSection,
		position = 7
	)
	default boolean comicHalftone()
	{
		return true;
	}

	@Range(min = 0, max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "halftoneStrength",
		name = "Crosshatch Strength",
		description = "How dark the comic shadow crosshatch and halftone dots appear.",
		section = toonSection,
		position = 8
	)
	default int halftoneStrength()
	{
		return 80;
	}

	@ConfigItem(
		keyName = "stylizedMaterials",
		name = "Stylized Materials",
		description = "Applies cartoon material shaders to water, foliage, wood, stone, and metallic armor or weapons to match the active theme.",
		section = toonSection,
		position = 9
	)
	default boolean stylizedMaterials()
	{
		return true;
	}

	@Range(min = 0, max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "materialIntensity",
		name = "Material Intensity",
		description = "Strength of procedural cartoon water, foliage, wood, stone, and metallic surface stylization.",
		section = toonSection,
		position = 10
	)
	default int materialIntensity()
	{
		return 85;
	}

	@ConfigItem(
		keyName = "directionalLighting",
		name = "Directional Toon Lighting",
		description = "Computes 3D face normals for crisp directional sun cel-shading across characters, buildings, terrain, and boats.",
		section = toonSection,
		position = 11
	)
	default boolean directionalLighting()
	{
		return true;
	}

	@ConfigItem(
		keyName = "cartoonRimLight",
		name = "Cartoon Rim Light",
		description = "Adds a crisp comic/anime rim highlight along character, armor, boat, and building silhouettes.",
		section = toonSection,
		position = 12
	)
	default boolean cartoonRimLight()
	{
		return true;
	}

	@ConfigItem(
		keyName = "taperedOutlines",
		name = "Distance-Tapered Outlines",
		description = "Keeps ink outlines bold on nearby characters and objects while tapering them cleanly into the distance.",
		section = toonSection,
		position = 13
	)
	default boolean taperedOutlines()
	{
		return true;
	}

	@ConfigItem(
		keyName = "stylizedSky",
		name = "Stylized Cartoon Sky",
		description = "Replaces flat sky color with a preset-matched cartoon sky gradient while keeping underground caves dark.",
		section = toonSection,
		position = 14
	)
	default boolean stylizedSky()
	{
		return true;
	}

	@ConfigItem(
		keyName = "cartoonClouds",
		name = "Cartoon Clouds & Sun",
		description = "Adds flat-shaded drifting cartoon clouds and a stylized sun disc to the sky.",
		section = toonSection,
		position = 15
	)
	default boolean cartoonClouds()
	{
		return true;
	}

	@ConfigItem(
		keyName = "keepUiCrisp",
		name = "Keep UI Crisp",
		description = "Keeps chatbox, inventory, minimap, and menus razor-sharp and unfiltered while stylizing only the 3D world.",
		section = toonSection,
		position = 16
	)
	default boolean keepUiCrisp()
	{
		return true;
	}

	// --- GPU & Performance Settings ---

	@Range(max = AirronscapeToonPlugin.MAX_DISTANCE)
	@ConfigItem(
		keyName = "drawDistance",
		name = "Draw Distance",
		description = "Draw distance in tiles.",
		section = gpuSection,
		position = 10
	)
	default int drawDistance()
	{
		return 50;
	}

	@ConfigItem(
		keyName = "smoothBanding",
		name = "Remove Color Banding",
		description = "Smooths raw OSRS vertex color banding before cel-shading is applied.",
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

	@Range(max = AirronscapeToonPlugin.MAX_FOG_DEPTH)
	@ConfigItem(
		keyName = "fogDepth",
		name = "Fog Depth",
		description = "Distance from the scene edge that stylized fog starts.",
		section = gpuSection,
		position = 14
	)
	default int fogDepth()
	{
		return 5;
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
		return 4;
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
		position = 22
	)
	default boolean hideUnrelatedMaps()
	{
		return true;
	}
}
