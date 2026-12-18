using System.Diagnostics;
using System.Text.Json;
using System.Text.Json.Nodes;

namespace Airronscape;

public sealed class RuneLiteService
{
    private static readonly JsonSerializerOptions JsonOptions = new()
    {
        WriteIndented = true,
        PropertyNameCaseInsensitive = true
    };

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
                var settings = JsonSerializer.Deserialize<AppSettings>(json, JsonOptions);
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
        File.WriteAllText(_settingsPath, JsonSerializer.Serialize(settings, JsonOptions));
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
            Arguments = "-- --developer-mode",
            WorkingDirectory = workingDir,
            UseShellExecute = false
        };

        Process.Start(psi);
    }

    public string GetRuneLiteSettingsJsonPath(string runeLiteExePath)
    {
        var dir = Path.GetDirectoryName(runeLiteExePath)
            ?? throw new InvalidOperationException("Could not determine RuneLite installation folder.");
        return Path.Combine(dir, "settings.json");
    }

    public bool IsJagexLauncherDevModeEnabled(string? runeLiteExePath)
    {
        if (string.IsNullOrWhiteSpace(runeLiteExePath) || !File.Exists(runeLiteExePath))
        {
            return false;
        }

        try
        {
            var settingsJsonPath = GetRuneLiteSettingsJsonPath(runeLiteExePath);
            if (!File.Exists(settingsJsonPath))
            {
                return false;
            }

            var root = JsonNode.Parse(File.ReadAllText(settingsJsonPath)) as JsonObject;
            if (root?["clientArguments"] is JsonArray args)
            {
                return args.Any(node => string.Equals(node?.GetValue<string>(), "--developer-mode", StringComparison.OrdinalIgnoreCase));
            }
        }
        catch
        {
            // Treat unreadable settings.json as disabled.
        }

        return false;
    }

    public void SetJagexLauncherDevMode(string runeLiteExePath, bool enable)
    {
        var settingsJsonPath = GetRuneLiteSettingsJsonPath(runeLiteExePath);
        var backupPath = settingsJsonPath + ".airronscape.bak";

        if (File.Exists(settingsJsonPath) && !File.Exists(backupPath))
        {
            File.Copy(settingsJsonPath, backupPath, overwrite: false);
        }

        JsonObject root;
        if (File.Exists(settingsJsonPath))
        {
            var parsed = JsonNode.Parse(File.ReadAllText(settingsJsonPath)) as JsonObject;
            root = parsed ?? new JsonObject();
        }
        else
        {
            root = new JsonObject();
        }

        var argsArray = root["clientArguments"] as JsonArray ?? new JsonArray();
        var filtered = new JsonArray();
        foreach (var item in argsArray)
        {
            var val = item?.GetValue<string>();
            if (!string.IsNullOrWhiteSpace(val) && !string.Equals(val, "--developer-mode", StringComparison.OrdinalIgnoreCase))
            {
                filtered.Add(val);
            }
        }

        if (enable)
        {
            filtered.Add("--developer-mode");
        }

        root["clientArguments"] = filtered;
        File.WriteAllText(settingsJsonPath, root.ToJsonString(JsonOptions));
    }
}
