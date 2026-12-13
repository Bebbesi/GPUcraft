using System.Text.RegularExpressions;
using System.Windows;
using System.Windows.Input;
using System.Windows.Media;
using OalgoCraft.Launcher.Services;

namespace OalgoCraft.Launcher;

public partial class OfflineLoginWindow : Window
{
    private static readonly Regex UsernamePattern = new("^[A-Za-z0-9_]{3,16}$", RegexOptions.Compiled);

    public OfflineLoginWindow()
    {
        InitializeComponent();
        Loaded += (_, _) => UsernameTextBox.Focus();
        UsernameTextBox.TextChanged += (_, _) => ShowHint(error: false);
    }

    private void ContinueButton_Click(object sender, RoutedEventArgs e)
    {
        var username = UsernameTextBox.Text.Trim();
        if (!UsernamePattern.IsMatch(username))
        {
            ShowHint(error: true);
            UsernameTextBox.Focus();
            return;
        }

        AccountStore.SaveOffline(username);
        DialogResult = true;
    }

    private void ShowHint(bool error)
    {
        ErrorText.Text = error
            ? "Use 3 to 16 letters, numbers or underscores, with no spaces."
            : "3 to 16 letters, numbers or underscores.";
        ErrorText.Foreground = (Brush)FindResource(error ? "Danger" : "Muted");
        NameFrame.BorderBrush = (Brush)FindResource(error ? "Danger" : "Edge");
    }

    private void CancelButton_Click(object sender, RoutedEventArgs e) => Close();

    private void Window_MouseLeftButtonDown(object sender, MouseButtonEventArgs e)
    {
        if (e.OriginalSource is not System.Windows.Controls.TextBox)
            DragMove();
    }
}
