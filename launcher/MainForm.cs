using System.Diagnostics;

namespace Airronscape;

public sealed class MainForm : Form
{
    private static readonly Color BgDeep = Color.FromArgb(11, 16, 32);
    private static readonly Color BgCard = Color.FromArgb(18, 26, 48);
    private static readonly Color BgModCard = Color.FromArgb(22, 33, 60);
    private static readonly Color BorderSubtle = Color.FromArgb(35, 50, 86);
    private static readonly Color TextPrimary = Color.FromArgb(237, 242, 255);
    private static readonly Color TextMuted = Color.FromArgb(142, 160, 200);
    private static readonly Color AccentBlue = Color.FromArgb(77, 163, 255);
    private static readonly Color AccentAmber = Color.FromArgb(232, 139, 58);
    private static readonly Color StatusGreen = Color.FromArgb(57, 217, 138);
    private static readonly Color StatusWarn = Color.FromArgb(245, 184, 65);
    private static readonly Color StatusRed = Color.FromArgb(255, 107, 107);

    private readonly SyncService _syncService = new();
    private readonly RuneLiteService _runeLiteService = new();

    private string? _runeLitePath;
    private bool _isSyncing;
    private string? _updateReleaseUrl;

    private readonly Panel _updateBanner = new();
    private readonly LinkLabel _updateLink = new();

    private readonly Label _runeLitePathLabel = new();
    private readonly Button _browseButton = new();
    private readonly Button _getRuneLiteButton = new();

    private readonly Label _jagexStatusLabel = new();
    private readonly Button _jagexToggleButton = new();
    private readonly Button _openLogButton = new();

    private readonly Label _modsHeaderLabel = new();
    private readonly Button _syncButton = new();
    private readonly Button _openFolderButton = new();
    private readonly Panel _modsListHost = new();

    private readonly Label _statusLabel = new();
    private readonly Button _launchButton = new();

    public MainForm()
    {
        SyncService.CleanupStagedUpdateFile();

        Text = "Airronscape";
        MinimumSize = new Size(780, 640);
        Size = new Size(820, 680);
        StartPosition = FormStartPosition.CenterScreen;
        BackColor = BgDeep;
        ForeColor = TextPrimary;
        Font = new Font("Segoe UI", 9.5f, FontStyle.Regular);
        DoubleBuffered = true;

        BuildLayout();
        RefreshRuneLiteUi();
        RenderModList(_syncService.LoadManagedState().Plugins);

        Shown += async (_, _) =>
        {
            var updated = await CheckAndApplySelfUpdateAsync();
            if (!updated)
            {
                await SyncModsAsync();
            }
        };
    }

    private void BuildLayout()
    {
        var root = new TableLayoutPanel
        {
            Dock = DockStyle.Fill,
            ColumnCount = 1,
            RowCount = 5,
            Padding = new Padding(20, 18, 20, 18),
            BackColor = BgDeep
        };
        root.RowStyles.Add(new RowStyle(SizeType.AutoSize));
        root.RowStyles.Add(new RowStyle(SizeType.AutoSize));
        root.RowStyles.Add(new RowStyle(SizeType.AutoSize));
        root.RowStyles.Add(new RowStyle(SizeType.Percent, 100f));
        root.RowStyles.Add(new RowStyle(SizeType.AutoSize));
        Controls.Add(root);

        // 1. Header
        var header = new Panel
        {
            Dock = DockStyle.Top,
            Height = 56,
            BackColor = BgDeep,
            Margin = new Padding(0, 0, 0, 10)
        };

        var titleLabel = new Label
        {
            Text = "AIRRONSCAPE",
            Font = new Font("Segoe UI", 18f, FontStyle.Bold),
            ForeColor = AccentBlue,
            AutoSize = true,
            Location = new Point(0, 0)
        };

        var subtitleLabel = new Label
        {
            Text = "Personal RuneLite Mod Launcher  |  Works with Official Jagex Launcher",
            Font = new Font("Segoe UI", 9.5f, FontStyle.Regular),
            ForeColor = TextMuted,
            AutoSize = true,
            Location = new Point(2, 33)
        };

        var versionLabel = new Label
        {
            Text = $"v{SyncService.CurrentVersion}",
            Font = new Font("Segoe UI", 9.5f, FontStyle.Bold),
            ForeColor = TextMuted,
            AutoSize = true,
            Anchor = AnchorStyles.Top | AnchorStyles.Right,
            Location = new Point(680, 10)
        };

        header.Controls.Add(titleLabel);
        header.Controls.Add(subtitleLabel);
        header.Controls.Add(versionLabel);
        header.Resize += (_, _) =>
        {
            versionLabel.Location = new Point(header.ClientSize.Width - versionLabel.Width, 10);
        };
        root.Controls.Add(header, 0, 0);

        // 2. Update Banner
        _updateBanner.Dock = DockStyle.Top;
        _updateBanner.Height = 36;
        _updateBanner.BackColor = Color.FromArgb(27, 42, 74);
        _updateBanner.Margin = new Padding(0, 0, 0, 10);
        _updateBanner.Padding = new Padding(12, 8, 12, 8);
        _updateBanner.Visible = false;

        _updateLink.AutoSize = true;
        _updateLink.LinkColor = AccentAmber;
        _updateLink.ActiveLinkColor = TextPrimary;
        _updateLink.VisitedLinkColor = AccentAmber;
        _updateLink.Font = new Font("Segoe UI", 9.5f, FontStyle.Bold);
        _updateLink.Location = new Point(12, 9);
        _updateLink.LinkClicked += (_, _) =>
        {
            if (!string.IsNullOrWhiteSpace(_updateReleaseUrl))
            {
                OpenUrl(_updateReleaseUrl);
            }
        };
        _updateBanner.Controls.Add(_updateLink);
        root.Controls.Add(_updateBanner, 0, 1);

        // 3. RuneLite & Jagex Launcher Bridge Card
        var rlCard = CreateCardPanel();
        rlCard.Dock = DockStyle.Top;
        rlCard.Height = 136;
        rlCard.Margin = new Padding(0, 0, 0, 14);
        rlCard.Padding = new Padding(16, 12, 16, 12);

        var rlTitle = new Label
        {
            Text = "OFFICIAL RUNELITE & JAGEX LAUNCHER BRIDGE",
            Font = new Font("Segoe UI", 8.5f, FontStyle.Bold),
            ForeColor = TextMuted,
            AutoSize = true,
            Location = new Point(16, 12)
        };

        _runeLitePathLabel.Font = new Font("Segoe UI", 9.5f, FontStyle.Regular);
        _runeLitePathLabel.ForeColor = TextPrimary;
        _runeLitePathLabel.AutoEllipsis = true;
        _runeLitePathLabel.Location = new Point(16, 33);
        _runeLitePathLabel.Size = new Size(490, 22);
        _runeLitePathLabel.Anchor = AnchorStyles.Top | AnchorStyles.Left | AnchorStyles.Right;

        StyleSecondaryButton(_browseButton, "Browse...");
        _browseButton.Size = new Size(92, 30);
        _browseButton.Anchor = AnchorStyles.Top | AnchorStyles.Right;
        _browseButton.Click += (_, _) => BrowseForRuneLite();

        StyleAccentButton(_getRuneLiteButton, "Get RuneLite", AccentBlue);
        _getRuneLiteButton.Size = new Size(112, 30);
        _getRuneLiteButton.Anchor = AnchorStyles.Top | AnchorStyles.Right;
        _getRuneLiteButton.Visible = false;
        _getRuneLiteButton.Click += (_, _) => OpenUrl("https://runelite.net/");

        var divider = new Panel
        {
            Height = 1,
            BackColor = BorderSubtle,
            Location = new Point(16, 68),
            Size = new Size(680, 1),
            Anchor = AnchorStyles.Top | AnchorStyles.Left | AnchorStyles.Right
        };

        _jagexStatusLabel.Font = new Font("Segoe UI", 9f, FontStyle.Bold);
        _jagexStatusLabel.ForeColor = TextMuted;
        _jagexStatusLabel.AutoSize = true;
        _jagexStatusLabel.Location = new Point(16, 78);

        var jagexNoteLabel = new Label
        {
            Text = "Click Enable once, then launch RuneLite from the official Jagex Launcher as normal.",
            Font = new Font("Segoe UI", 8.5f, FontStyle.Regular),
            ForeColor = TextMuted,
            AutoSize = true,
            Location = new Point(16, 102)
        };

        StyleSecondaryButton(_openLogButton, "Loader Log");
        _openLogButton.Size = new Size(96, 32);
        _openLogButton.Anchor = AnchorStyles.Top | AnchorStyles.Right;
        _openLogButton.Click += (_, _) => OpenLoaderLog();

        StyleAccentButton(_jagexToggleButton, "Enable for Jagex Launcher", AccentAmber);
        _jagexToggleButton.Size = new Size(192, 32);
        _jagexToggleButton.Anchor = AnchorStyles.Top | AnchorStyles.Right;
        _jagexToggleButton.Click += async (_, _) => await ToggleJagexBridgeAsync();

        rlCard.Controls.AddRange(new Control[]
        {
            rlTitle, _runeLitePathLabel, _browseButton, _getRuneLiteButton,
            divider, _jagexStatusLabel, jagexNoteLabel, _openLogButton, _jagexToggleButton
        });

        rlCard.Resize += (_, _) =>
        {
            var right = rlCard.ClientSize.Width - 16;
            _browseButton.Location = new Point(right - _browseButton.Width, 26);
            _getRuneLiteButton.Location = new Point(_browseButton.Left - _getRuneLiteButton.Width - 8, 26);
            var pathRight = _getRuneLiteButton.Visible ? _getRuneLiteButton.Left - 12 : _browseButton.Left - 12;
            _runeLitePathLabel.Width = Math.Max(150, pathRight - 16);
            divider.Width = rlCard.ClientSize.Width - 32;
            _jagexToggleButton.Location = new Point(right - _jagexToggleButton.Width, 84);
            _openLogButton.Location = new Point(_jagexToggleButton.Left - _openLogButton.Width - 8, 84);
        };
        root.Controls.Add(rlCard, 0, 2);

        // 4. Synced Mods Card
        var modsCard = CreateCardPanel();
        modsCard.Dock = DockStyle.Fill;
        modsCard.Margin = new Padding(0, 0, 0, 14);
        modsCard.Padding = new Padding(16, 12, 16, 12);

        var modsTopBar = new Panel
        {
            Dock = DockStyle.Top,
            Height = 36,
            BackColor = BgCard
        };

        _modsHeaderLabel.Text = "SYNCED MODS";
        _modsHeaderLabel.Font = new Font("Segoe UI", 9f, FontStyle.Bold);
        _modsHeaderLabel.ForeColor = TextMuted;
        _modsHeaderLabel.AutoSize = true;
        _modsHeaderLabel.Location = new Point(0, 8);

        StyleSecondaryButton(_openFolderButton, "Open Mods Folder");
        _openFolderButton.Size = new Size(134, 30);
        _openFolderButton.Anchor = AnchorStyles.Top | AnchorStyles.Right;
        _openFolderButton.Click += (_, _) => OpenModsFolder();

        StyleAccentButton(_syncButton, "Sync Mods", AccentBlue);
        _syncButton.Size = new Size(104, 30);
        _syncButton.Anchor = AnchorStyles.Top | AnchorStyles.Right;
        _syncButton.Click += async (_, _) => await SyncModsAsync();

        modsTopBar.Controls.Add(_modsHeaderLabel);
        modsTopBar.Controls.Add(_openFolderButton);
        modsTopBar.Controls.Add(_syncButton);
        modsTopBar.Resize += (_, _) =>
        {
            var right = modsTopBar.ClientSize.Width;
            _syncButton.Location = new Point(right - _syncButton.Width, 2);
            _openFolderButton.Location = new Point(_syncButton.Left - _openFolderButton.Width - 8, 2);
        };

        _modsListHost.Dock = DockStyle.Fill;
        _modsListHost.AutoScroll = true;
        _modsListHost.BackColor = BgCard;
        _modsListHost.Padding = new Padding(0, 8, 4, 0);

        modsCard.Controls.Add(_modsListHost);
        modsCard.Controls.Add(modsTopBar);
        root.Controls.Add(modsCard, 0, 3);

        // 5. Footer Action Bar
        var footer = new Panel
        {
            Dock = DockStyle.Bottom,
            Height = 46,
            BackColor = BgDeep
        };

        _statusLabel.Text = "Ready.";
        _statusLabel.Font = new Font("Segoe UI", 9.5f, FontStyle.Regular);
        _statusLabel.ForeColor = TextMuted;
        _statusLabel.AutoEllipsis = true;
        _statusLabel.Location = new Point(0, 12);
        _statusLabel.Size = new Size(500, 24);
        _statusLabel.Anchor = AnchorStyles.Top | AnchorStyles.Left | AnchorStyles.Right;

        StyleSecondaryButton(_launchButton, "Launch RuneLite Direct");
        _launchButton.Font = new Font("Segoe UI", 9.5f, FontStyle.Bold);
        _launchButton.Size = new Size(184, 40);
        _launchButton.Anchor = AnchorStyles.Top | AnchorStyles.Right;
        _launchButton.Click += (_, _) => LaunchOfficialRuneLite();

        footer.Controls.Add(_statusLabel);
        footer.Controls.Add(_launchButton);
        footer.Resize += (_, _) =>
        {
            _launchButton.Location = new Point(footer.ClientSize.Width - _launchButton.Width, 3);
            _statusLabel.Width = Math.Max(150, _launchButton.Left - 16);
        };
        root.Controls.Add(footer, 0, 4);
    }

    private static Panel CreateCardPanel()
    {
        var panel = new Panel
        {
            BackColor = BgCard
        };
        panel.Paint += (_, e) =>
        {
            using var pen = new Pen(BorderSubtle, 1);
            e.Graphics.DrawRectangle(pen, 0, 0, panel.Width - 1, panel.Height - 1);
        };
        return panel;
    }

    private static void StyleSecondaryButton(Button btn, string text)
    {
        btn.Text = text;
        btn.FlatStyle = FlatStyle.Flat;
        btn.FlatAppearance.BorderSize = 1;
        btn.FlatAppearance.BorderColor = BorderSubtle;
        btn.FlatAppearance.MouseOverBackColor = Color.FromArgb(30, 44, 78);
        btn.BackColor = Color.FromArgb(22, 33, 60);
        btn.ForeColor = TextPrimary;
        btn.Font = new Font("Segoe UI", 9f, FontStyle.Regular);
        btn.Cursor = Cursors.Hand;
    }

    private static void StyleAccentButton(Button btn, string text, Color bg)
    {
        btn.Text = text;
        btn.FlatStyle = FlatStyle.Flat;
        btn.FlatAppearance.BorderSize = 0;
        btn.BackColor = bg;
        btn.ForeColor = Color.FromArgb(11, 16, 32);
        btn.Font = new Font("Segoe UI", 9f, FontStyle.Bold);
        btn.Cursor = Cursors.Hand;
    }

    private void RefreshRuneLiteUi()
    {
        _runeLitePath = _runeLiteService.DetectRuneLitePath();

        if (!string.IsNullOrWhiteSpace(_runeLitePath))
        {
            _runeLitePathLabel.Text = _runeLitePath;
            _runeLitePathLabel.ForeColor = TextPrimary;
            _getRuneLiteButton.Visible = false;
            _launchButton.Enabled = true;

            var installed = _runeLiteService.IsJagexBridgeInstalled(_runeLitePath);
            if (installed)
            {
                _jagexStatusLabel.Text = "Jagex Launcher Bridge: Installed - launch RuneLite from the Jagex Launcher";
                _jagexStatusLabel.ForeColor = StatusGreen;
                StyleSecondaryButton(_jagexToggleButton, "Disable Jagex Bridge");
            }
            else
            {
                _jagexStatusLabel.Text = "Jagex Launcher Bridge: Not installed";
                _jagexStatusLabel.ForeColor = StatusWarn;
                StyleAccentButton(_jagexToggleButton, "Enable for Jagex Launcher", AccentAmber);
            }
            _jagexToggleButton.Enabled = true;
        }
        else
        {
            _runeLitePathLabel.Text = "Official RuneLite was not found. Install it or click Browse...";
            _runeLitePathLabel.ForeColor = StatusWarn;
            _getRuneLiteButton.Visible = true;
            _launchButton.Enabled = false;

            _jagexStatusLabel.Text = "Jagex Launcher Bridge: RuneLite not detected";
            _jagexStatusLabel.ForeColor = TextMuted;
            StyleSecondaryButton(_jagexToggleButton, "Enable for Jagex Launcher");
            _jagexToggleButton.Enabled = false;
        }

        PerformLayout();
    }

    private void BrowseForRuneLite()
    {
        using var dialog = new OpenFileDialog
        {
            Title = "Select Official RuneLite.exe",
            Filter = "RuneLite Executable (RuneLite.exe)|RuneLite.exe|Executable Files (*.exe)|*.exe",
            CheckFileExists = true
        };

        if (dialog.ShowDialog(this) == DialogResult.OK)
        {
            _runeLiteService.SaveCustomRuneLitePath(dialog.FileName);
            RefreshRuneLiteUi();
            SetStatus("Saved custom RuneLite path.", StatusGreen);
        }
    }

    private async Task ToggleJagexBridgeAsync()
    {
        if (string.IsNullOrWhiteSpace(_runeLitePath))
        {
            return;
        }

        _jagexToggleButton.Enabled = false;
        try
        {
            var currentlyInstalled = _runeLiteService.IsJagexBridgeInstalled(_runeLitePath);
            if (!currentlyInstalled)
            {
                var progress = new Progress<string>(msg => SetStatus(msg, AccentBlue));
                await _syncService.EnsureLoaderJarCachedAsync(progress);
                _runeLiteService.InstallJagexBridge(_runeLitePath, _syncService.CachedLoaderJarPath);
                RefreshRuneLiteUi();
                SetStatus("Jagex Launcher Bridge installed (config.json backed up). Launch RuneLite from the Jagex Launcher.", StatusGreen);
            }
            else
            {
                _runeLiteService.UninstallJagexBridge(_runeLitePath);
                RefreshRuneLiteUi();
                SetStatus("Jagex Launcher Bridge removed and original RuneLite config.json restored.", TextMuted);
            }
        }
        catch (Exception ex)
        {
            RefreshRuneLiteUi();
            SetStatus($"Could not update Jagex Launcher Bridge: {ex.Message}", StatusRed);
        }
    }

    private async Task<bool> CheckAndApplySelfUpdateAsync()
    {
        var update = await _syncService.CheckForLauncherUpdateAsync();
        if (update is not { IsNewer: true })
        {
            return false;
        }

        _updateReleaseUrl = update.ReleaseUrl;
        _updateLink.Text = $"Updating Airronscape launcher to {update.LatestTag}...";
        _updateBanner.Visible = true;

        try
        {
            var progress = new Progress<string>(msg => SetStatus(msg, AccentAmber));
            var launchedUpdater = await _syncService.DownloadAndApplySelfUpdateAsync(update, progress);
            if (launchedUpdater)
            {
                Application.Exit();
                return true;
            }
        }
        catch (Exception ex)
        {
            _updateLink.Text = $"Launcher update {update.LatestTag} available - Click here to download manually";
            SetStatus($"Auto-update skipped ({ex.Message}). Continuing with mod sync...", StatusWarn);
        }

        return false;
    }

    private async Task SyncModsAsync()
    {
        if (_isSyncing)
        {
            return;
        }

        _isSyncing = true;
        _syncButton.Enabled = false;
        SetStatus("Syncing Airronscape mods from GitHub...", AccentBlue);

        try
        {
            var progress = new Progress<string>(msg => SetStatus(msg, AccentBlue));
            var result = await _syncService.SyncAsync(progress);
            _runeLiteService.RefreshInstalledLoaderJarIfPresent(_runeLitePath, _syncService.CachedLoaderJarPath);
            RenderModList(result.Plugins);
            RefreshRuneLiteUi();

            var activeCount = result.Plugins.Count(p => p.Enabled);
            var bridgeReady = _runeLiteService.IsJagexBridgeInstalled(_runeLitePath);
            var summary = $"{result.Plugins.Count} mod(s) synced ({activeCount} active, {result.Downloaded} downloaded, {result.UpToDate} up to date";
            if (result.Removed > 0)
            {
                summary += $", {result.Removed} retired";
            }
            summary += bridgeReady
                ? "). Ready - open RuneLite from Jagex Launcher."
                : "). Click Enable for Jagex Launcher to activate.";

            SetStatus(summary, StatusGreen);
        }
        catch (Exception ex)
        {
            RenderModList(_syncService.LoadManagedState().Plugins);
            SetStatus($"Sync failed: {ex.Message}", StatusRed);
        }
        finally
        {
            _isSyncing = false;
            _syncButton.Enabled = true;
        }
    }

    private void RenderModList(List<ManagedPluginRecord> plugins)
    {
        _modsListHost.SuspendLayout();
        _modsListHost.Controls.Clear();

        var activeCount = plugins.Count(p => p.Enabled);
        _modsHeaderLabel.Text = $"SYNCED MODS ({activeCount}/{plugins.Count} ACTIVE)";

        if (plugins.Count == 0)
        {
            var emptyLabel = new Label
            {
                Text = "No Airronscape mods synced yet. Click Sync Mods to fetch the latest plugins.",
                ForeColor = TextMuted,
                Font = new Font("Segoe UI", 9.5f, FontStyle.Regular),
                AutoSize = true,
                Location = new Point(4, 12)
            };
            _modsListHost.Controls.Add(emptyLabel);
            _modsListHost.ResumeLayout();
            return;
        }

        var y = 4;
        var cardWidth = Math.Max(420, _modsListHost.ClientSize.Width - 24);

        foreach (var plugin in plugins)
        {
            var row = CreateModRow(plugin, cardWidth);
            row.Location = new Point(0, y);
            row.Anchor = AnchorStyles.Top | AnchorStyles.Left | AnchorStyles.Right;
            _modsListHost.Controls.Add(row);
            y += row.Height + 8;
        }

        _modsListHost.ResumeLayout();
    }

    private Panel CreateModRow(ManagedPluginRecord plugin, int width)
    {
        var card = new Panel
        {
            Size = new Size(width, 68),
            BackColor = BgModCard,
            Padding = new Padding(12, 10, 12, 10)
        };
        card.Paint += (_, e) =>
        {
            using var pen = new Pen(BorderSubtle, 1);
            e.Graphics.DrawRectangle(pen, 0, 0, card.Width - 1, card.Height - 1);
        };

        var checkBox = new CheckBox
        {
            Checked = plugin.Enabled,
            AutoSize = true,
            Location = new Point(14, 24),
            BackColor = BgModCard,
            Cursor = Cursors.Hand
        };

        var nameLabel = new Label
        {
            Text = $"{plugin.Name}   v{plugin.Version}",
            Font = new Font("Segoe UI", 10f, FontStyle.Bold),
            ForeColor = TextPrimary,
            AutoSize = true,
            Location = new Point(42, 11)
        };

        var descLabel = new Label
        {
            Text = string.IsNullOrWhiteSpace(plugin.Description) ? plugin.Id : plugin.Description,
            Font = new Font("Segoe UI", 8.75f, FontStyle.Regular),
            ForeColor = TextMuted,
            AutoEllipsis = true,
            Location = new Point(42, 35),
            Size = new Size(Math.Max(220, width - 140), 20),
            Anchor = AnchorStyles.Top | AnchorStyles.Left | AnchorStyles.Right
        };

        var stateLabel = new Label
        {
            Text = plugin.Enabled ? "Active" : "Disabled",
            Font = new Font("Segoe UI", 8.5f, FontStyle.Bold),
            ForeColor = plugin.Enabled ? StatusGreen : TextMuted,
            AutoSize = true,
            Anchor = AnchorStyles.Top | AnchorStyles.Right,
            Location = new Point(width - 78, 24)
        };

        checkBox.CheckedChanged += (_, _) =>
        {
            try
            {
                var updatedState = _syncService.SetPluginEnabled(plugin.Id, checkBox.Checked);
                stateLabel.Text = checkBox.Checked ? "Active" : "Disabled";
                stateLabel.ForeColor = checkBox.Checked ? StatusGreen : TextMuted;
                var count = updatedState.Plugins.Count(p => p.Enabled);
                _modsHeaderLabel.Text = $"SYNCED MODS ({count}/{updatedState.Plugins.Count} ACTIVE)";
                SetStatus(
                    checkBox.Checked ? $"Enabled {plugin.Name}." : $"Disabled {plugin.Name}.",
                    checkBox.Checked ? StatusGreen : TextMuted);
            }
            catch (Exception ex)
            {
                SetStatus($"Failed to toggle {plugin.Name}: {ex.Message}", StatusRed);
            }
        };

        card.Controls.AddRange(new Control[] { checkBox, nameLabel, descLabel, stateLabel });
        card.Resize += (_, _) =>
        {
            stateLabel.Location = new Point(card.ClientSize.Width - stateLabel.Width - 14, 24);
            descLabel.Width = Math.Max(160, stateLabel.Left - descLabel.Left - 12);
        };
        return card;
    }

    private void LaunchOfficialRuneLite()
    {
        if (string.IsNullOrWhiteSpace(_runeLitePath) || !File.Exists(_runeLitePath))
        {
            RefreshRuneLiteUi();
            SetStatus("Official RuneLite was not found. Install it or select RuneLite.exe with Browse...", StatusWarn);
            return;
        }

        try
        {
            _runeLiteService.LaunchRuneLite(_runeLitePath);
            SetStatus("Launched official RuneLite directly (for Jagex Accounts, launch from Jagex Launcher).", StatusGreen);
        }
        catch (Exception ex)
        {
            SetStatus($"Failed to launch RuneLite: {ex.Message}", StatusRed);
        }
    }

    private void OpenModsFolder()
    {
        try
        {
            Directory.CreateDirectory(_syncService.SideloadedDir);
            Process.Start(new ProcessStartInfo
            {
                FileName = _syncService.SideloadedDir,
                UseShellExecute = true
            });
        }
        catch (Exception ex)
        {
            SetStatus($"Could not open mods folder: {ex.Message}", StatusRed);
        }
    }

    private void OpenLoaderLog()
    {
        try
        {
            var logPath = _syncService.LoaderLogPath;
            if (File.Exists(logPath))
            {
                Process.Start(new ProcessStartInfo
                {
                    FileName = logPath,
                    UseShellExecute = true
                });
            }
            else
            {
                var logsDir = Path.GetDirectoryName(logPath) ?? _syncService.RuneLiteDir;
                Directory.CreateDirectory(logsDir);
                Process.Start(new ProcessStartInfo
                {
                    FileName = logsDir,
                    UseShellExecute = true
                });
                SetStatus("No loader log yet. Launch RuneLite from the Jagex Launcher once to generate it.", TextMuted);
            }
        }
        catch (Exception ex)
        {
            SetStatus($"Could not open loader log: {ex.Message}", StatusRed);
        }
    }

    private static void OpenUrl(string url)
    {
        try
        {
            Process.Start(new ProcessStartInfo
            {
                FileName = url,
                UseShellExecute = true
            });
        }
        catch
        {
            // Ignore browser launch failures.
        }
    }

    private void SetStatus(string message, Color color)
    {
        _statusLabel.Text = message;
        _statusLabel.ForeColor = color;
    }
}
