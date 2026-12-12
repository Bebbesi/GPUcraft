using System.Diagnostics;
using System.IO;
using System.Windows;
using System.Windows.Media;
using OalgoCraft.Launcher.Models;
using OalgoCraft.Launcher.Services;

namespace OalgoCraft.Launcher;

public partial class MainWindow : Window
{
    private readonly MicrosoftAuthService _authService = new();
    private readonly MinecraftLaunchService _launchService;
    private LauncherAccount? _account;
    private Process? _gameProcess;
    private bool _busy;

    public MainWindow()
    {
        InitializeComponent();
        _launchService = new MinecraftLaunchService();
        AgeGroups.ItemsSource = AgeJourneyMap.Load(
            Path.Combine(_launchService.Paths.ProjectRoot, "config", "oalgocraft", "ages.json"));
        _account = AccountStore.Load();
        UpdateAccountUi();

        try
        {
            StatusText.Text = _launchService.VerifyPack();
        }
        catch (Exception exception)
        {
            StatusText.Text = "PACK FILES NEED ATTENTION";
            System.Windows.Controls.ToolTipService.SetToolTip(StatusText, exception.Message);
        }
    }

    private void AccountActionButton_Click(object sender, RoutedEventArgs e)
    {
        if (_busy)
            return;

        if (_account is not null)
        {
            var answer = MessageBox.Show(this,
                $"Sign out {_account.Name}? You can sign in with a different account afterward.",
                "Sign out", MessageBoxButton.YesNo, MessageBoxImage.Question);
            if (answer != MessageBoxResult.Yes)
                return;

            AccountStore.SignOut();
            _account = null;
            StatusText.Text = "READY TO BEGIN YOUR JOURNEY";
            UpdateAccountUi();
            return;
        }

        var loginWindow = new LoginMethodWindow { Owner = this };
        if (loginWindow.ShowDialog() == true)
        {
            _account = AccountStore.Load();
            UpdateAccountUi();
            StatusText.Text = "ACCOUNT READY  ·  CLICK PLAY WHEN YOU ARE READY";
        }
    }

    private async void PlayButton_Click(object sender, RoutedEventArgs e)
    {
        if (_account is null || _busy)
            return;

        SetBusy(true);
        try
        {
            GameSession session;
            if (_account.Mode == AccountMode.Microsoft)
            {
                StatusText.Text = "REFRESHING MICROSOFT SIGN-IN...";
                var refreshed = await _authService.RefreshAccountAsync(_account, CancellationToken.None);
                _account = AccountStore.SaveMicrosoft(refreshed.Name, refreshed.Uuid, refreshed.RefreshToken);
                session = refreshed.Session;
                UpdateAccountUi();
            }
            else
            {
                session = new GameSession(_account.Name, _account.Uuid, "0", "legacy", "");
            }

            StatusText.Text = "STARTING OALGOCRAFT...";
            _gameProcess = await Task.Run(() => _launchService.StartGame(session));
            _gameProcess.Exited += GameProcess_Exited;
            if (_gameProcess.HasExited)
            {
                HandleGameExit(_gameProcess.ExitCode);
                return;
            }

            StatusText.Text = "OALGOCRAFT IS RUNNING  ·  HAVE A GOOD JOURNEY";
        }
        catch (Exception exception)
        {
            StatusText.Text = "COULD NOT START THE GAME";
            MessageBox.Show(this,
                $"The game could not start.\n\n{exception.Message}\n\nIf the game closed during startup, see _client\\game\\logs\\oalgocraft-launcher.log.",
                "OalgoCraft Launcher", MessageBoxButton.OK, MessageBoxImage.Error);
            SetBusy(false);
        }
    }

    private async void RepairButton_Click(object sender, RoutedEventArgs e)
    {
        if (_busy)
            return;

        SetBusy(true);
        StatusText.Text = "CHECKING LOCAL PACK FILES...";
        try
        {
            var copied = await _launchService.RepairPackAsync();
            var result = _launchService.VerifyPack();
            StatusText.Text = result;
            MessageBox.Show(this,
                copied == 0
                    ? "The installed client and local modpack files are ready. No files needed repair."
                    : $"Restored {copied} missing or mismatched pack file(s). The local client is ready.",
                "OalgoCraft files", MessageBoxButton.OK, MessageBoxImage.Information);
        }
        catch (Exception exception)
        {
            StatusText.Text = "PACK FILES NEED ATTENTION";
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
            MessageBox.Show(this, exception.Message, "Could not open game files",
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
        if (exitCode == 0)
        {
            StatusText.Text = "GAME CLOSED  ·  READY WHEN YOU ARE";
            return;
        }

        StatusText.Text = $"GAME CLOSED WITH ERROR {exitCode}  ·  CHECK THE GAME LOG";
    }

    private void SetBusy(bool busy)
    {
        _busy = busy;
        PlayButton.IsEnabled = !busy && _account is not null && _gameProcess is null;
        AccountActionButton.IsEnabled = !busy && _gameProcess is null;
        foreach (var button in FindVisualChildren<System.Windows.Controls.Button>(this))
        {
            if (button != PlayButton && button != AccountActionButton)
                button.IsEnabled = !busy && _gameProcess is null;
        }
    }

    private void UpdateAccountUi()
    {
        if (_account is null)
        {
            AccountStatusText.Text = "NOT LOGGED IN";
            AccountNameText.Text = "Choose a login method";
            AccountAvatarText.Text = "OC";
            AccountActionButton.Content = "LOG IN";
            AccountActionButton.Foreground = (Brush)FindResource("GoldLight");
        }
        else
        {
            AccountStatusText.Text = _account.Mode == AccountMode.Microsoft ? "MICROSOFT ACCOUNT" : "OFFLINE ACCOUNT";
            AccountNameText.Text = _account.Name;
            AccountAvatarText.Text = _account.Name[..1].ToUpperInvariant();
            AccountActionButton.Content = "SIGN OUT";
            AccountActionButton.Foreground = (Brush)FindResource("Danger");
        }

        PlayButton.IsEnabled = !_busy && _account is not null && _gameProcess is null;
    }

    private static IEnumerable<T> FindVisualChildren<T>(DependencyObject parent) where T : DependencyObject
    {
        for (var index = 0; index < VisualTreeHelper.GetChildrenCount(parent); index++)
        {
            var child = VisualTreeHelper.GetChild(parent, index);
            if (child is T typedChild)
                yield return typedChild;
            foreach (var descendant in FindVisualChildren<T>(child))
                yield return descendant;
        }
    }
}
