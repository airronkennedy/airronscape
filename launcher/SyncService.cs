using System.Security.Cryptography;
using System.Text.Json;

namespace Airronscape;

public sealed class SyncService
{
    public const string CurrentVersion = "1.0.0";
    public const string RepoOwner = "airronkennedy";
    public const string RepoName = "airronscape";
    public const string ManifestUrl = $"https://github.com/{RepoOwner}/{RepoName}/releases/download/plugins-latest/manifest.json";
    public const string ReleasesApiUrl = $"https://api.github.com/repos/{RepoOwner}/{RepoName}/releases";

    private static readonly HttpClient Http = CreateHttpClient();
    private static readonly JsonSerializerOptions JsonOptions = new()
    {
        PropertyNameCaseInsensitive = true,
        WriteIndented = true
    };

    public string RuneLiteDir { get; }
    public string SideloadedDir { get; }
    public string DisabledDir { get; }
    public string ManagedStatePath { get; }

    public SyncService()
    {
        var userProfile = Environment.GetFolderPath(Environment.SpecialFolder.UserProfile);
        RuneLiteDir = Path.Combine(userProfile, ".runelite");
        SideloadedDir = Path.Combine(RuneLiteDir, "sideloaded-plugins");
        DisabledDir = Path.Combine(RuneLiteDir, "airronscape-disabled");
        ManagedStatePath = Path.Combine(RuneLiteDir, "airronscape-managed.json");
    }

    private static HttpClient CreateHttpClient()
    {
        var client = new HttpClient
        {
            Timeout = TimeSpan.FromSeconds(30)
        };
        client.DefaultRequestHeaders.UserAgent.ParseAdd($"Airronscape-Launcher/{CurrentVersion}");
        return client;
    }

    public ManagedState LoadManagedState()
    {
        try
        {
            if (File.Exists(ManagedStatePath))
            {
                var json = File.ReadAllText(ManagedStatePath);
                var state = JsonSerializer.Deserialize<ManagedState>(json, JsonOptions);
                if (state != null)
                {
                    return state;
                }
            }
        }
        catch
        {
            // Fall back to empty state if file is unreadable.
        }

        return new ManagedState();
    }

    public void SaveManagedState(ManagedState state)
    {
        Directory.CreateDirectory(RuneLiteDir);
        var json = JsonSerializer.Serialize(state, JsonOptions);
        File.WriteAllText(ManagedStatePath, json);
    }

    public async Task<SyncResult> SyncAsync(IProgress<string>? progress = null, CancellationToken cancellationToken = default)
    {
        Directory.CreateDirectory(SideloadedDir);
        Directory.CreateDirectory(DisabledDir);

        var previousState = LoadManagedState();
        var enabledById = previousState.Plugins.ToDictionary(p => p.Id, p => p.Enabled, StringComparer.OrdinalIgnoreCase);
        var previousJars = previousState.Plugins
            .Select(p => p.JarName)
            .Where(n => !string.IsNullOrWhiteSpace(n))
            .ToHashSet(StringComparer.OrdinalIgnoreCase);

        progress?.Report("Checking Airronscape plugin hub...");
        var manifestJson = await Http.GetStringAsync(ManifestUrl, cancellationToken);
        var manifest = JsonSerializer.Deserialize<PluginManifest>(manifestJson, JsonOptions)
            ?? throw new InvalidOperationException("Plugin manifest was empty or invalid.");

        var result = new SyncResult
        {
            UpdatedAt = manifest.UpdatedAt
        };

        var activeJarNames = new HashSet<string>(StringComparer.OrdinalIgnoreCase);
        var nextRecords = new List<ManagedPluginRecord>();

        foreach (var plugin in manifest.Plugins)
        {
            if (string.IsNullOrWhiteSpace(plugin.Id) || string.IsNullOrWhiteSpace(plugin.JarName))
            {
                continue;
            }

            activeJarNames.Add(plugin.JarName);
            var isEnabled = enabledById.TryGetValue(plugin.Id, out var prevEnabled) ? prevEnabled : true;

            var targetDir = isEnabled ? SideloadedDir : DisabledDir;
            var otherDir = isEnabled ? DisabledDir : SideloadedDir;

            var targetPath = Path.Combine(targetDir, plugin.JarName);
            var otherPath = Path.Combine(otherDir, plugin.JarName);

            if (File.Exists(otherPath))
            {
                File.Delete(otherPath);
            }

            var needsDownload = true;
            if (File.Exists(targetPath) && !string.IsNullOrWhiteSpace(plugin.Sha256))
            {
                var existingHash = await ComputeSha256Async(targetPath, cancellationToken);
                if (string.Equals(existingHash, plugin.Sha256, StringComparison.OrdinalIgnoreCase))
                {
                    needsDownload = false;
                    result.UpToDate++;
                }
            }

            if (needsDownload)
            {
                progress?.Report($"Downloading {plugin.Name} v{plugin.Version}...");
                var tmpPath = targetPath + ".tmp";
                try
                {
                    using var response = await Http.GetAsync(plugin.DownloadUrl, HttpCompletionOption.ResponseHeadersRead, cancellationToken);
                    response.EnsureSuccessStatusCode();
                    await using (var remoteStream = await response.Content.ReadAsStreamAsync(cancellationToken))
                    await using (var fileStream = File.Create(tmpPath))
                    {
                        await remoteStream.CopyToAsync(fileStream, cancellationToken);
                    }

                    if (!string.IsNullOrWhiteSpace(plugin.Sha256))
                    {
                        var downloadedHash = await ComputeSha256Async(tmpPath, cancellationToken);
                        if (!string.Equals(downloadedHash, plugin.Sha256, StringComparison.OrdinalIgnoreCase))
                        {
                            throw new InvalidOperationException($"Checksum mismatch for {plugin.JarName}.");
                        }
                    }

                    File.Move(tmpPath, targetPath, overwrite: true);
                    result.Downloaded++;
                }
                catch
                {
                    if (File.Exists(tmpPath))
                    {
                        File.Delete(tmpPath);
                    }
                    throw;
                }
            }

            nextRecords.Add(new ManagedPluginRecord
            {
                Id = plugin.Id,
                Name = plugin.Name,
                Description = plugin.Description,
                Version = plugin.Version,
                JarName = plugin.JarName,
                Sha256 = plugin.Sha256,
                Enabled = isEnabled
            });
        }

        // Remove retired or superseded Airronscape-managed jars without touching user-placed jars.
        foreach (var oldJar in previousJars)
        {
            if (activeJarNames.Contains(oldJar))
            {
                continue;
            }

            var removedAny = false;
            var oldActivePath = Path.Combine(SideloadedDir, oldJar);
            var oldDisabledPath = Path.Combine(DisabledDir, oldJar);

            if (File.Exists(oldActivePath))
            {
                File.Delete(oldActivePath);
                removedAny = true;
            }

            if (File.Exists(oldDisabledPath))
            {
                File.Delete(oldDisabledPath);
                removedAny = true;
            }

            if (removedAny)
            {
                result.Removed++;
            }
        }

        var nextState = new ManagedState
        {
            UpdatedAt = manifest.UpdatedAt,
            Plugins = nextRecords
        };
        SaveManagedState(nextState);

        result.Plugins = nextRecords;
        return result;
    }

    public ManagedState SetPluginEnabled(string pluginId, bool enabled)
    {
        Directory.CreateDirectory(SideloadedDir);
        Directory.CreateDirectory(DisabledDir);

        var state = LoadManagedState();
        var record = state.Plugins.FirstOrDefault(p => string.Equals(p.Id, pluginId, StringComparison.OrdinalIgnoreCase));
        if (record == null)
        {
            return state;
        }

        var activePath = Path.Combine(SideloadedDir, record.JarName);
        var disabledPath = Path.Combine(DisabledDir, record.JarName);

        if (enabled)
        {
            if (File.Exists(disabledPath))
            {
                File.Move(disabledPath, activePath, overwrite: true);
            }
        }
        else
        {
            if (File.Exists(activePath))
            {
                File.Move(activePath, disabledPath, overwrite: true);
            }
        }

        record.Enabled = enabled;
        SaveManagedState(state);
        return state;
    }

    public async Task<UpdateInfo?> CheckForLauncherUpdateAsync(CancellationToken cancellationToken = default)
    {
        try
        {
            var json = await Http.GetStringAsync(ReleasesApiUrl, cancellationToken);
            using var doc = JsonDocument.Parse(json);
            if (doc.RootElement.ValueKind != JsonValueKind.Array)
            {
                return null;
            }

            if (!Version.TryParse(CurrentVersion, out var current))
            {
                return null;
            }

            foreach (var item in doc.RootElement.EnumerateArray())
            {
                var isDraft = item.TryGetProperty("draft", out var d) && d.GetBoolean();
                var isPrerelease = item.TryGetProperty("prerelease", out var p) && p.GetBoolean();
                if (isDraft || isPrerelease)
                {
                    continue;
                }

                var tag = item.TryGetProperty("tag_name", out var t) ? t.GetString() ?? "" : "";
                if (string.Equals(tag, "plugins-latest", StringComparison.OrdinalIgnoreCase))
                {
                    continue;
                }

                var cleanTag = tag.TrimStart('v', 'V');
                if (Version.TryParse(cleanTag, out var latest))
                {
                    var url = item.TryGetProperty("html_url", out var u)
                        ? u.GetString() ?? $"https://github.com/{RepoOwner}/{RepoName}/releases/latest"
                        : $"https://github.com/{RepoOwner}/{RepoName}/releases/latest";

                    return new UpdateInfo
                    {
                        LatestTag = tag,
                        ReleaseUrl = url,
                        IsNewer = latest > current
                    };
                }
            }
        }
        catch
        {
            // Non-blocking best-effort update check.
        }

        return null;
    }

    private static async Task<string> ComputeSha256Async(string filePath, CancellationToken cancellationToken)
    {
        await using var stream = File.OpenRead(filePath);
        var hash = await SHA256.HashDataAsync(stream, cancellationToken);
        return Convert.ToHexString(hash).ToLowerInvariant();
    }
}
