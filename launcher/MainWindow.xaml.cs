using System.Diagnostics;
using System.IO;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Media;
using System.Windows.Media.Animation;
using OalgoCraft.Launcher.Models;
using OalgoCraft.Launcher.Services;

namespace OalgoCraft.Launcher;

public partial class MainWindow : Window
{
    private readonly MicrosoftAuthService _authService = new();
    private readonly MinecraftLaunchService _launchService;
    private readonly Stopwatch _clock = Stopwatch.StartNew();
    private readonly Storyboard _progressAnimation;
    private LauncherAccount? _account;
    private Process? _gameProcess;
    private bool _busy;
    private bool _panoramaRunning;
    private string _readyText = "";

    // Layer widths in source pixels and drift speeds, as the game's title screen (TitleScreenMixin) draws them.
    private readonly (Image Image, double Width, double Parallax)[] _layers;
    private double _scale = 1;

    public MainWindow()
    {
        InitializeComponent();
        _layers = [(SkyLayer, 1920, 0), (FarLayer, 2880, 0.18), (NearLayer, 3840, 0.32)];
        Tagline.Text = string.Join(" ", Tagline.Text.ToCharArray()); // letter-spaced, like the website
        _progressAnimation = BuildProgressAnimation();

        _launchService = new MinecraftLaunchService();
        try
        {
            AgeStrip.ItemsSource = AgeJourneyMap.Load(
                Path.Combine(_launchService.Paths.ProjectRoot, "config", "oalgocraft", "ages.json"));
        }
        catch
        {
            AgeStrip.Visibility = Visibility.Collapsed;
        }

        MemorySlider.Minimum = LauncherSettings.MinMemoryGb;
        MemorySlider.Maximum = LauncherSettings.MaxMemoryGb;
        MemorySlider.Value = LauncherSettings.MemoryGb;
        ShowMemory();
        _memoryReady = true;

        _account = AccountStore.Load();
        UpdateAccountUi();
        CheckPack();

        Panorama.SizeChanged += (_, _) => LayoutPanorama();
        StateChanged += (_, _) => OnWindowStateChanged();
        Loaded += (_, _) => SetPanoramaRunning(true);
        Closed += (_, _) => SetPanoramaRunning(false);
    }

    // ------------------------------------------------------------------ panorama

    private void LayoutPanorama()
    {
        var width = Panorama.ActualWidth;
        var height = Panorama.ActualHeight;
        if (width <= 0 || height <= 0)
            return;

        _scale = Math.Max(width / 1920, height / 1080);
        foreach (var (image, sourceWidth, _) in _layers)
        {
            image.Width = Math.Round(sourceWidth * _scale);
            image.Height = Math.Round(1080 * _scale);
            Canvas.SetTop(image, Math.Round(height - image.Height)); // keep the ground on the bottom edge
        }

        DrawPanorama();
    }

    private void DrawPanorama()
    {
        var width = Panorama.ActualWidth;
        var t = _clock.Elapsed.TotalMilliseconds;
        foreach (var (image, _, parallax) in _layers)
        {
            var overflow = Math.Max(0, image.Width - width);
            var offset = parallax > 0
                ? (0.5 - Math.Cos(t * 0.000035 * parallax % (Math.PI * 2)) * 0.5) * overflow
                : overflow / 2;
            Canvas.SetLeft(image, -Math.Round(offset));
        }
    }

    private void Panorama_Rendering(object? sender, EventArgs e) => DrawPanorama();

    // The drift stops while the game runs or the window is minimised, so it costs nothing next to Minecraft.
    private void SetPanoramaRunning(bool run)
    {
        run = run && WindowState != WindowState.Minimized && _gameProcess is null && IsLoaded;
        if (run == _panoramaRunning)
            return;
        _panoramaRunning = run;
        if (run)
            CompositionTarget.Rendering += Panorama_Rendering;
        else
            CompositionTarget.Rendering -= Panorama_Rendering;
    }

    private void OnWindowStateChanged()
    {
        // A borderless window maximises a few pixels past the screen edge; pull the content back in.
        Root.Margin = WindowState == WindowState.Maximized ? new Thickness(7) : new Thickness(0);
        SetPanoramaRunning(true);
    }

    private void MinimizeButton_Click(object sender, RoutedEventArgs e) => WindowState = WindowState.Minimized;

    private void CloseButton_Click(object sender, RoutedEventArgs e) => Close();

    // ------------------------------------------------------------------ account

    private void AccountActionButton_Click(object sender, RoutedEventArgs e)
    {
        if (_busy)
            return;

        if (_account is not null)
        {
            var answer = MessageBox.Show(this,
                $"Sign out {_account.Name}? You can sign in with another account afterwards.",
                "Sign out", MessageBoxButton.YesNo, MessageBoxImage.Question);
            if (answer != MessageBoxResult.Yes)
                return;

            AccountStore.SignOut();
            _account = null;
            UpdateAccountUi();
            SetStatus(_readyText);
            return;
        }

        ShowLogin();
    }

    private bool ShowLogin()
    {
        if (!LoginMethodWindow.Run(this))
            return false;

        _account = AccountStore.Load();
        UpdateAccountUi();
        SetStatus(_account is null ? _readyText : $"Welcome, {_account.Name}.");
        return _account is not null;
    }

    private void UpdateAccountUi()
    {
        SkinFaceImage.Source = null;
        SkinHatImage.Source = null;

        if (_account is null)
        {
            AccountNameText.Text = "Not signed in";
            AccountStatusText.Text = "Microsoft or offline";
            AccountAvatarText.Text = "?";
            AccountActionButton.Content = "Sign in";
            PlayButton.Content = "Sign in to play";
        }
        else
        {
            AccountNameText.Text = _account.Name;
            AccountStatusText.Text = _account.Mode == AccountMode.Microsoft ? "Microsoft account" : "Offline account";
            AccountAvatarText.Text = _account.Name[..1].ToUpperInvariant();
            AccountActionButton.Content = "Sign out";
            PlayButton.Content = "Play";
            if (_account.Mode == AccountMode.Microsoft)
                _ = LoadSkinAsync(_account);
        }

        UpdateButtons();
    }

    private async Task LoadSkinAsync(LauncherAccount account)
    {
        var face = await SkinService.LoadFaceAsync(account.Uuid);
        if (face is null || !ReferenceEquals(account, _account))
            return;
        SkinFaceImage.Source = face.Face;
        SkinHatImage.Source = face.Hat;
        AccountAvatarText.Text = "";
    }

    // ------------------------------------------------------------------ actions

    private async void PlayButton_Click(object sender, RoutedEventArgs e)
    {
        if (_busy || _gameProcess is not null)
            return;
        if (_account is null && !ShowLogin())
            return;
        var account = _account!;

        SetBusy(true);
        try
        {
            GameSession session;
            if (account.Mode == AccountMode.Microsoft)
            {
                SetStatus("Checking your Microsoft sign-in…");
                AuthenticatedMinecraft refreshed;
                try
                {
                    refreshed = await _authService.RefreshAccountAsync(account, CancellationToken.None);
                }
                catch (Exception exception) when (exception is not OperationCanceledException)
                {
                    throw new InvalidOperationException(
                        $"Your Microsoft sign-in could not be renewed. Sign out, then sign in again.\n\n{exception.Message}");
                }

                _account = AccountStore.SaveMicrosoft(refreshed.Name, refreshed.Uuid, refreshed.RefreshToken);
                session = refreshed.Session;
                if (_account.Name != account.Name)
                    UpdateAccountUi();
            }
            else
            {
                session = new GameSession(account.Name, account.Uuid, "0", "legacy", "");
            }

            SetStatus("Starting OalgoCraft…");
            _gameProcess = await Task.Run(() => _launchService.StartGame(session));
            _gameProcess.Exited += GameProcess_Exited;
            if (_gameProcess.HasExited)
            {
                HandleGameExit(_gameProcess.ExitCode);
                return;
            }

            SetPanoramaRunning(false);
            ShowProgress(false);
            SetStatus("OalgoCraft is running. Have a good journey.");
            UpdateButtons();
        }
        catch (Exception exception)
        {
            SetStatus("The game could not start.", error: true);
            MessageBox.Show(this,
                $"{exception.Message}\n\nIf the game closed while starting, see _client\\game\\logs\\oalgocraft-launcher.log.",
                "OalgoCraft could not start", MessageBoxButton.OK, MessageBoxImage.Error);
            SetBusy(false);
        }
    }

    private async void RepairButton_Click(object sender, RoutedEventArgs e)
    {
        if (_busy)
            return;

        SetBusy(true);
        SetStatus("Checking pack files…");
        try
        {
            var copied = await _launchService.RepairPackAsync();
            CheckPack();
            SetStatus(copied == 0
                ? "Every pack file is in place. Nothing needed repair."
                : $"Restored {copied} missing or damaged file{(copied == 1 ? "" : "s")}.");
        }
        catch (Exception exception)
        {
            SetStatus("Some pack files need attention.", error: true);
            MessageBox.Show(this, exception.Message, "Could not repair pack files",
                MessageBoxButton.OK, MessageBoxImage.Error);
        }
        finally
        {
            SetBusy(false);
        }
    }

    private void FilesButton_Click(object sender, RoutedEventArgs e)
    {
        try
        {
            Process.Start(new ProcessStartInfo("explorer.exe", $"\"{_launchService.Paths.GameDirectory}\"")
            {
                UseShellExecute = true
            });
        }
        catch (Exception exception)
        {
            MessageBox.Show(this, exception.Message, "Could not open the game folder",
                MessageBoxButton.OK, MessageBoxImage.Error);
        }
    }

    private void GameProcess_Exited(object? sender, EventArgs e)
    {
        var code = _gameProcess?.ExitCode ?? 0;
        Dispatcher.Invoke(() => HandleGameExit(code));
    }

    private void HandleGameExit(int exitCode)
    {
        _gameProcess?.Dispose();
        _gameProcess = null;
        SetBusy(false);
        SetPanoramaRunning(true);
        if (exitCode == 0)
            SetStatus("Game closed. Ready when you are.");
        else
            SetStatus($"The game closed with error {exitCode}. Its log is in the game folder, under logs.", error: true);
    }

    // ------------------------------------------------------------------ memory

    private bool _memoryReady;

    private void MemorySlider_ValueChanged(object sender, RoutedPropertyChangedEventArgs<double> e)
    {
        if (!_memoryReady)
            return;
        LauncherSettings.MemoryGb = (int)MemorySlider.Value;
        ShowMemory();
    }

    private void ShowMemory() => MemorySlider.Tag = $"Memory: {(int)MemorySlider.Value} GB";

    // ------------------------------------------------------------------ state

    private void CheckPack()
    {
        VersionText.Text = $"Minecraft {_launchService.Paths.MinecraftVersion} · NeoForge {_launchService.Paths.Platform.NeoForge}";
        try
        {
            _launchService.VerifyPack();
            var mods = Directory.EnumerateFiles(Path.Combine(_launchService.Paths.GameDirectory, "mods"), "*.jar").Count();
            PackText.Text = $"{mods} mods · local pack";
            _readyText = "";
            SetStatus(_readyText);
        }
        catch (Exception exception)
        {
            PackText.Text = "local pack";
            _readyText = "Pack files need attention. Try Repair files.";
            SetStatus(_readyText, error: true);
            StatusText.ToolTip = exception.Message;
        }
    }

    private void SetStatus(string text, bool error = false)
    {
        StatusText.Text = text;
        StatusText.Foreground = (Brush)FindResource(error ? "Danger" : "Ink2");
        StatusText.ToolTip = null;
    }

    private void SetBusy(bool busy)
    {
        _busy = busy;
        ShowProgress(busy);
        UpdateButtons();
    }

    private void UpdateButtons()
    {
        var idle = !_busy && _gameProcess is null;
        PlayButton.IsEnabled = idle;
        RepairButton.IsEnabled = idle;
        MemorySlider.IsEnabled = idle;
        AccountActionButton.IsEnabled = idle;
    }

    private void ShowProgress(bool show)
    {
        ProgressTrack.Visibility = show ? Visibility.Visible : Visibility.Hidden;
        if (show)
            _progressAnimation.Begin(this, true);
        else
            _progressAnimation.Stop(this);
    }

    private Storyboard BuildProgressAnimation()
    {
        var slide = new DoubleAnimation(-72, 400, TimeSpan.FromSeconds(1.3)) { RepeatBehavior = RepeatBehavior.Forever };
        Storyboard.SetTargetName(slide, nameof(ProgressShift));
        Storyboard.SetTargetProperty(slide, new PropertyPath(TranslateTransform.XProperty));
        var storyboard = new Storyboard();
        storyboard.Children.Add(slide);
        return storyboard;
    }
}
