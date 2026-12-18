using System.Text.Json.Serialization;

namespace Airronscape;

[JsonSourceGenerationOptions(
    WriteIndented = true,
    PropertyNameCaseInsensitive = true)]
[JsonSerializable(typeof(PluginManifest))]
[JsonSerializable(typeof(ManagedState))]
[JsonSerializable(typeof(AppSettings))]
public sealed partial class AirronscapeJsonContext : JsonSerializerContext
{
}

public sealed class PluginManifest
{
    [JsonPropertyName("schemaVersion")]
    public int SchemaVersion { get; set; } = 1;

    [JsonPropertyName("updatedAt")]
    public string UpdatedAt { get; set; } = string.Empty;

    [JsonPropertyName("loader")]
    public LoaderEntry? Loader { get; set; }

    [JsonPropertyName("plugins")]
    public List<PluginEntry> Plugins { get; set; } = new();
}

public sealed class LoaderEntry
{
    [JsonPropertyName("jarName")]
    public string JarName { get; set; } = "airronscape-loader.jar";

    [JsonPropertyName("downloadUrl")]
    public string DownloadUrl { get; set; } = string.Empty;

    [JsonPropertyName("sha256")]
    public string Sha256 { get; set; } = string.Empty;
}

public sealed class PluginEntry
{
    [JsonPropertyName("id")]
    public string Id { get; set; } = string.Empty;

    [JsonPropertyName("name")]
    public string Name { get; set; } = string.Empty;

    [JsonPropertyName("description")]
    public string Description { get; set; } = string.Empty;

    [JsonPropertyName("version")]
    public string Version { get; set; } = string.Empty;

    [JsonPropertyName("jarName")]
    public string JarName { get; set; } = string.Empty;

    [JsonPropertyName("downloadUrl")]
    public string DownloadUrl { get; set; } = string.Empty;

    [JsonPropertyName("sha256")]
    public string Sha256 { get; set; } = string.Empty;
}

public sealed class ManagedPluginRecord
{
    [JsonPropertyName("id")]
    public string Id { get; set; } = string.Empty;

    [JsonPropertyName("name")]
    public string Name { get; set; } = string.Empty;

    [JsonPropertyName("description")]
    public string Description { get; set; } = string.Empty;

    [JsonPropertyName("version")]
    public string Version { get; set; } = string.Empty;

    [JsonPropertyName("jarName")]
    public string JarName { get; set; } = string.Empty;

    [JsonPropertyName("sha256")]
    public string Sha256 { get; set; } = string.Empty;

    [JsonPropertyName("enabled")]
    public bool Enabled { get; set; } = true;
}

public sealed class ManagedState
{
    [JsonPropertyName("updatedAt")]
    public string UpdatedAt { get; set; } = string.Empty;

    [JsonPropertyName("plugins")]
    public List<ManagedPluginRecord> Plugins { get; set; } = new();
}

public sealed class AppSettings
{
    [JsonPropertyName("customRuneLitePath")]
    public string? CustomRuneLitePath { get; set; }
}

public sealed class SyncResult
{
    public int Downloaded { get; set; }
    public int UpToDate { get; set; }
    public int Removed { get; set; }
    public bool LoaderUpdated { get; set; }
    public string UpdatedAt { get; set; } = string.Empty;
    public List<ManagedPluginRecord> Plugins { get; set; } = new();
}

public sealed class UpdateInfo
{
    public string LatestTag { get; set; } = string.Empty;
    public string ReleaseUrl { get; set; } = string.Empty;
    public string ExeDownloadUrl { get; set; } = string.Empty;
    public string? Sha256DownloadUrl { get; set; }
    public bool IsNewer { get; set; }
}
