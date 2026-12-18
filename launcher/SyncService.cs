using System.Diagnostics;
using System.Security.Cryptography;
using System.Text.Json;

namespace Airronscape;

public sealed class SyncService
{
    public const string CurrentVersion = "1.1.0";
    public const string RepoOwner = "airronkennedy";
    public const string RepoName = "airronscape";
    public const string ManifestUrl = $"https://github.com/{RepoOwner}/{RepoName}/releases/download/plugins-latest/manifest.json";
    public const string DefaultLoaderUrl = $"https://github.com/{RepoOwner}/{RepoName}/releases/download/plugins-latest/airronscape-loader.jar";
    public const string ReleasesApiUrl = $"https://api.github.com/repos/{RepoOwner}/{RepoName}/releases";

    private static readonly HttpClient Http = CreateHttpClient();

    public string RuneLiteDir { get; }
    public string SideloadedDir { get; }
    public string DisabledDir { get; }
    public string ManagedStatePath { get; }
    public string CachedLoaderJarPath { get; }
    public string LoaderLogPath { get; }

    public SyncService()
    {
        var userProfile = Environment.GetFolderPath(Environment.SpecialFolder.UserProfile);
        RuneLiteDir = Path.Combine(userProfile, ".runelite");
        SideloadedDir = Path.Combine(RuneLiteDir, "sideloaded-plugins");
        DisabledDir = Path.Combine(RuneLiteDir, "airronscape-disabled");
        ManagedStatePath = Path.Combine(RuneLiteDir, "airronscape-managed.json");
        CachedLoaderJarPath = Path.Combine(RuneLiteDir, "airronscape-loader.jar");
        LoaderLogPath = Path.Combine(RuneLiteDir, "logs", "airronscape-loader.log");
    }

    private static HttpClient CreateHttpClient()
    {
        var client = new HttpClient
        {
            Timeout = TimeSpan.FromSeconds(45)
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
                var state = JsonSerializer.Deserialize(json, AirronscapeJsonContext.Default.ManagedState);
                if (state != null)
                {
                    return state;
                }
            }
        }
        catch
        {
            // Fall back to empty state if unreadable.
        }

        return new ManagedState();
    }

    public void SaveManagedState(ManagedState state)
    {
        Directory.CreateDirectory(RuneLiteDir);
        var json = JsonSerializer.Serialize(state, AirronscapeJsonContext.Default.ManagedState);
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
        var manifest = JsonSerializer.Deserialize(manifestJson, AirronscapeJsonContext.Default.PluginManifest)
            ?? throw new InvalidOperationException("Plugin manifest was empty or invalid.");

        var result = new SyncResult
        {
            UpdatedAt = manifest.UpdatedAt
        };

        // Also sync airronscape-loader.jar (for Jagex Launcher Bridge)
        result.LoaderUpdated = await SyncLoaderJarAsync(manifest.Loader, progress, cancellationToken);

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
                await DownloadVerifiedFileAsync(plugin.DownloadUrl, targetPath, plugin.Sha256, cancellationToken);
                result.Downloaded++;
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

    public async Task<bool> EnsureLoaderJarCachedAsync(IProgress<string>? progress = null, CancellationToken cancellationToken = default)
    {
        if (File.Exists(CachedLoaderJarPath))
        {
            return false;
        }
        return await SyncLoaderJarAsync(null, progress, cancellationToken);
    }

    private async Task<bool> SyncLoaderJarAsync(LoaderEntry? loaderEntry, IProgress<string>? progress, CancellationToken cancellationToken)
    {
        var url = !string.IsNullOrWhiteSpace(loaderEntry?.DownloadUrl) ? loaderEntry.DownloadUrl : DefaultLoaderUrl;
        var expectedSha = loaderEntry?.Sha256;

        if (File.Exists(CachedLoaderJarPath) && !string.IsNullOrWhiteSpace(expectedSha))
        {
            var existingHash = await ComputeSha256Async(CachedLoaderJarPath, cancellationToken);
            if (string.Equals(existingHash, expectedSha, StringComparison.OrdinalIgnoreCase))
            {
                return false;
            }
        }

        progress?.Report("Updating Jagex Launcher bridge...");
        await DownloadVerifiedFileAsync(url, CachedLoaderJarPath, expectedSha, cancellationToken);
        return true;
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

            Version? bestVersion = null;
            UpdateInfo? bestInfo = null;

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
                if (!Version.TryParse(cleanTag, out var candidate))
                {
                    continue;
                }

                string? exeUrl = null;
                string? shaUrl = null;
                if (item.TryGetProperty("assets", out var assets) && assets.ValueKind == JsonValueKind.Array)
                {
                    foreach (var asset in assets.EnumerateArray())
                    {
                        var name = asset.TryGetProperty("name", out var n) ? n.GetString() ?? "" : "";
                        var dl = asset.TryGetProperty("browser_download_url", out var u) ? u.GetString() ?? "" : "";
                        if (string.Equals(name, "Airronscape.exe", StringComparison.OrdinalIgnoreCase))
                        {
                            exeUrl = dl;
                        }
                        else if (string.Equals(name, "Airronscape.exe.sha256", StringComparison.OrdinalIgnoreCase))
                        {
                            shaUrl = dl;
                        }
                    }
                }

                if (string.IsNullOrWhiteSpace(exeUrl))
                {
                    continue;
                }

                if (bestVersion == null || candidate > bestVersion)
                {
                    bestVersion = candidate;
                    var htmlUrl = item.TryGetProperty("html_url", out var hu)
                        ? hu.GetString() ?? $"https://github.com/{RepoOwner}/{RepoName}/releases/latest"
                        : $"https://github.com/{RepoOwner}/{RepoName}/releases/latest";

                    bestInfo = new UpdateInfo
                    {
                        LatestTag = tag,
                        ReleaseUrl = htmlUrl,
                        ExeDownloadUrl = exeUrl,
                        Sha256DownloadUrl = shaUrl,
                        IsNewer = candidate > current
                    };
                }
            }

            return bestInfo;
        }
        catch
        {
            return null;
        }
    }

    public async Task<bool> DownloadAndApplySelfUpdateAsync(UpdateInfo update, IProgress<string>? progress = null, CancellationToken cancellationToken = default)
    {
        var currentExe = Environment.ProcessPath;
        if (string.IsNullOrWhiteSpace(currentExe) || !File.Exists(currentExe))
        {
            return false;
        }

        string? expectedSha = null;
        if (!string.IsNullOrWhiteSpace(update.Sha256DownloadUrl))
        {
            try
            {
                var shaText = await Http.GetStringAsync(update.Sha256DownloadUrl, cancellationToken);
                var firstToken = shaText.Trim().Split(new[] { ' ', '\t', '\r', '\n' }, StringSplitOptions.RemoveEmptyEntries).FirstOrDefault();
                if (!string.IsNullOrWhiteSpace(firstToken) && firstToken.Length == 64)
                {
                    expectedSha = firstToken;
                }
            }
            catch
            {
                // Proceed without hash if sha256 sidecar could not be fetched.
            }
        }

        var stagedExe = currentExe + ".new";
        progress?.Report($"Downloading Airronscape {update.LatestTag}...");
        await DownloadVerifiedFileAsync(update.ExeDownloadUrl, stagedExe, expectedSha, cancellationToken);

        var pid = Environment.ProcessId;
        var scriptPath = Path.Combine(Path.GetTempPath(), $"airronscape-update-{pid}.cmd");
        var scriptLines = new[]
        {
            "@echo off",
            "setlocal",
            "set \"COUNT=0\"",
            ":waitloop",
            $"tasklist /FI \"PID eq {pid}\" 2>NUL | find /I \"{pid}\" >NUL",
            "if errorlevel 1 goto replace",
            "set /a COUNT+=1",
            "if %COUNT% GEQ 20 goto replace",
            "timeout /t 1 /nobreak >NUL",
            "goto waitloop",
            ":replace",
            "timeout /t 1 /nobreak >NUL",
            $"move /Y \"{stagedExe}\" \"{currentExe}\" >NUL 2>&1",
            "if errorlevel 1 (",
            "  timeout /t 2 /nobreak >NUL",
            $"  move /Y \"{stagedExe}\" \"{currentExe}\" >NUL 2>&1",
            ")",
            $"start \"\" \"{currentExe}\"",
            "del \"%~f0\" >NUL 2>&1"
        };
        var script = string.Join("\r\n", scriptLines) + "\r\n";

        await File.WriteAllTextAsync(scriptPath, script, cancellationToken);

        progress?.Report($"Restarting into Airronscape {update.LatestTag}...");
        Process.Start(new ProcessStartInfo
        {
            FileName = "cmd.exe",
            Arguments = $"/c \"{scriptPath}\"",
            CreateNoWindow = true,
            UseShellExecute = false,
            WindowStyle = ProcessWindowStyle.Hidden
        });

        return true;
    }

    public static void CleanupStagedUpdateFile()
    {
        try
        {
            var currentExe = Environment.ProcessPath;
            if (!string.IsNullOrWhiteSpace(currentExe))
            {
                var staged = currentExe + ".new";
                if (File.Exists(staged))
                {
                    File.Delete(staged);
                }
            }
        }
        catch
        {
            // Ignore cleanup errors.
        }
    }

    private static async Task DownloadVerifiedFileAsync(string url, string targetPath, string? expectedSha256, CancellationToken cancellationToken)
    {
        var dir = Path.GetDirectoryName(targetPath);
        if (!string.IsNullOrWhiteSpace(dir))
        {
            Directory.CreateDirectory(dir);
        }

        var tmpPath = targetPath + ".tmp";
        try
        {
            using var response = await Http.GetAsync(url, HttpCompletionOption.ResponseHeadersRead, cancellationToken);
            response.EnsureSuccessStatusCode();
            await using (var remoteStream = await response.Content.ReadAsStreamAsync(cancellationToken))
            await using (var fileStream = File.Create(tmpPath))
            {
                await remoteStream.CopyToAsync(fileStream, cancellationToken);
            }

            if (!string.IsNullOrWhiteSpace(expectedSha256))
            {
                var downloadedHash = await ComputeSha256Async(tmpPath, cancellationToken);
                if (!string.Equals(downloadedHash, expectedSha256, StringComparison.OrdinalIgnoreCase))
                {
                    throw new InvalidOperationException($"Checksum mismatch for {Path.GetFileName(targetPath)}.");
                }
            }

            File.Move(tmpPath, targetPath, overwrite: true);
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

    private static async Task<string> ComputeSha256Async(string filePath, CancellationToken cancellationToken)
    {
        await using var stream = File.OpenRead(filePath);
        var hash = await SHA256.HashDataAsync(stream, cancellationToken);
        return Convert.ToHexString(hash).ToLowerInvariant();
    }
}
