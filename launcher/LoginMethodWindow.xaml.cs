using System.Windows;

namespace OalgoCraft.Launcher;

public partial class LoginMethodWindow : Window
{
    public LoginMethodWindow()
    {
        InitializeComponent();
    }

    private void MicrosoftButton_Click(object sender, RoutedEventArgs e)
    {
        var signIn = new MicrosoftSignInWindow { Owner = this };
        if (signIn.ShowDialog() == true)
            DialogResult = true;
    }

    private void OfflineButton_Click(object sender, RoutedEventArgs e)
    {
        var offline = new OfflineLoginWindow { Owner = this };
        if (offline.ShowDialog() == true)
            DialogResult = true;
    }

    private void CancelButton_Click(object sender, RoutedEventArgs e) => Close();
}
