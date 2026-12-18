# Airronscape

Personal auto-updating RuneLite mod launcher and GitHub plugin hub for Airron.

Airronscape runs on top of the **official RuneLite client** and works with **Jagex Accounts via the official Jagex Launcher**. Download `Airronscape.exe` once — both the launcher itself and every custom mod update automatically from GitHub Releases with zero manual downloads.

## Download

Get the latest `Airronscape.exe` from [GitHub Releases](https://github.com/airronkennedy/airronscape/releases/latest).

## How to Use (with Jagex Account / Jagex Launcher)

1. Run `Airronscape.exe`. On startup it checks for launcher updates, syncs all Airronscape mods into `%USERPROFILE%\.runelite\sideloaded-plugins\`, and verifies SHA-256 checksums.
2. Click **Enable for Jagex Launcher** once. Airronscape backs up `%LOCALAPPDATA%\RuneLite\config.json` to `config.json.airronscape.bak`, installs `airronscape-loader.jar` next to `RuneLite.jar`, and wires `config.json` so official RuneLite loads your synced Airronscape mods when started from the Jagex Launcher.
3. Click **Play** on RuneLite inside the official **Jagex Launcher** as normal.
4. You can click **Disable Jagex Bridge** at any time to restore your original `config.json`, or click **Loader Log** to view `%USERPROFILE%\.runelite\logs\airronscape-loader.log`.

## Included Mods

- **Airronscape HUD (`airronscape-core`)**: Configurable RuneLite overlay displaying the Airronscape badge, session uptime timer, and an optional custom status line.
- **Airronscape Sailing Navigator (`airronscape-sailing`)**: Interactive World Map route drawing, camera-yaw-aware directional navigation arrow, level-based sea monster and environmental hazard warnings, and a complete searchable OSRS Sailing salvage & hook guide.
- **Airronscape Salvage Inventory Helper (`airronscape-salvage-helper`)**: Highlights salvage sorting items and drop/alch actions in your inventory for faster salvaging trips.

## Adding New Mods

1. Create a new folder under `plugins/<mod-id>/` containing `plugin-meta.json`, `build.gradle`, and Java source files.
2. Push to `main`.
3. The `Build Plugins` workflow compiles `airronscape-loader.jar` and every plugin, updates `manifest.json` with SHA-256 checksums, and publishes all JARs to the rolling `plugins-latest` release.
4. The next time `Airronscape.exe` opens (or when you click **Sync Mods**), new mods download automatically.
