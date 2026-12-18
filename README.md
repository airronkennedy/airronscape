# Airronscape

Personal auto-updating RuneLite mod launcher and GitHub plugin hub for Airron.

Airronscape runs on top of the **official, unmodified RuneLite binary**. You download `Airronscape.exe` once, and every time a new mod is added or updated in this repository, GitHub Actions builds it automatically and `Airronscape.exe` syncs it on launch with no extra downloads.

## Download

Get the latest `Airronscape.exe` from [GitHub Releases](https://github.com/airronkennedy/airronscape/releases/latest).

## How to Use

1. Make sure official [RuneLite](https://runelite.net/) is installed on Windows.
2. Run `Airronscape.exe`. On startup it automatically checks the `plugins-latest` release, verifies SHA-256 checksums, and syncs all Airronscape mods into `%USERPROFILE%\.runelite\sideloaded-plugins\`.
3. Use the checkboxes in the launcher to enable or disable individual mods at any time.
4. Click **Launch RuneLite** to start official RuneLite with your synced mods loaded.

### Using with a Jagex Account (Jagex Launcher)

If you sign in through the official Jagex Launcher:

1. In `Airronscape.exe`, click **Enable for Jagex Launcher** once. Airronscape backs up RuneLite's `settings.json` and adds `--developer-mode` to `clientArguments` so RuneLite loads your sideloaded mods when launched by Jagex Launcher.
2. Run `Airronscape.exe` whenever you want to sync new mods or toggle them on/off.
3. Launch RuneLite from the official Jagex Launcher as normal.
4. You can click **Disable for Jagex Launcher** at any time to revert `settings.json`.

## Included Mods

- **Airronscape HUD (`airronscape-core`)**: Configurable RuneLite overlay displaying the Airronscape badge, session uptime timer, and an optional custom status line. Configurable in RuneLite's Plugin Sidebar under **Airronscape HUD**.
- **Airronscape Sailing Navigator (`airronscape-sailing`)**: Interactive World Map route drawing, camera-yaw-aware directional navigation arrow, level-based sea monster and environmental hazard warnings, and a complete searchable OSRS Sailing salvage & hook guide.

## Adding New Mods

1. Create a new folder under `plugins/<mod-id>/` containing:
   - `plugin-meta.json` (`id`, `name`, `description`, `version`)
   - `build.gradle`
   - `src/main/java/...`
2. Push to `main`.
3. The `Build Plugins` workflow compiles every plugin, updates `manifest.json` with SHA-256 checksums, and publishes all JARs to the rolling `plugins-latest` release.
4. The next time `Airronscape.exe` opens (or when you click **Sync Mods**), the new mod downloads automatically.
