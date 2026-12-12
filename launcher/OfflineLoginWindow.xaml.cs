using System.Text.RegularExpressions;
using System.Windows;
using OalgoCraft.Launcher.Services;

namespace OalgoCraft.Launcher;

public partial class OfflineLoginWindow : Window
{
    private static readonly Regex UsernamePattern = new("^[A-Za-z0-9_]{3,16}$", RegexOptions.Compiled);

    public OfflineLoginWindow()
    {
        InitializeComponent();
        Loaded += (_, _) => UsernameTextBox.Focus();
        UsernameTextBox.KeyDown += (_, args) =>
        {
            if (args.Key == System.Windows.Input.Key.Enter)
                ContinueButton_Click(this, new RoutedEventArgs());
        };
    }

    private void ContinueButton_Click(object sender, RoutedEventArgs e)
    {
        var username = UsernameTextBox.Text.Trim();
        if (!UsernamePattern.IsMatch(username))
        {
            ErrorText.Text = "Use 3–16 letters, numbers, or underscores.";
            ErrorText.Foreground = (System.Windows.Media.Brush)FindResource("Danger");
            return;
        }

        AccountStore.SaveOffline(username);
        DialogResult = true;
    }

    private void CancelButton_Click(object sender, RoutedEventArgs e) => Close();
}
