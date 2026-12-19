# Airronscape Toon

A 100% visual, Jagex-safe OpenGL 3.3 GPU renderer plugin for RuneLite that transforms Old School RuneScape into a cartoon / cel-shaded visual style while keeping all 2D UI (chatbox, inventory, minimap, and menus) razor-sharp.

## Visual Presets

- **Comic / Borderlands (Default):** Bold black ink outlines on 3D geometry silhouettes and interior details, crisp stepped cel-shading, punchy graphic-novel contrast, and a vivid stylized sky.
- **Wind Waker:** Bright 3-band cel-shading, clean dark outlines, vibrant turquoise seas, bright emerald grass, and a sunlit cerulean sky.
- **Cozy Storybook:** Warm golden-hour pastel cel-shading, soft sepia hand-inked outlines, and gentle warm atmospheric haze.

## Settings

- **Visual Preset:** Switch live between Comic / Borderlands, Wind Waker, and Cozy Storybook.
- **Outline Strength & Thickness:** Tune ink opacity (0-100%) and line weight (1-6 px).
- **Cel-Shading Intensity & Bands:** Adjust stepped lighting strength and band count (2-6).
- **Color Saturation & Contrast:** Fine-tune vibrancy and contrast on top of any preset.
- **Stylized Cartoon Sky:** Replaces flat sky backgrounds with preset-matched cartoon skies while keeping underground caves dark.
- **Comic Shadow Crosshatch:** Crosshatch and halftone dots inside dark shadow bands for Comic / Borderlands (on by default), with a Crosshatch Strength slider.
- **Keep UI Crisp:** Keeps OSRS 2D UI completely sharp and unfiltered (enabled by default).

## GPU / 117 HD Compatibility

Airronscape Toon declares a plugin conflict with RuneLite's built-in **GPU** and **117 HD** plugins, so RuneLite automatically toggles them off when Airronscape Toon is enabled.

## Attribution

GPU scene uploading and OpenGL 3.3 rendering pipeline adapted from RuneLite's open-source `GpuPlugin` (BSD-2-Clause License, Copyright 2018 Adam).
