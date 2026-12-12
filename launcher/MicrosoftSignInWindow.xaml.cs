using System.Diagnostics;
using System.Windows;
using OalgoCraft.Launcher.Services;

namespace OalgoCraft.Launcher;

public partial class MicrosoftSignInWindow : Window
{
    private readonly MicrosoftAuthService _authService = new();
    private readonly CancellationTokenSource _cancellation = new();
    private string? _verificationUri;
    private bool _closing;

    public MicrosoftSignInWindow()
    {
        InitializeComponent();
        Closed += (_, _) =>
        {
            _closing = true;
            _cancellation.Cancel();
            _cancellation.Dispose();
        };
    }

    private async void Window_Loaded(object sender, RoutedEventArgs e)
    {
        try
        {
            var deviceCode = await _authService.BeginDeviceCodeAsync(_cancellation.Token);
            if (_closing)
                return;

            _verificationUri = deviceCode.VerificationUri;
            UserCodeText.Text = deviceCode.UserCode;
            CodePanel.Visibility = Visibility.Visible;
            DetailText.Text = "Waiting for Microsoft to confirm the sign-in...";
            OpenMicrosoftPage();

            var token = await _authService.WaitForMicrosoftTokenAsync(deviceCode, _cancellation.Token);
            if (_closing)
                return;

            StatusText.Text = "Checking your Minecraft Java Edition profile...";
            var authenticated = await _authService.FinishSignInAsync(token, _cancellation.Token);
            if (_closing)
                return;

            AccountStore.SaveMicrosoft(authenticated.Name, authenticated.Uuid, authenticated.RefreshToken);
            DialogResult = true;
        }
        catch (OperationCanceledException)
        {
            // The user closed the sign-in window.
        }
        catch (Exception exception)
        {
            if (_closing)
                return;
            StatusText.Text = "SIGN-IN COULD NOT BE COMPLETED";
            DetailText.Text = exception.Message;
            DetailText.Foreground = (System.Windows.Media.Brush)FindResource("Danger");
        }
    }

    private void OpenBrowserButton_Click(object sender, RoutedEventArgs e) => OpenMicrosoftPage();

    private void OpenMicrosoftPage()
    {
        try
        {
            var target = _verificationUri ?? "https://microsoft.com/link";
            if (!Uri.TryCreate(target, UriKind.Absolute, out var uri) || uri.Scheme != Uri.UriSchemeHttps)
                uri = new Uri("https://microsoft.com/link");
            Process.Start(new ProcessStartInfo(uri.AbsoluteUri) { UseShellExecute = true });
        }
        catch (Exception exception)
        {
            StatusText.Text = "OPEN THE LINK MANUALLY";
            DetailText.Text = $"Go to https://microsoft.com/link and enter the code shown above. {exception.Message}";
        }
    }

    private void CopyCodeButton_Click(object sender, RoutedEventArgs e)
    {
        try
        {
            Clipboard.SetText(UserCodeText.Text);
            StatusText.Text = "CODE COPIED  ·  COMPLETE SIGN-IN IN YOUR BROWSER";
        }
        catch
        {
            StatusText.Text = "ENTER THE CODE IN YOUR BROWSER";
        }
    }

    private void CancelButton_Click(object sender, RoutedEventArgs e)
    {
        _cancellation.Cancel();
        Close();
    }
}
