using System.Diagnostics;
using System.Text;
using System.Text.Json;
using System.Text.Json.Nodes;

namespace Airronscape;

public sealed class RuneLiteService
{
    public const string LoaderJarName = "airronscape-loader.jar";
    public const string LoaderMainClass = "com.airronscape.loader.AirronscapeLauncher";
    public const string DefaultRuneLiteMainClass = "net.runelite.launcher.Launcher";

    private readonly string _settingsDir;
    private readonly string _settingsPath;

    public RuneLiteService()
    {
        var appData = Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData);
        _settingsDir = Path.Combine(appData, "Airronscape");
        _settingsPath = Path.Combine(_settingsDir, "settings.json");
    }

    public AppSettings LoadAppSettings()
    {
        try
        {
            if (File.Exists(_settingsPath))
            {
                var json = File.ReadAllText(_settingsPath);
                var settings = JsonSerializer.Deserialize(json, AirronscapeJsonContext.Default.AppSettings);
                if (settings != null)
                {
                    return settings;
                }
            }
        }
        catch
        {
            // Return defaults if unreadable.
        }

        return new AppSettings();
    }

    public void SaveCustomRuneLitePath(string? path)
    {
        Directory.CreateDirectory(_settingsDir);
        var settings = LoadAppSettings();
        settings.CustomRuneLitePath = string.IsNullOrWhiteSpace(path) ? null : path;
        File.WriteAllText(_settingsPath, JsonSerializer.Serialize(settings, AirronscapeJsonContext.Default.AppSettings));
    }

    public string? DetectRuneLitePath()
    {
        var settings = LoadAppSettings();
        if (!string.IsNullOrWhiteSpace(settings.CustomRuneLitePath) && File.Exists(settings.CustomRuneLitePath))
        {
            return settings.CustomRuneLitePath;
        }

        var localAppData = Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData);
        var candidates = new[]
        {
            Path.Combine(localAppData, "RuneLite", "RuneLite.exe"),
            @"C:Program FilesRuneLiteRuneLite.exe",
            @"C:Program Files (x86)RuneLiteRuneLite.exe"
        };

        return candidates.FirstOrDefault(File.Exists);
    }

    public void LaunchRuneLite(string runeLiteExePath)
    {
        if (!File.Exists(runeLiteExePath))
        {
            throw new FileNotFoundException("Official RuneLite executable not found.", runeLiteExePath);
        }

        var workingDir = Path.GetDirectoryName(runeLiteExePath) ?? string.Empty;
        var psi = new ProcessStartInfo
        {
            FileName = runeLiteExePath,
            WorkingDirectory = workingDir,
            UseShellExecute = false
        };

        Process.Start(psi);
    }

    public string GetRuneLiteDir(string runeLiteExePath)
    {
        return Path.GetDirectoryName(runeLiteExePath)
            ?? throw new InvalidOperationException("Could not determine RuneLite installation folder.");
    }

    public string GetRuneLiteConfigJsonPath(string runeLiteExePath)
    {
        return Path.Combine(GetRuneLiteDir(runeLiteExePath), "config.json");
    }

    public string GetRuneLiteSettingsJsonPath(string runeLiteExePath)
    {
        return Path.Combine(GetRuneLiteDir(runeLiteExePath), "settings.json");
    }

    public bool IsJagexBridgeInstalled(string? runeLiteExePath)
    {
        if (string.IsNullOrWhiteSpace(runeLiteExePath) || !File.Exists(runeLiteExePath))
        {
            return false;
        }

        try
        {
            var dir = GetRuneLiteDir(runeLiteExePath);
            var configPath = Path.Combine(dir, "config.json");
            var loaderPath = Path.Combine(dir, LoaderJarName);
            if (!File.Exists(configPath) || !File.Exists(loaderPath))
            {
                return false;
            }

            var root = JsonNode.Parse(File.ReadAllText(configPath)) as JsonObject;
            var mainClass = root?["mainClass"]?.GetValue<string>();
            if (!string.Equals(mainClass, LoaderMainClass, StringComparison.Ordinal))
            {
                return false;
            }

            if (root?["classPath"] is JsonArray cp)
            {
                return cp.Any(n => string.Equals(n?.GetValue<string>(), LoaderJarName, StringComparison.OrdinalIgnoreCase));
            }
        }
        catch
        {
            return false;
        }

        return false;
    }

    public void InstallJagexBridge(string runeLiteExePath, string cachedLoaderJarPath)
    {
        if (!File.Exists(cachedLoaderJarPath))
        {
            throw new FileNotFoundException("airronscape-loader.jar has not been synced yet. Click Sync Mods first.", cachedLoaderJarPath);
        }

        var dir = GetRuneLiteDir(runeLiteExePath);
        var configPath = Path.Combine(dir, "config.json");
        var backupPath = configPath + ".airronscape.bak";
        var destLoaderPath = Path.Combine(dir, LoaderJarName);

        if (!File.Exists(configPath))
        {
            throw new FileNotFoundException("RuneLite config.json was not found next to RuneLite.exe.", configPath);
        }

        if (!File.Exists(backupPath))
        {
            File.Copy(configPath, backupPath, overwrite: false);
        }

        File.Copy(cachedLoaderJarPath, destLoaderPath, overwrite: true);

        var root = JsonNode.Parse(File.ReadAllText(configPath)) as JsonObject
            ?? throw new InvalidOperationException("RuneLite config.json could not be parsed as a JSON object.");

        var cp = root["classPath"] as JsonArray ?? new JsonArray();
        var nextCp = new JsonArray();
        var hasLoader = false;
        foreach (var item in cp)
        {
            var val = item?.GetValue<string>();
            if (string.IsNullOrWhiteSpace(val))
            {
                continue;
            }
            if (string.Equals(val, LoaderJarName, StringComparison.OrdinalIgnoreCase))
            {
                hasLoader = true;
            }
            nextCp.Add(val);
        }

        if (!hasLoader)
        {
            nextCp.Add(LoaderJarName);
        }

        root["classPath"] = nextCp;
        root["mainClass"] = LoaderMainClass;

        WriteJsonNodeIndented(configPath, root);
        CleanupLegacyDeveloperModeArg(runeLiteExePath);
    }

    public void RefreshInstalledLoaderJarIfPresent(string? runeLiteExePath, string cachedLoaderJarPath)
    {
        if (string.IsNullOrWhiteSpace(runeLiteExePath) || !File.Exists(cachedLoaderJarPath))
        {
            return;
        }

        if (!IsJagexBridgeInstalled(runeLiteExePath))
        {
            return;
        }

        try
        {
            var destLoaderPath = Path.Combine(GetRuneLiteDir(runeLiteExePath), LoaderJarName);
            File.Copy(cachedLoaderJarPath, destLoaderPath, overwrite: true);
        }
        catch
        {
            // Ignore if RuneLite currently holds a lock on the JAR; next launch will pick it up after restart.
        }
    }

    public void UninstallJagexBridge(string runeLiteExePath)
    {
        var dir = GetRuneLiteDir(runeLiteExePath);
        var configPath = Path.Combine(dir, "config.json");
        var backupPath = configPath + ".airronscape.bak";
        var destLoaderPath = Path.Combine(dir, LoaderJarName);

        if (File.Exists(backupPath))
        {
            File.Copy(backupPath, configPath, overwrite: true);
        }
        else if (File.Exists(configPath))
        {
            var root = JsonNode.Parse(File.ReadAllText(configPath)) as JsonObject;
            if (root != null)
            {
                if (root["classPath"] is JsonArray cp)
                {
                    var cleaned = new JsonArray();
                    foreach (var item in cp)
                    {
                        var val = item?.GetValue<string>();
                        if (!string.IsNullOrWhiteSpace(val) && !string.Equals(val, LoaderJarName, StringComparison.OrdinalIgnoreCase))
                        {
                            cleaned.Add(val);
                        }
                    }
                    root["classPath"] = cleaned;
                }

                root["mainClass"] = DefaultRuneLiteMainClass;
                WriteJsonNodeIndented(configPath, root);
            }
        }

        if (File.Exists(destLoaderPath))
        {
            try
            {
                File.Delete(destLoaderPath);
            }
            catch
            {
                // Ignore if currently locked by a running RuneLite process.
            }
        }

        CleanupLegacyDeveloperModeArg(runeLiteExePath);
    }

    public void CleanupLegacyDeveloperModeArg(string runeLiteExePath)
    {
        try
        {
            var settingsJsonPath = GetRuneLiteSettingsJsonPath(runeLiteExePath);
            if (!File.Exists(settingsJsonPath))
            {
                return;
            }

            var root = JsonNode.Parse(File.ReadAllText(settingsJsonPath)) as JsonObject;
            if (root?["clientArguments"] is not JsonArray args)
            {
                return;
            }

            var filtered = new JsonArray();
            var removed = false;
            foreach (var item in args)
            {
                var val = item?.GetValue<string>();
                if (string.Equals(val, "--developer-mode", StringComparison.OrdinalIgnoreCase))
                {
                    removed = true;
                    continue;
                }
                if (!string.IsNullOrWhiteSpace(val))
                {
                    filtered.Add(val);
                }
            }

            if (removed)
            {
                root["clientArguments"] = filtered;
                WriteJsonNodeIndented(settingsJsonPath, root);
            }
        }
        catch
        {
            // Best-effort cleanup of v1.0.0 settings.json flag.
        }
    }

    private static void WriteJsonNodeIndented(string path, JsonNode node)
    {
        using var ms = new MemoryStream();
        using (var writer = new Utf8JsonWriter(ms, new JsonWriterOptions { Indented = true }))
        {
            node.WriteTo(writer);
        }
        File.WriteAllText(path, Encoding.UTF8.GetString(ms.ToArray()) + Environment.NewLine, new UTF8Encoding(false));
    }
}
