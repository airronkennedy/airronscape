using System.Text.Json.Serialization;

namespace Airronscape;

public sealed class PluginManifest
{
    [JsonPropertyName("schemaVersion")]
    public int SchemaVersion { get; set; } = 1;

    [JsonPropertyName("updatedAt")]
    public string UpdatedAt { get; set; } = string.Empty;

    [JsonPropertyName("plugins")]
    public List<PluginEntry> Plugins { get; set; } = new();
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
    public string UpdatedAt { get; set; } = string.Empty;
    public List<ManagedPluginRecord> Plugins { get; set; } = new();
}

public sealed class UpdateInfo
{
    public string LatestTag { get; set; } = string.Empty;
    public string ReleaseUrl { get; set; } = string.Empty;
    public bool IsNewer { get; set; }
}
