# Airronscape Toon (v2.0.0)

A 100% visual, Jagex-safe OpenGL 3.3 GPU renderer plugin for RuneLite that transforms Old School RuneScape into a dramatic, clean, hand-stylized cartoon world while keeping all 2D UI (chatbox, inventory, minimap, and menus) razor-sharp.

## What Is New in v2.0.0

- **True 3D Geometric Cel-Shading:** Computes flat-shaded world-space face normals in the 3D shader pass for crisp directional sun lighting and stepped shadow bands.
- **Cartoon Rim Lighting:** Adds clean Fresnel silhouette highlights on characters, NPCs, armor, boats, trees, and buildings.
- **Procedural Stylized Materials:** Theme-aware surface styling for animated cartoon ocean water with stepped foam crests, vibrant painterly foliage and grass, stylized wood planks and masonry, and metallic specular shine on armor and weapons.
- **Distance-Tapered Ink Outlines:** Bold, clean ink lines on nearby characters and geometry that taper smoothly with distance so the horizon stays crisp and readable.
- **Stylized Sky, Cartoon Clouds & Sun:** Camera-anchored drifting flat-shaded cartoon clouds and a stylized sun disc on overworld skies while keeping underground caves dark.

## Visual Presets

- **Comic / Borderlands (Default):** Bold black ink outlines, stark 3-tone cel shading, comic shadow crosshatching and halftone dots, crisp rim highlights, and punchy graphic-novel colors.
- **Wind Waker:** Vibrant turquoise stylized ocean with white foam, lush emerald grass, bright 3-band sunlit cel shading, and clean deep-navy outlines.
- **Cozy Storybook:** Warm golden-hour illustrated palette, soft plum shadows, warm sepia hand-inked outlines, and golden sunset sky.

## GPU / 117 HD Compatibility

Airronscape Toon declares a plugin conflict with RuneLite's built-in **GPU** and **117 HD** plugins, so RuneLite automatically toggles them off when Airronscape Toon is enabled.

## Attribution

GPU scene uploading and OpenGL 3.3 rendering pipeline adapted from RuneLite's open-source `GpuPlugin` (BSD-2-Clause License, Copyright 2018 Adam).
