using System.Collections.Concurrent;
using System.Diagnostics;
using System.Text;
using System.Drawing.Drawing2D;
using NeoForgeServerManager.Services;

namespace NeoForgeServerManager;

public sealed class MainForm : Form
{
    private static readonly Color Canvas = Color.FromArgb(10, 15, 25);
    private static readonly Color Sidebar = Color.FromArgb(13, 20, 33);
    private static readonly Color Surface = Color.FromArgb(19, 28, 44);
    private static readonly Color SurfaceRaised = Color.FromArgb(25, 36, 55);
    private static readonly Color Border = Color.FromArgb(39, 53, 75);
    private static readonly Color PrimaryText = Color.FromArgb(235, 241, 250);
    private static readonly Color MutedText = Color.FromArgb(145, 161, 185);
    private static readonly Color Accent = Color.FromArgb(91, 166, 255);
    private static readonly Color Good = Color.FromArgb(58, 211, 158);
    private static readonly Color Warning = Color.FromArgb(246, 184, 75);
    private static readonly Color Danger = Color.FromArgb(240, 104, 119);

    private readonly AppSettings _settings = SettingsStore.Load();
    private readonly NeoForgeService _neoForge = new();
    private readonly WgAccelInstaller _wgAccelInstaller = new();
    private readonly ServerProcessService _server = new();
    private readonly HostMonitorService _hostMonitor = new();
    private readonly ServerResourceSampler _serverSampler = new();
    private readonly System.Windows.Forms.Timer _timer = new() { Interval = 1800 };
    private readonly Queue<string> _logLines = new();
    // OalgoCraft: console lines are queued from any thread and flushed to the UI in batches. GPUcraft appended each line
    // with its own BeginInvoke + RichTextBox.AppendText; with ~400 mods the server prints thousands of lines at start
    // and the console (and the Online/Offline state) fell minutes behind the server.
    private readonly ConcurrentQueue<string> _pendingLog = new();
    private readonly System.Windows.Forms.Timer _logTimer = new() { Interval = 250 };
    private const int ConsoleLines = 700;
    private readonly Button[] _navigationButtons = new Button[4];
    private Panel _pageHost = null!;
    private Label _headerState = null!;
    private Label _sidebarGpu = null!;
    private Label _installStatus = null!;
    private Label _eulaStatus = null!;
    private TextBox _serverPathBox = null!;
    private ComboBox _versionBox = null!;
    private CheckBox? _gitPullCheck;
    private bool _packOperationInProgress;
    private Button _installButton = null!;
    private CheckBox _eulaCheck = null!;
    private Button _acceptEulaButton = null!;
    private Button _prepareEulaButton = null!;
    private Button _startButton = null!;
    private Button _stopButton = null!;
    private Button _restartButton = null!;
    private Button _forceStopButton = null!;
    private Button? _dashStartButton;
    private Button? _dashStopButton;
    private Button? _dashRestartButton;
    private TextBox _javaPathBox = null!;
    private NumericUpDown _heapBox = null!;
    private ListBox _modsList = null!;
    private ComboBox _worldList = null!;
    private TextBox _worldNameBox = null!;
    private RichTextBox? _consoleBox;
    private TextBox? _commandBox;
    private Label? _dashState;
    private Label? _dashPlayers;
    private Label? _dashTps;
    private Label? _dashMspt;
    private Label? _dashCpu;
    private Label? _dashRam;
    private Label? _dashServerCpu;
    private Label? _dashServerRam;
    private Label? _dashGpu;
    private Label? _dashGpuTemp;
    private Label? _dashGpuClock;
    private Label? _dashGpuMemory;
    private Label? _dashGpuPower;
    private Label? _dashGpuDriver;
    private Label? _dashComputeCapability;
    private Label? _hardwareSummary;
    private Label? _cudaStatus;
    private Label? _cudaServerStatus;
    private Label? _cudaToolkitStatus;
    private Button? _installWgaButton;
    private Button? _applyAccelerationModeButton;
    private ComboBox? _accelerationModeBox;
    private Label? _cudaTestResult;
    private bool _pollInProgress;
    private bool _worldgenOperationInProgress;
    private bool _restartAfterExit;
    private bool _closeAfterStop;
    private DateTime _serverStartedAt;
    private DateTime _lastStatusQuery = DateTime.MinValue;
    private int _heapGigabytes;

    public MainForm()
    {
        Text = "OalgoCraft Server";
        MinimumSize = new Size(1080, 720);
        Size = new Size(1420, 920);
        StartPosition = FormStartPosition.CenterScreen;
        BackColor = Canvas;
        ForeColor = PrimaryText;
        Font = new Font("Segoe UI", 10f, FontStyle.Regular, GraphicsUnit.Point);
        FormBorderStyle = FormBorderStyle.Sizable;
        _server.OutputReceived += AppendLog;
        _server.RunningChanged += OnRunningChanged;
        BuildShell();
        SelectPage(0);
        UpdateServerState();
        _timer.Tick += async (_, _) => await RefreshTelemetryAsync();
        _timer.Start();
        _logTimer.Tick += (_, _) => FlushLog();
        _logTimer.Start();
        FormClosing += MainForm_FormClosing;
    }

    private void BuildShell()
    {
        var root = new TableLayoutPanel { Dock = DockStyle.Fill, ColumnCount = 2, RowCount = 1, BackColor = Canvas, Margin = Padding.Empty };
        root.ColumnStyles.Add(new ColumnStyle(SizeType.Absolute, 238));
        root.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 100));
        Controls.Add(root);

        var side = new Panel { Dock = DockStyle.Fill, BackColor = Sidebar, Padding = new Padding(18, 22, 16, 16) };
        root.Controls.Add(side, 0, 0);
        var brand = MakeLabel("OALGOCRAFT", 18, FontStyle.Bold, PrimaryText);
        brand.Location = new Point(14, 14);
        side.Controls.Add(brand);
        var subBrand = MakeLabel("SERVER  ·  BASED ON GPUCRAFT", 8.5f, FontStyle.Bold, MutedText);
        subBrand.Location = new Point(16, 45);
        side.Controls.Add(subBrand);
        var line = new Panel { BackColor = Border, Location = new Point(14, 78), Size = new Size(185, 1) };
        side.Controls.Add(line);

        var navNames = new[] { "Overview", "Server", "Mods & worlds", "Settings" };
        var navY = 103;
        for (var i = 0; i < navNames.Length; i++)
        {
            var index = i;
            var button = MakeNavButton(navNames[i]);
            button.Location = new Point(4, navY + i * 50);
            button.Click += (_, _) => SelectPage(index);
            _navigationButtons[i] = button;
            side.Controls.Add(button);
        }

        var gpuCard = new Panel { BackColor = Surface, Size = new Size(194, 118), Anchor = AnchorStyles.Left | AnchorStyles.Right | AnchorStyles.Bottom };
        gpuCard.Location = new Point(5, Math.Max(420, ClientSize.Height - 163));
        gpuCard.Paint += DrawCardBorder;
        side.Controls.Add(gpuCard);
        var gpuTitle = MakeLabel("NVIDIA STATUS", 8.5f, FontStyle.Bold, MutedText);
        gpuTitle.Location = new Point(14, 12);
        gpuCard.Controls.Add(gpuTitle);
        _sidebarGpu = MakeLabel("Checking driver…", 9.5f, FontStyle.Regular, PrimaryText);
        _sidebarGpu.Location = new Point(14, 38);
        _sidebarGpu.Size = new Size(166, 56);
        _sidebarGpu.AutoEllipsis = true;
        gpuCard.Controls.Add(_sidebarGpu);
        side.Resize += (_, _) => gpuCard.Top = side.ClientSize.Height - gpuCard.Height - 12;

        var main = new TableLayoutPanel { Dock = DockStyle.Fill, ColumnCount = 1, RowCount = 2, BackColor = Canvas, Margin = Padding.Empty };
        main.RowStyles.Add(new RowStyle(SizeType.Absolute, 84));
        main.RowStyles.Add(new RowStyle(SizeType.Percent, 100));
        root.Controls.Add(main, 1, 0);

        var header = new Panel { Dock = DockStyle.Fill, BackColor = Canvas, Padding = new Padding(28, 14, 28, 12) };
        header.Paint += (_, e) => { using var pen = new Pen(Border); e.Graphics.DrawLine(pen, 0, header.Height - 1, header.Width, header.Height - 1); };
        main.Controls.Add(header, 0, 0);
        var headline = MakeLabel("Your OalgoCraft server", 15, FontStyle.Bold, PrimaryText);
        headline.Location = new Point(28, 17);
        header.Controls.Add(headline);
        var serverFolder = MakeLabel($"Minecraft {PackPlatform.Minecraft}  ·  NeoForge {PackPlatform.NeoForge}  ·  OalgoCraft pack", 9.5f, FontStyle.Regular, MutedText);
        serverFolder.Location = new Point(30, 45);
        header.Controls.Add(serverFolder);
        _headerState = MakeLabel("●  SERVER OFFLINE", 9, FontStyle.Bold, MutedText);
        _headerState.AutoSize = true;
        _headerState.Anchor = AnchorStyles.Top | AnchorStyles.Right;
        _headerState.Location = new Point(Math.Max(300, header.ClientSize.Width - 250), 29);
        header.Controls.Add(_headerState);
        header.Resize += (_, _) => _headerState.Left = Math.Max(300, header.ClientSize.Width - _headerState.Width - 30);

        _pageHost = new Panel { Dock = DockStyle.Fill, BackColor = Canvas, Padding = new Padding(0) };
        main.Controls.Add(_pageHost, 0, 1);
    }

    private void SelectPage(int index)
    {
        SaveCurrentSettings();
        for (var i = 0; i < _navigationButtons.Length; i++)
        {
            if (_navigationButtons[i] is { } button)
            {
                button.BackColor = i == index ? SurfaceRaised : Sidebar;
                button.ForeColor = i == index ? PrimaryText : MutedText;
            }
        }
        switch (index)
        {
            case 0: BuildDashboardPage(); break;
            case 1: BuildServerPage(); break;
            case 2: BuildModsPage(); break;
            case 3: BuildSettingsPage(); break;
        }
    }

    private FlowLayoutPanel BeginPage(string title, string subtitle)
    {
        _pageHost.Controls.Clear();
        _serverPathBox = null!; _versionBox = null!; _installButton = null!; _installStatus = null!; _gitPullCheck = null;
        _eulaStatus = null!; _eulaCheck = null!; _acceptEulaButton = null!; _prepareEulaButton = null!;
        _startButton = null!; _stopButton = null!; _restartButton = null!; _forceStopButton = null!;
        _javaPathBox = null!; _heapBox = null!; _modsList = null!; _worldList = null!; _worldNameBox = null!;
        _dashState = null; _dashPlayers = null; _dashTps = null; _dashMspt = null;
        _dashCpu = null; _dashRam = null; _dashServerCpu = null; _dashServerRam = null;
        _dashGpu = null; _dashGpuTemp = null; _dashGpuClock = null; _dashGpuMemory = null;
        _dashGpuPower = null; _dashGpuDriver = null; _dashComputeCapability = null;
        _hardwareSummary = null;
        _dashStartButton = null; _dashStopButton = null; _dashRestartButton = null;
        _cudaStatus = null; _cudaTestResult = null;
        _cudaServerStatus = null;
        _cudaToolkitStatus = null; _installWgaButton = null; _applyAccelerationModeButton = null; _accelerationModeBox = null;
        _consoleBox = null;
        _commandBox = null;
        var page = new Panel { Dock = DockStyle.Fill, BackColor = Canvas };
        _pageHost.Controls.Add(page);
        var header = new Panel { Dock = DockStyle.Top, Height = 88, BackColor = Canvas, Padding = new Padding(28, 17, 28, 8) };
        page.Controls.Add(header);
        var heading = MakeLabel(title, 22, FontStyle.Bold, PrimaryText);
        heading.Location = new Point(28, 9);
        header.Controls.Add(heading);
        var hint = MakeLabel(subtitle, 9.5f, FontStyle.Regular, MutedText);
        hint.Location = new Point(30, 45);
        header.Controls.Add(hint);
        var scroll = new Panel { Dock = DockStyle.Fill, AutoScroll = true, BackColor = Canvas, Padding = new Padding(28, 4, 28, 24) };
        page.Controls.Add(scroll);
        scroll.BringToFront();
        header.BringToFront();
        var flow = new FlowLayoutPanel
        {
            FlowDirection = FlowDirection.TopDown,
            WrapContents = false,
            AutoSize = true,
            AutoSizeMode = AutoSizeMode.GrowAndShrink,
            BackColor = Canvas,
            Margin = Padding.Empty,
            Padding = Padding.Empty,
            Location = new Point(0, 0),
            Anchor = AnchorStyles.Top | AnchorStyles.Left | AnchorStyles.Right
        };
        scroll.Controls.Add(flow);
        void SetFlowWidth()
        {
            flow.Width = Math.Max(500, scroll.ClientSize.Width - 4);
            foreach (Control control in flow.Controls) control.Width = flow.ClientSize.Width - 22;
        }
        scroll.Resize += (_, _) => SetFlowWidth();
        flow.SizeChanged += (_, _) => SetFlowWidth();
        SetFlowWidth();
        return flow;
    }

    private (Panel Card, FlowLayoutPanel Body) AddCard(FlowLayoutPanel stack, string title, string description, int height)
    {
        var card = new Panel { BackColor = Surface, Height = height, Width = Math.Max(560, stack.ClientSize.Width - 22), Margin = new Padding(0, 0, 0, 14), Padding = Padding.Empty };
        card.Paint += DrawCardBorder;
        var titleLabel = MakeLabel(title, 11, FontStyle.Bold, PrimaryText);
        titleLabel.Location = new Point(18, 13);
        card.Controls.Add(titleLabel);
        var descriptionLabel = MakeLabel(description, 8.5f, FontStyle.Regular, MutedText);
        descriptionLabel.Location = new Point(19, 34);
        card.Controls.Add(descriptionLabel);
        var body = new FlowLayoutPanel
        {
            Location = new Point(18, 57),
            Width = card.ClientSize.Width - 36,
            Height = height - 68,
            Anchor = AnchorStyles.Top | AnchorStyles.Left | AnchorStyles.Right | AnchorStyles.Bottom,
            FlowDirection = FlowDirection.TopDown,
            WrapContents = false,
            AutoScroll = false,
            BackColor = Surface,
            Margin = Padding.Empty,
            Padding = Padding.Empty
        };
        card.Controls.Add(body);
        card.SizeChanged += (_, _) =>
        {
            body.Width = card.ClientSize.Width - 36;
            foreach (Control child in body.Controls) child.Width = body.ClientSize.Width;
        };
        stack.Controls.Add(card);
        return (card, body);
    }

    private void BuildDashboardPage()
    {
        var stack = BeginPage("Overview", "Server activity, system resources, and NVIDIA GPU readiness at a glance.");
        var (_, controls) = AddCard(stack, "Server controls", "Start, stop, or restart the selected server.", 112);
        _dashStartButton = MakeActionButton("Start server", Good, StartServerAsync);
        _dashStopButton = MakeActionButton("Stop", SurfaceRaised, StopServer);
        _dashRestartButton = MakeActionButton("Restart", SurfaceRaised, RestartServer);
        AddActionButtons(controls, _dashStartButton, _dashStopButton, _dashRestartButton);
        var (_, serverMetrics) = AddCard(stack, "Server metrics", "Player count comes from the Minecraft status protocol. TPS, MSPT, loaded chunks, and entity counts need a server-side metrics integration.", 164);
        var metricRow = new FlowLayoutPanel { Width = 900, Height = 75, FlowDirection = FlowDirection.LeftToRight, WrapContents = true, BackColor = Surface, Margin = Padding.Empty };
        _dashState = AddMetric(metricRow, "SERVER", "Offline");
        _dashPlayers = AddMetric(metricRow, "PLAYERS", "—");
        _dashTps = AddMetric(metricRow, "TPS", "Not reported");
        _dashMspt = AddMetric(metricRow, "MSPT", "Not reported");
        serverMetrics.Controls.Add(metricRow);

        var (_, resources) = AddCard(stack, "Hardware", "GPU values are host-wide, not attributed to Minecraft. CPU temperature and network rates are unavailable in this build.", 312);
        _hardwareSummary = MakeLabel("Detecting CPU and GPU…", 8.5f, FontStyle.Regular, MutedText);
        _hardwareSummary.AutoSize = true;
        resources.Controls.Add(_hardwareSummary);
        var hardwareGrid = new TableLayoutPanel { Width = 930, Height = 220, ColumnCount = 4, RowCount = 3, BackColor = Surface, Margin = Padding.Empty };
        for (var i = 0; i < 4; i++) hardwareGrid.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 25));
        for (var i = 0; i < 3; i++) hardwareGrid.RowStyles.Add(new RowStyle(SizeType.Percent, 33.333f));
        _dashCpu = AddMetricTile(hardwareGrid, 0, 0, "HOST CPU", "—");
        _dashRam = AddMetricTile(hardwareGrid, 1, 0, "HOST RAM", "—");
        _dashServerCpu = AddMetricTile(hardwareGrid, 2, 0, "SERVER CPU · HOST %", "—");
        _dashServerRam = AddMetricTile(hardwareGrid, 3, 0, "SERVER RAM", "—");
        _dashGpu = AddMetricTile(hardwareGrid, 0, 1, "GPU UTILIZATION", "—");
        _dashGpuTemp = AddMetricTile(hardwareGrid, 1, 1, "GPU TEMPERATURE", "—");
        _dashGpuClock = AddMetricTile(hardwareGrid, 2, 1, "GPU CLOCK", "—");
        _dashGpuMemory = AddMetricTile(hardwareGrid, 3, 1, "GPU MEMORY", "—");
        _dashGpuPower = AddMetricTile(hardwareGrid, 0, 2, "GPU POWER", "—");
        _dashGpuDriver = AddMetricTile(hardwareGrid, 1, 2, "NVIDIA DRIVER", "—");
        _dashComputeCapability = AddMetricTile(hardwareGrid, 2, 2, "COMPUTE CAPABILITY", "—");
        AddMetricTile(hardwareGrid, 3, 2, "CPU TEMPERATURE", "Unavailable");
        resources.Controls.Add(hardwareGrid);

        var (_, cuda) = AddCard(stack, "NVIDIA GPU", "The diagnostic kernel is separate from Minecraft. CUDA is preferred when its compiler runtime is installed; NVIDIA OpenCL can run through the graphics driver. GPU use by Minecraft is confirmed from WGAccel logs.", 184);
        _cudaStatus = MakeLabel("Checking NVIDIA GPU backends…", 9.5f, FontStyle.Regular, PrimaryText);
        _cudaStatus.AutoSize = true;
        _cudaStatus.MaximumSize = new Size(850, 0);
        cuda.Controls.Add(_cudaStatus);
        _cudaServerStatus = MakeLabel("Checking the latest server-side world-generation log…", 9, FontStyle.Regular, MutedText);
        _cudaServerStatus.AutoSize = true;
        _cudaServerStatus.MaximumSize = new Size(850, 0);
        cuda.Controls.Add(_cudaServerStatus);
        var cudaActions = new FlowLayoutPanel { Width = 900, Height = 42, FlowDirection = FlowDirection.LeftToRight, WrapContents = false, Margin = new Padding(0, 8, 0, 0), BackColor = Surface };
        var smoke = MakeButton("Run GPU backend smoke test", Accent);
        smoke.Click += async (_, _) => await RunGpuBackendSmokeTestAsync();
        _cudaTestResult = MakeLabel("No test run yet.", 9, FontStyle.Regular, MutedText);
        _cudaTestResult.AutoSize = true;
        _cudaTestResult.Padding = new Padding(8, 11, 0, 0);
        cudaActions.Controls.Add(smoke);
        cudaActions.Controls.Add(_cudaTestResult);
        cuda.Controls.Add(cudaActions);

        var (_, activity) = AddCard(stack, "Recent server output", "The last server console messages are kept here while the manager is open.", 190);
        var log = MakeLogBox(108);
        activity.Controls.Add(log);
        _consoleBox = log;
        RenderLog();
        _ = RefreshTelemetryAsync();
    }

    private void BuildServerPage()
    {
        var stack = BeginPage("Server", "Install or update OalgoCraft, review the EULA, and manage the server process.");
        var (_, install) = AddCard(stack, "OalgoCraft installation", "Installs NeoForge, the pack's server-side mods, oalgocraft-core and the pack's configs from this clone. The world, server.properties and your own mods are never touched.", 232);
        _serverPathBox = MakeTextBox(_settings.ServerDirectory);
        var browse = MakeButton("Browse…", SurfaceRaised);
        browse.Click += (_, _) => BrowseServerDirectory();
        AddFieldRow(install, "Server folder", _serverPathBox, browse);
        // OalgoCraft: the NeoForge build is pinned by the pack (scripts/modlist.lock.json), so there is no version picker.
        var installRow = MakeButton("Install / update OalgoCraft", Accent);
        _installButton = installRow;
        installRow.Click += async (_, _) => await InstallOalgoCraftAsync();
        _gitPullCheck = new CheckBox { Text = "Get the latest pack from GitHub first (git pull)", AutoSize = true, ForeColor = PrimaryText, BackColor = Surface, Font = new Font("Segoe UI", 9f), Margin = new Padding(10, 10, 0, 0) };
        var installActions = new FlowLayoutPanel { Width = 900, Height = 42, FlowDirection = FlowDirection.LeftToRight, WrapContents = false, BackColor = Surface, Margin = new Padding(0, 4, 0, 4) };
        installActions.Controls.Add(installRow);
        installActions.Controls.Add(_gitPullCheck);
        install.Controls.Add(installActions);
        _installStatus = MakeLabel("A NeoForge server has not been detected in this folder.", 9, FontStyle.Regular, MutedText);
        _installStatus.AutoSize = true;
        install.Controls.Add(_installStatus);

        var (_, eula) = AddCard(stack, "Minecraft EULA", "Starting a Minecraft server requires the owner to review and accept the EULA.", 220);
        var link = new LinkLabel { Text = "Open the official Minecraft EULA", LinkColor = Accent, ActiveLinkColor = Accent, AutoSize = true, Font = new Font("Segoe UI", 9f), BackColor = Surface, Margin = new Padding(0, 3, 0, 8) };
        link.LinkClicked += (_, _) => OpenUrl("https://www.minecraft.net/en-us/eula");
        eula.Controls.Add(link);
        _prepareEulaButton = MakeButton("Prepare eula.txt (still false)", SurfaceRaised);
        _prepareEulaButton.Click += (_, _) => PrepareEula();
        eula.Controls.Add(_prepareEulaButton);
        _eulaCheck = new CheckBox { Text = "I have reviewed and accept the Minecraft EULA for this server.", AutoSize = true, ForeColor = PrimaryText, BackColor = Surface, Font = new Font("Segoe UI", 9f), Margin = new Padding(0, 3, 10, 6) };
        eula.Controls.Add(_eulaCheck);
        _acceptEulaButton = MakeButton("Record my acceptance", SurfaceRaised);
        _acceptEulaButton.Click += (_, _) => AcceptEula();
        eula.Controls.Add(_acceptEulaButton);
        _eulaStatus = MakeLabel("EULA status: not accepted.", 9, FontStyle.Regular, Warning);
        _eulaStatus.AutoSize = true;
        eula.Controls.Add(_eulaStatus);

        var (_, processCard) = AddCard(stack, "Process controls", "The manager sends a normal stop command first. Force stop is available only after the graceful stop period.", 125);
        _startButton = MakeActionButton("Start server", Good, StartServerAsync);
        _stopButton = MakeActionButton("Graceful stop", SurfaceRaised, StopServer);
        _restartButton = MakeActionButton("Restart", SurfaceRaised, RestartServer);
        _forceStopButton = MakeButton("Force stop…", Danger);
        _forceStopButton.Visible = false;
        _forceStopButton.Click += (_, _) => ForceStopServer();
        AddActionButtons(processCard, _startButton, _stopButton, _restartButton, _forceStopButton);

        var (_, consoleCard) = AddCard(stack, "Server console", "Commands are sent to the running server process. Output is local to this manager.", 365);
        _consoleBox = MakeLogBox(240);
        consoleCard.Controls.Add(_consoleBox);
        var commandRow = new FlowLayoutPanel { Width = 900, Height = 38, FlowDirection = FlowDirection.LeftToRight, WrapContents = false, Margin = new Padding(0, 7, 0, 0), BackColor = Surface };
        _commandBox = MakeTextBox("");
        _commandBox.Width = 680;
        _commandBox.PlaceholderText = "Enter a server command";
        _commandBox.KeyDown += (_, e) => { if (e.KeyCode == Keys.Enter) { e.SuppressKeyPress = true; SendCommand(); } };
        var send = MakeButton("Send", Accent);
        send.Click += (_, _) => SendCommand();
        commandRow.Controls.Add(_commandBox);
        commandRow.Controls.Add(send);
        consoleCard.Controls.Add(commandRow);
        RenderLog();
        UpdateServerState();
    }

    private void BuildModsPage()
    {
        var stack = BeginPage("Mods & worlds", "Manage server-side mod files, select the active world, and create safe backups.");
        var (_, mods) = AddCard(stack, "Server mods", $"Add .jar files from trusted sources. Confirm each mod supports Minecraft {PackPlatform.Minecraft} and NeoForge.", 320);
        _modsList = new ListBox { Width = 900, Height = 205, BackColor = SurfaceRaised, ForeColor = PrimaryText, BorderStyle = BorderStyle.FixedSingle, Font = new Font("Segoe UI", 9f), IntegralHeight = false };
        mods.Controls.Add(_modsList);
        var modButtons = new FlowLayoutPanel { Width = 900, Height = 40, FlowDirection = FlowDirection.LeftToRight, WrapContents = false, Margin = new Padding(0, 6, 0, 0), BackColor = Surface };
        var add = MakeButton("Add mod files…", Accent);
        add.Click += (_, _) => AddMods();
        var remove = MakeButton("Remove selected…", SurfaceRaised);
        remove.Click += (_, _) => RemoveSelectedMod();
        var refresh = MakeButton("Refresh", SurfaceRaised);
        refresh.Click += (_, _) => RefreshMods();
        modButtons.Controls.Add(add); modButtons.Controls.Add(remove); modButtons.Controls.Add(refresh);
        mods.Controls.Add(modButtons);
        RefreshMods();

        var (_, world) = AddCard(stack, "World selection", "Changing the level name changes which world the server opens on its next start.", 152);
        var fields = new FlowLayoutPanel { Width = 900, Height = 38, FlowDirection = FlowDirection.LeftToRight, WrapContents = false, BackColor = Surface };
        _worldList = new ComboBox { DropDownStyle = ComboBoxStyle.DropDownList, Width = 280, BackColor = SurfaceRaised, ForeColor = PrimaryText, FlatStyle = FlatStyle.Flat };
        _worldList.SelectedIndexChanged += (_, _) => { if (_worldList.SelectedItem is string name) _worldNameBox.Text = name; };
        _worldNameBox = MakeTextBox("");
        _worldNameBox.Width = 250;
        var saveWorld = MakeButton("Set active world", Accent);
        saveWorld.Click += (_, _) => SaveWorldName();
        var refreshWorlds = MakeButton("Refresh worlds", SurfaceRaised);
        refreshWorlds.Click += (_, _) => RefreshWorlds();
        fields.Controls.Add(_worldList); fields.Controls.Add(_worldNameBox); fields.Controls.Add(saveWorld); fields.Controls.Add(refreshWorlds);
        world.Controls.Add(fields);
        RefreshWorlds();

        var (_, backups) = AddCard(stack, "Backup and restore", "Backups include the complete server folder except previous backups. Stop the server before backing up or restoring.", 145);
        var backupActions = new FlowLayoutPanel { Width = 900, Height = 42, FlowDirection = FlowDirection.LeftToRight, WrapContents = false, BackColor = Surface };
        var create = MakeButton("Create backup", Accent);
        create.Click += async (_, _) => await CreateBackupAsync();
        var restore = MakeButton("Restore backup…", SurfaceRaised);
        restore.Click += async (_, _) => await RestoreBackupAsync();
        backupActions.Controls.Add(create); backupActions.Controls.Add(restore);
        backups.Controls.Add(backupActions);
    }

    private void BuildSettingsPage()
    {
        var stack = BeginPage("Settings", $"Set the Java {PackPlatform.JavaMajor} runtime and heap size. Hardware metrics remain optional.");
        var (_, runtime) = AddCard(stack, "Java runtime", $"Minecraft {PackPlatform.Minecraft} needs Java {PackPlatform.JavaMajor} or newer.", 148);
        _javaPathBox = MakeTextBox(_settings.JavaPath);
        var browse = MakeButton("Browse…", SurfaceRaised);
        browse.Click += (_, _) => BrowseJava();
        AddFieldRow(runtime, "Java executable", _javaPathBox, browse);
        var javaActions = new FlowLayoutPanel { Width = 900, Height = 42, FlowDirection = FlowDirection.LeftToRight, WrapContents = false, BackColor = Surface };
        var inspect = MakeButton($"Check Java {PackPlatform.JavaMajor}", Accent);
        inspect.Click += async (_, _) => await CheckJavaAsync();
        javaActions.Controls.Add(inspect);
        runtime.Controls.Add(javaActions);

        var (_, memory) = AddCard(stack, "Memory allocation", "This writes -Xms and -Xmx into user_jvm_args.txt; the pack's G1 and timeout flags stay. OalgoCraft needs at least 8 GB.", 132);
        var heapRow = new FlowLayoutPanel { Width = 900, Height = 42, FlowDirection = FlowDirection.LeftToRight, WrapContents = false, BackColor = Surface };
        var heapLabel = MakeLabel("Maximum server heap", 9.5f, FontStyle.Regular, PrimaryText);
        heapLabel.Width = 190; heapLabel.Padding = new Padding(0, 9, 0, 0);
        _heapBox = new NumericUpDown { Minimum = 2, Maximum = Math.Max(128, (int)Math.Ceiling(GetInstalledMemoryGb())), Value = Math.Clamp(_settings.HeapGigabytes, 2, 128), Width = 100, BackColor = SurfaceRaised, ForeColor = PrimaryText, BorderStyle = BorderStyle.FixedSingle, Font = new Font("Segoe UI", 9.5f) };
        var gb = MakeLabel("GB", 9, FontStyle.Regular, MutedText); gb.Padding = new Padding(7, 9, 0, 0);
        var saveHeap = MakeButton("Save heap setting", Accent);
        saveHeap.Click += (_, _) => SaveHeapSetting();
        heapRow.Controls.Add(heapLabel); heapRow.Controls.Add(_heapBox); heapRow.Controls.Add(gb); heapRow.Controls.Add(saveHeap);
        memory.Controls.Add(heapRow);

        var (_, cuda) = AddCard(stack, "NVIDIA GPU and world generation", "The standalone kernel test is diagnostic. GPUcraft's WGAccel installer is turned off for OalgoCraft until it has been trialled with this pack.", 300);
        _cudaStatus = MakeLabel("Checking NVIDIA GPU backends…", 9.5f, FontStyle.Regular, PrimaryText);
        _cudaStatus.AutoSize = true;
        _cudaStatus.MaximumSize = new Size(850, 0);
        cuda.Controls.Add(_cudaStatus);
        _cudaServerStatus = MakeLabel("Checking the latest server-side world-generation log…", 9, FontStyle.Regular, MutedText);
        _cudaServerStatus.AutoSize = true;
        _cudaServerStatus.MaximumSize = new Size(850, 0);
        cuda.Controls.Add(_cudaServerStatus);
        _cudaToolkitStatus = MakeLabel("Checking CUDA Toolkit runtime… NVIDIA OpenCL can work without it.", 9, FontStyle.Regular, MutedText);
        _cudaToolkitStatus.AutoSize = true;
        _cudaToolkitStatus.MaximumSize = new Size(850, 0);
        cuda.Controls.Add(_cudaToolkitStatus);
        var smokeRow = new FlowLayoutPanel { Width = 900, Height = 42, FlowDirection = FlowDirection.LeftToRight, WrapContents = false, BackColor = Surface };
        var smoke = MakeButton("Run GPU backend smoke test", Accent);
        smoke.Click += async (_, _) => await RunGpuBackendSmokeTestAsync();
        _cudaTestResult = MakeLabel("No test run yet.", 9, FontStyle.Regular, MutedText);
        _cudaTestResult.AutoSize = true; _cudaTestResult.Padding = new Padding(8, 11, 0, 0);
        smokeRow.Controls.Add(smoke); smokeRow.Controls.Add(_cudaTestResult);
        cuda.Controls.Add(smokeRow);
        // OalgoCraft: no WGAccel install or compute-mode controls. documentation/GPU_EVALUATION.md asks for a trial with
        // this pack's ~30 worldgen mods first; GPUcraft's install and mode code is kept below, unused, for that trial.
        var note = MakeLabel("WGAccel (GPU world generation) is not installed by this app yet: it has not been trialled with OalgoCraft's world-generation mods (see documentation/GPU_EVALUATION.md). To speed up exploration, pre-generate the world with Chunky instead (documentation/SERVER.md).", 9, FontStyle.Regular, Warning);
        note.AutoSize = true;
        note.MaximumSize = new Size(850, 0);
        cuda.Controls.Add(note);
        _ = RefreshTelemetryAsync();
    }

    private async Task RefreshTelemetryAsync()
    {
        if (_pollInProgress || IsDisposed) return;
        _pollInProgress = true;
        try
        {
            var snapshotTask = Task.Run(_hostMonitor.GetSnapshot);
            var resourcesTask = Task.Run(() => _serverSampler.Sample(_server.ProcessId));
            var integrationTask = _cudaServerStatus is null ? null : Task.Run(() => WorldgenIntegrationMonitor.Read(_settings.ServerDirectory));
            var snapshot = await snapshotTask;
            var resources = await resourcesTask;
            UpdateHardware(snapshot, resources);
            if (integrationTask is not null)
            {
                var integration = await integrationTask;
                if (_cudaServerStatus is not null)
                {
                    _cudaServerStatus.Text = integration.Summary;
                    _cudaServerStatus.ForeColor = integration.WorkloadObserved && integration.ParitySelfTestPassed ? Good : integration.ModuleFound ? Warning : MutedText;
                }
            }
            if (_cudaToolkitStatus is not null)
            {
                var nvrtc = NvidiaToolkitDetector.Detect();
                _cudaToolkitStatus.Text = !nvrtc.Available ? "CUDA Toolkit NVRTC not found. The manager will try NVIDIA OpenCL through the driver instead." : nvrtc.SupportedForWgAccel ? $"CUDA Toolkit NVRTC {nvrtc.Version} found: {nvrtc.DllPath}. CUDA will be preferred if its GPU kernel passes." : $"NVRTC {nvrtc.Version} found, but WGAccel requires CUDA Toolkit 12.x or 13.x; NVIDIA OpenCL will be tried instead.";
                _cudaToolkitStatus.ForeColor = nvrtc.SupportedForWgAccel ? Good : Warning;
            }
            UpdateServerState();
            if (IsSelectedServerBusy && DateTime.UtcNow - _lastStatusQuery > TimeSpan.FromSeconds(4))
            {
                _lastStatusQuery = DateTime.UtcNow;
                try
                {
                    using var timeout = new CancellationTokenSource(TimeSpan.FromMilliseconds(2500));
                    var status = await ServerStatusService.QueryLocalAsync(_settings.ServerDirectory, timeout.Token);
                    if (_dashPlayers is not null) _dashPlayers.Text = $"{status.OnlinePlayers} / {status.MaxPlayers}";
                }
                catch { if (_dashPlayers is not null) _dashPlayers.Text = "No status response"; }
            }
            else if (!IsSelectedServerBusy && _dashPlayers is not null) _dashPlayers.Text = "—";
        }
        catch { }
        finally { _pollInProgress = false; }
    }

    private void UpdateHardware(HostSnapshot host, ServerResources server)
    {
        if (_dashCpu is not null) _dashCpu.Text = $"{host.CpuPercent:F0}%";
        if (_dashRam is not null) _dashRam.Text = $"{host.MemoryUsedGb:F1} / {host.MemoryTotalGb:F1} GB";
        if (_dashServerCpu is not null) _dashServerCpu.Text = server.Available ? $"{server.CpuPercent:F1}%" : "Offline";
        if (_dashServerRam is not null) _dashServerRam.Text = server.Available ? $"{server.MemoryGb:F2} GB" : "Offline";
        if (_dashGpu is not null) _dashGpu.Text = host.GpuUtilization;
        if (_dashGpuTemp is not null) _dashGpuTemp.Text = host.GpuTemperature;
        if (_dashGpuClock is not null) _dashGpuClock.Text = host.GpuClock;
        if (_dashGpuMemory is not null) _dashGpuMemory.Text = host.GpuMemory;
        if (_dashGpuPower is not null) _dashGpuPower.Text = host.GpuPower;
        if (_dashGpuDriver is not null) _dashGpuDriver.Text = host.DriverVersion;
        if (_dashComputeCapability is not null) _dashComputeCapability.Text = host.ComputeCapability;
        if (_hardwareSummary is not null) _hardwareSummary.Text = $"CPU: {host.CpuName}  ·  {host.PhysicalCores} cores / {host.LogicalProcessors} logical processors  ·  GPU: {host.GpuName}";
        if (_sidebarGpu is not null)
        {
            var cuda = CudaDriverProbe.Inspect();
            _sidebarGpu.Text = cuda.Available ? $"{cuda.Name}\nDriver {cuda.DriverVersion}  ·  CC {cuda.ComputeCapability}" : $"{host.GpuName}\nDriver {host.DriverVersion}  ·  OpenCL test in Settings";
            _sidebarGpu.ForeColor = !string.IsNullOrWhiteSpace(host.GpuName) && host.GpuName != "Unknown" ? Good : MutedText;
        }
        if (_cudaStatus is not null)
        {
            var cuda = CudaDriverProbe.Inspect();
            _cudaStatus.Text = cuda.Available
                ? $"NVIDIA GPU detected: {cuda.Name}  ·  Compute capability {cuda.ComputeCapability}  ·  Driver API {cuda.DriverVersion}. Run the backend test to check CUDA and OpenCL kernel execution."
                : $"CUDA driver API unavailable: {cuda.Error}. NVIDIA OpenCL may still be available; run the backend test to check.";
            _cudaStatus.ForeColor = cuda.Available ? Good : Warning;
        }
    }

    private void UpdateWorldgenControls()
    {
        var busy = IsSelectedServerBusy;
        var canChangeFiles = !busy && !_worldgenOperationInProgress;
        if (_installWgaButton is not null)
        {
            _installWgaButton.Enabled = canChangeFiles;
            _installWgaButton.Text = _worldgenOperationInProgress ? "Installing WGAccel…" : busy ? "Server in use" : "Install WGAccel integration";
            _installWgaButton.BackColor = canChangeFiles ? Accent : SurfaceRaised;
            _installWgaButton.ForeColor = canChangeFiles ? PrimaryText : MutedText;
        }
        if (_applyAccelerationModeButton is not null)
        {
            _applyAccelerationModeButton.Enabled = canChangeFiles;
            _applyAccelerationModeButton.BackColor = canChangeFiles ? SurfaceRaised : Canvas;
            _applyAccelerationModeButton.ForeColor = canChangeFiles ? PrimaryText : MutedText;
        }
        if (_accelerationModeBox is not null) _accelerationModeBox.Enabled = !_worldgenOperationInProgress;
    }

    private DateTime? _stopRequestedAt;

    private async Task LoadNeoForgeVersionsAsync()
    {
        try
        {
            _installStatus.Text = $"Loading Minecraft {PackPlatform.Minecraft} builds from NeoForged Maven…";
            _installStatus.ForeColor = MutedText;
            var versions = await _neoForge.GetTargetVersionsAsync();
            _versionBox.Items.Clear();
            foreach (var version in versions) _versionBox.Items.Add(version);
            if (versions.Count > 0) _versionBox.Text = versions[0];
            _settings.NeoForgeVersion = _versionBox.Text;
            SettingsStore.Save(_settings);
            _installStatus.Text = versions.Count == 0 ? "No builds were returned." : $"Loaded {versions.Count} build(s); newest listed: {versions[0]}.";
        }
        catch (Exception ex) { _installStatus.Text = $"Could not load versions: {ex.Message}"; _installStatus.ForeColor = Warning; }
    }

    private async Task InstallOalgoCraftAsync()
    {
        if (_packOperationInProgress) return;
        var directory = _serverPathBox.Text.Trim();
        if (string.IsNullOrWhiteSpace(directory)) { ShowError("Choose a server folder first."); return; }
        if (!EnsureServerStoppedFor(directory, "install or update OalgoCraft")) return;
        _settings.ServerDirectory = directory;
        _settings.JavaPath = _javaPathBox?.Text.Trim() is { Length: > 0 } java ? java : _settings.JavaPath;
        SettingsStore.Save(_settings);
        var gitPull = _gitPullCheck?.Checked == true;
        _packOperationInProgress = true;
        if (_installButton is not null) _installButton.Enabled = false;
        var progress = new Progress<string>(message =>
        {
            AppendLog(message);
            if (_installStatus is null) return;
            _installStatus.Text = message.Length > 140 ? message[..140] + "…" : message;
            _installStatus.ForeColor = MutedText;
        });
        try
        {
            var javaInfo = await JavaDiscovery.InspectAsync(_settings.JavaPath);
            if (!javaInfo.IsCompatible) throw new InvalidOperationException($"OalgoCraft needs Java {PackPlatform.JavaMajor} or newer. Found Java {javaInfo.VersionText}. Choose it in Settings.");
            AppendLog($"Installing/updating OalgoCraft in {directory}. The first install downloads about 1.7 GB and takes several minutes.");
            await OalgoPackService.InstallOrUpdateAsync(directory, _settings.JavaPath, gitPull, progress);
            ServerFilesService.PrepareEulaFile(directory);   // creates eula=false only when missing; never accepts it
            if (_installStatus is not null)
            {
                _installStatus.Text = ServerFilesService.IsEulaAccepted(directory) ? "OalgoCraft is installed and up to date." : "OalgoCraft is installed. Review and accept the EULA below, then start the server.";
                _installStatus.ForeColor = Good;
            }
        }
        catch (Exception ex) { if (_installStatus is not null) { _installStatus.Text = ex.Message; _installStatus.ForeColor = Danger; } ShowError(ex.Message); }
        finally
        {
            _packOperationInProgress = false;
            UpdateServerState();
        }
    }

    // GPUcraft's generic NeoForge install, kept for reference; OalgoCraft installs through InstallOalgoCraftAsync.
    private async Task InstallServerAsync()
    {
        if (!EnsureServerStoppedFor(_serverPathBox.Text.Trim(), "install or update NeoForge")) return;
        _settings.ServerDirectory = _serverPathBox.Text.Trim();
        _settings.NeoForgeVersion = _versionBox.Text.Trim();
        _settings.JavaPath = _javaPathBox?.Text.Trim() ?? _settings.JavaPath;
        SettingsStore.Save(_settings);
        if (ServerFilesService.IsInstalled(_settings.ServerDirectory))
        {
            var answer = MessageBox.Show(this, "This folder already contains a NeoForge server. The manager will create a backup before running the installer again. Continue?", "Protect current server", MessageBoxButtons.YesNo, MessageBoxIcon.Warning);
            if (answer != DialogResult.Yes) return;
        }
        _installButton.Enabled = false;
        var progress = new Progress<string>(message => { _installStatus.Text = message; _installStatus.ForeColor = MutedText; AppendLog(message); });
        try
        {
            var wasInstalled = ServerFilesService.IsInstalled(_settings.ServerDirectory);
            if (wasInstalled)
            {
                _installStatus.Text = "Creating a safety backup before update…";
                await ServerFilesService.CreateBackupAsync(_settings.ServerDirectory);
            }
            await _neoForge.InstallServerAsync(_settings.NeoForgeVersion, _settings.ServerDirectory, _settings.JavaPath, progress);
            if (!wasInstalled) ServerFilesService.ResetEulaToFalse(_settings.ServerDirectory);
            _installStatus.Text = "Server files installed. Review the EULA, then accept it before starting.";
            _installStatus.ForeColor = Good;
            UpdateServerState();
        }
        catch (Exception ex) { _installStatus.Text = ex.Message; _installStatus.ForeColor = Danger; ShowError(ex.Message); }
        finally { _installButton.Enabled = true; }
    }

    private async Task ImportServerPackAsync()
    {
        if (!EnsureSelectedServerStopped("import a server pack")) return;
        using var dialog = new OpenFileDialog { Filter = "Windows server pack (*.zip)|*.zip", Title = "Choose a NeoForge server-pack ZIP" };
        if (dialog.ShowDialog(this) != DialogResult.OK) return;
        var directory = GetCurrentServerDirectory();
        var hasFiles = Directory.Exists(directory) && Directory.EnumerateFileSystemEntries(directory).Any();
        if (hasFiles)
        {
            var answer = MessageBox.Show(this, "The selected server folder contains files. A safety backup will be created before the pack is imported, and matching file names may be replaced. Continue?", "Protect current server", MessageBoxButtons.YesNo, MessageBoxIcon.Warning);
            if (answer != DialogResult.Yes) return;
        }
        _installButton.Enabled = false;
        try
        {
            if (hasFiles)
            {
                _installStatus.Text = "Creating a safety backup before import…";
                await ServerFilesService.CreateBackupAsync(directory);
            }
            _installStatus.Text = "Importing server-pack files…";
            await ServerFilesService.ImportServerPackAsync(dialog.FileName, directory);
            _installStatus.Text = "Server pack imported. Review the EULA before starting.";
            _installStatus.ForeColor = Good;
            _settings.ServerDirectory = directory;
            _settings.AccelerationModeServerDirectory = "";
            SettingsStore.Save(_settings);
            UpdateServerState();
        }
        catch (Exception ex) { _installStatus.Text = ex.Message; _installStatus.ForeColor = Danger; ShowError(ex.Message); }
        finally { _installButton.Enabled = true; }
    }

    private void BrowseServerDirectory()
    {
        using var dialog = new FolderBrowserDialog { Description = "Choose the NeoForge server folder", UseDescriptionForTitle = true, SelectedPath = Directory.Exists(_serverPathBox.Text) ? _serverPathBox.Text : Environment.GetFolderPath(Environment.SpecialFolder.MyDocuments) };
        if (dialog.ShowDialog(this) == DialogResult.OK)
        {
            _serverPathBox.Text = dialog.SelectedPath;
            _settings.ServerDirectory = dialog.SelectedPath;
            SettingsStore.Save(_settings);
            UpdateServerState();
        }
    }

    private void AcceptEula()
    {
        if (!EnsureSelectedServerStopped("change its EULA file")) return;
        if (!_eulaCheck.Checked) { ShowError("Read the official Minecraft EULA and check the box before recording acceptance."); return; }
        try
        {
            _settings.ServerDirectory = _serverPathBox.Text.Trim();
            ServerFilesService.AcceptEula(_settings.ServerDirectory);
            _eulaStatus.Text = "EULA accepted by server owner.";
            _eulaStatus.ForeColor = Good;
            UpdateServerState();
        }
        catch (Exception ex) { ShowError(ex.Message); }
    }

    private void PrepareEula()
    {
        if (!EnsureSelectedServerStopped("prepare its EULA file")) return;
        try
        {
            var directory = GetCurrentServerDirectory();
            if (!ServerFilesService.IsInstalled(directory)) throw new InvalidOperationException("Install NeoForge server files first.");
            if (!ServerFilesService.IsTargetNeoForge(directory)) throw new InvalidOperationException($"The selected server folder is not a {PackPlatform.Label} installation.");
            ServerFilesService.PrepareEulaFile(directory);
            UpdateServerState();
            _eulaStatus.Text = "eula.txt is prepared with eula=false. Review the EULA before accepting.";
            _eulaStatus.ForeColor = Warning;
        }
        catch (Exception ex) { ShowError(ex.Message); }
    }

    private async Task StartServerAsync()
    {
        try
        {
            if (_server.IsRunning) return;
            var directory = GetCurrentServerDirectory();
            if (ServerFilesService.IsServerSessionActive(directory))
                throw new InvalidOperationException("The selected world is already open by a server outside this manager. Shut that server down there before starting another instance.");
            if (!ServerFilesService.IsInstalled(directory)) throw new InvalidOperationException("Install NeoForge server files first.");
            if (!ServerFilesService.IsTargetNeoForge(directory)) throw new InvalidOperationException($"The selected server folder is not a {PackPlatform.Label} installation.");
            if (!ServerFilesService.IsEulaAccepted(directory)) throw new InvalidOperationException("Review and accept the Minecraft EULA in the Server page before starting.");
            if (_packOperationInProgress) throw new InvalidOperationException("Wait for the OalgoCraft install/update to finish.");
            if (OalgoPackService.LastUpdate(directory) is null)
                AppendLog("This folder was not installed with Install / update OalgoCraft; starting it as it is.");
            var javaPath = _javaPathBox?.Text.Trim();
            if (!string.IsNullOrWhiteSpace(javaPath)) _settings.JavaPath = javaPath;
            var java = await JavaDiscovery.InspectAsync(_settings.JavaPath);
            if (!java.IsCompatible) throw new InvalidOperationException($"Java {PackPlatform.JavaMajor} or newer is required. Found {java.VersionText}.");
            string? cudaBin = null;
            var mode = ParseAccelerationMode(_settings.AccelerationMode);
            var managerConfiguredMode = IsAccelerationModeConfiguredFor(directory);
            if (WgAccelModeService.IsInstalled(directory) && managerConfiguredMode && mode != AccelerationMode.CpuOnly)
            {
                var (result, runtime) = await ApplyAccelerationModeToServerAsync(directory, mode);
                cudaBin = result.GpuReady && result.Backend == "CUDA" ? runtime?.BinDirectory : null;
                if (!result.GpuReady) AppendLog($"Acceleration fallback: {result.Message}");
            }
            else if (WgAccelModeService.IsInstalled(directory) && managerConfiguredMode) WgAccelModeService.Apply(directory, AccelerationMode.CpuOnly, "CPU", gpuReady: false);
            else if (WgAccelModeService.IsInstalled(directory)) AppendLog("WGAccel is present, but this manager has not applied a compute mode to this server. Its existing server-pack settings are being used.");
            _heapGigabytes = _heapBox is not null ? (int)_heapBox.Value : _settings.HeapGigabytes;
            ServerFilesService.SetHeap(directory, _heapGigabytes);
            SaveCurrentSettings();
            _serverStartedAt = DateTime.Now;
            _stopRequestedAt = null;
            _server.Start(directory, _settings.JavaPath, cudaBin);
            UpdateServerState();
        }
        catch (Exception ex) { ShowError(ex.Message); }
    }

    private void StopServer()
    {
        if (!_server.IsRunning) return;
        try
        {
            _server.RequestStop();
            _stopRequestedAt = DateTime.UtcNow;
            AppendLog("Stop requested. Waiting for the server to save and exit…");
        }
        catch (Exception ex) { ShowError(ex.Message); }
    }

    private void RestartServer()
    {
        if (!_server.IsRunning) { _ = StartServerAsync(); return; }
        _restartAfterExit = true;
        StopServer();
    }

    private void ForceStopServer()
    {
        if (!_server.IsRunning) return;
        var answer = MessageBox.Show(this, "The server has not stopped after the graceful request. Force-stopping can lose unsaved world changes. Continue?", "Force stop server", MessageBoxButtons.YesNo, MessageBoxIcon.Warning);
        if (answer != DialogResult.Yes) return;
        try { _server.ForceStop(); _stopRequestedAt = null; }
        catch (Exception ex) { ShowError(ex.Message); }
    }

    private void SendCommand()
    {
        var command = _commandBox?.Text.Trim();
        if (string.IsNullOrEmpty(command)) return;
        try { _server.SendCommand(command); _commandBox!.Clear(); }
        catch (Exception ex) { ShowError(ex.Message); }
    }

    private void OnRunningChanged(bool running)
    {
        if (IsDisposed || !IsHandleCreated) return;
        BeginInvoke(new Action(async () =>
        {
            if (!running) _stopRequestedAt = null;
            UpdateServerState();
            if (running) _serverStartedAt = DateTime.Now;
            if (!running && _restartAfterExit)
            {
                _restartAfterExit = false;
                await Task.Delay(1200);
                await StartServerAsync();
            }
            if (!running && _closeAfterStop) Close();
        }));
    }

    private void UpdateServerState()
    {
        var directory = _serverPathBox?.Text.Trim();
        if (string.IsNullOrWhiteSpace(directory)) directory = _settings.ServerDirectory;
        var externalActive = !_server.IsRunning && ServerFilesService.IsServerSessionActive(directory);
        var serverBusy = _server.IsRunning || externalActive;
        var installed = ServerFilesService.IsInstalled(directory);
        var supportedServer = installed && ServerFilesService.IsTargetNeoForge(directory);
        var accepted = ServerFilesService.IsEulaAccepted(directory);
        if (_installStatus is not null && !_packOperationInProgress)
        {
            var packUpdated = OalgoPackService.LastUpdate(directory);
            _installStatus.Text = supportedServer && packUpdated is not null ? $"OalgoCraft server found (pack last installed/updated {packUpdated})."
                : supportedServer ? $"A NeoForge {PackPlatform.NeoForgePrefix}x server is here, but OalgoCraft was not installed by this app: use Install / update OalgoCraft."
                : installed ? $"run.bat found, but this folder is not a recognized {PackPlatform.Label} install."
                : "OalgoCraft is not installed in this folder yet. Use Install / update OalgoCraft.";
            _installStatus.ForeColor = supportedServer && packUpdated is not null ? Good : installed ? Warning : MutedText;
        }
        if (_eulaStatus is not null)
        {
            _eulaStatus.Text = accepted ? "EULA accepted by server owner." : File.Exists(Path.Combine(directory, "eula.txt")) ? "EULA not accepted." : "Prepare eula.txt, then review and accept.";
            _eulaStatus.ForeColor = accepted ? Good : Warning;
        }
        if (_acceptEulaButton is not null) _acceptEulaButton.Enabled = !serverBusy && !accepted && File.Exists(Path.Combine(directory, "eula.txt"));
        if (_prepareEulaButton is not null) _prepareEulaButton.Enabled = !serverBusy && supportedServer && !accepted && !File.Exists(Path.Combine(directory, "eula.txt"));
        if (_installButton is not null) _installButton.Enabled = !serverBusy && !_packOperationInProgress;
        if (_startButton is not null) _startButton.Enabled = !serverBusy && supportedServer && accepted && !_packOperationInProgress;
        if (_stopButton is not null) _stopButton.Enabled = _server.IsRunning;
        if (_restartButton is not null) _restartButton.Enabled = _server.IsRunning;
        if (_dashStartButton is not null) _dashStartButton.Enabled = !serverBusy && supportedServer && accepted && !_packOperationInProgress;
        if (_dashStopButton is not null) _dashStopButton.Enabled = _server.IsRunning;
        if (_dashRestartButton is not null) _dashRestartButton.Enabled = true;
        if (_headerState is not null)
        {
            _headerState.Text = _server.IsRunning ? "●  SERVER ONLINE" : externalActive ? "●  SERVER IN USE" : "●  SERVER OFFLINE";
            _headerState.ForeColor = _server.IsRunning ? Good : externalActive ? Warning : MutedText;
        }
        if (_dashState is not null) _dashState.Text = _server.IsRunning ? "Running" : externalActive ? "Active outside manager" : supportedServer ? "Installed · offline" : installed ? "Wrong version" : "Not installed";
        UpdateWorldgenControls();
    }

    private async Task CheckJavaAsync()
    {
        try
        {
            _settings.JavaPath = _javaPathBox.Text.Trim();
            var java = await JavaDiscovery.InspectAsync(_settings.JavaPath);
            SettingsStore.Save(_settings);
            MessageBox.Show(this, $"Executable: {java.Executable}\nVersion: {java.VersionText}\nJava {PackPlatform.JavaMajor}+ compatible: {(java.IsCompatible ? "Yes" : "No")}", "Java check", MessageBoxButtons.OK, java.IsCompatible ? MessageBoxIcon.Information : MessageBoxIcon.Warning);
        }
        catch (Exception ex) { ShowError(ex.Message); }
    }

    private void BrowseJava()
    {
        using var dialog = new OpenFileDialog { Filter = "Java executable (java.exe)|java.exe|All files (*.*)|*.*", Title = $"Select the Java {PackPlatform.JavaMajor} executable", FileName = "java.exe" };
        if (dialog.ShowDialog(this) == DialogResult.OK) _javaPathBox.Text = dialog.FileName;
    }

    private void SaveHeapSetting()
    {
        if (!EnsureSelectedServerStopped("change its Java memory settings")) return;
        try
        {
            _settings.HeapGigabytes = (int)_heapBox.Value;
            _settings.JavaPath = _javaPathBox.Text.Trim();
            SettingsStore.Save(_settings);
            if (ServerFilesService.IsInstalled(GetCurrentServerDirectory())) ServerFilesService.SetHeap(GetCurrentServerDirectory(), _settings.HeapGigabytes);
            var lowHeap = _settings.HeapGigabytes < 8
                ? "\n\nBelow 8 GB OalgoCraft's server ran out of memory in testing with several players joining (documentation/SERVER.md)."
                : "";
            MessageBox.Show(this, "Heap setting saved. It will apply on the next server launch." + lowHeap, "Settings saved", MessageBoxButtons.OK, lowHeap.Length > 0 ? MessageBoxIcon.Warning : MessageBoxIcon.Information);
        }
        catch (Exception ex) { ShowError(ex.Message); }
    }

    private async Task RunGpuBackendSmokeTestAsync()
    {
        if (_cudaTestResult is not null) { _cudaTestResult.Text = "Trying CUDA, then NVIDIA OpenCL…"; _cudaTestResult.ForeColor = Warning; }
        var (result, _) = await Task.Run(NvidiaGpuBackendProbe.TestPreferredBackend);
        if (_cudaTestResult is not null)
        {
            _cudaTestResult.Text = result.Passed ? $"Passed · {result.Backend} kernel · {result.Elapsed.TotalMilliseconds:F1} ms" : $"Failed · {result.Message}";
            _cudaTestResult.ForeColor = result.Passed ? Good : Danger;
        }
        AppendLog(result.Passed ? $"{result.Backend} diagnostic: {result.Message} ({result.Elapsed.TotalMilliseconds:F1} ms). This is not a Minecraft workload." : $"GPU diagnostic failed: {result.Message}");
    }

    private async Task InstallWgAccelCudaAsync()
    {
        if (_worldgenOperationInProgress) return;
        if (!EnsureSelectedServerStopped("install or configure a world-generation mod")) return;
        var directory = GetCurrentServerDirectory();
        if (!ServerFilesService.IsInstalled(directory)) { ShowError($"Install or import the {PackPlatform.Label} server first."); return; }
        if (!ServerFilesService.IsTargetNeoForge(directory)) { ShowError($"The selected server folder is not a {PackPlatform.Label} installation."); return; }
        if (!WgAccelInstaller.SupportsPackMinecraft) { ShowError($"WGAccel has no build for Minecraft {PackPlatform.Minecraft} yet (only 1.21.1), so it cannot be installed. World generation runs on the CPU."); return; }
        _worldgenOperationInProgress = true;
        UpdateWorldgenControls();
        try
        {
            var requestedMode = _accelerationModeBox?.SelectedItem is string selected ? ParseAccelerationMode(selected) : ParseAccelerationMode(_settings.AccelerationMode);
            var modsDirectory = Path.Combine(directory, "mods");
            var missing = WgAccelInstaller.GetMissingRecommendedMods(modsDirectory);
            var missingText = missing.Count == 0 ? "Recommended companion mods were detected." : $"The following recommended mods were not detected: {string.Join(", ", missing)}.";
            var answer = MessageBox.Show(this,
                $"WGAccel is a third-party mod for specific world-generation stacks. Version and datapack compatibility must match its published list. {missingText}\n\nThe manager will back up this stopped server, download the latest NeoForge 1.21.1 mod and dedicated-server LWJGL jar, then apply {AccelerationModeLabel(requestedMode)} mode. It will prefer CUDA if NVRTC and a real GPU kernel pass; otherwise it will try NVIDIA OpenCL. CPU fallback is used only if neither GPU check passes. Continue?",
                "Install WGAccel integration", MessageBoxButtons.YesNo, MessageBoxIcon.Warning);
            if (answer != DialogResult.Yes) return;

            _settings.AccelerationMode = requestedMode.ToString();
            SettingsStore.Save(_settings);
            _cudaServerStatus!.Text = "Creating a safety backup before server-mod changes…";
            await ServerFilesService.CreateBackupAsync(directory);
            var progress = new Progress<string>(message => { if (_cudaServerStatus is not null) _cudaServerStatus.Text = message; AppendLog(message); });
            var result = await _wgAccelInstaller.InstallAsync(directory, progress);
            var (modeResult, _) = await ApplyAccelerationModeToServerAsync(directory, requestedMode);
            _settings.AccelerationModeServerDirectory = Path.GetFullPath(directory);
            SettingsStore.Save(_settings);
            ServerFilesService.SetHeap(directory, _settings.HeapGigabytes);
            _cudaServerStatus.Text = $"Installed WGAccel {result.ReleaseTag}. {modeResult.Message}";
            _cudaServerStatus.ForeColor = modeResult.GpuReady || requestedMode == AccelerationMode.CpuOnly ? Good : Warning;
            var note = result.MissingRecommendedMods.Count == 0 ? "Recommended companion mods were found." : $"Review missing recommended mods: {string.Join(", ", result.MissingRecommendedMods)}.";
            var gpuNote = modeResult.GpuReady ? $"A {modeResult.Backend} diagnostic kernel passed. This proves GPU driver execution only; the dashboard waits for WGAccel log evidence before reporting Minecraft GPU work." : modeResult.Message;
            MessageBox.Show(this, $"Installed {result.AccelerationJar} and {result.ServerLwjglJar}.\n\n{note}\n\n{gpuNote}", "WGAccel installed", MessageBoxButtons.OK, MessageBoxIcon.Information);
        }
        catch (Exception ex) { if (_cudaServerStatus is not null) _cudaServerStatus.Text = ex.Message; ShowError(ex.Message); }
        finally
        {
            _worldgenOperationInProgress = false;
            UpdateWorldgenControls();
        }
    }

    private async Task ApplyAccelerationModeAsync()
    {
        if (_worldgenOperationInProgress) return;
        if (!EnsureSelectedServerStopped("change its compute mode")) return;
        var directory = GetCurrentServerDirectory();
        var requestedMode = _accelerationModeBox?.SelectedItem is string selected ? ParseAccelerationMode(selected) : ParseAccelerationMode(_settings.AccelerationMode);
        if (!ServerFilesService.IsInstalled(directory) || !ServerFilesService.IsTargetNeoForge(directory)) { ShowError($"Select or install a {PackPlatform.Label} server first."); return; }
        _worldgenOperationInProgress = true;
        UpdateWorldgenControls();
        try
        {
            _settings.AccelerationMode = requestedMode.ToString();
            SettingsStore.Save(_settings);
            if (!WgAccelModeService.IsInstalled(directory))
            {
                _settings.AccelerationModeServerDirectory = "";
                SettingsStore.Save(_settings);
                _cudaServerStatus!.Text = $"Saved {AccelerationModeLabel(requestedMode)} as the preferred mode. Install WGAccel to apply it to supported world-generation tasks.";
                _cudaServerStatus.ForeColor = Warning;
                MessageBox.Show(this, "The preferred mode is saved. It will take effect after the WGAccel integration is installed.", "Compute mode saved", MessageBoxButtons.OK, MessageBoxIcon.Information);
                return;
            }
            _cudaServerStatus!.Text = "Creating a safety backup before changing the compute mode…";
            await ServerFilesService.CreateBackupAsync(directory);
            var (result, _) = await ApplyAccelerationModeToServerAsync(directory, requestedMode);
            _settings.AccelerationModeServerDirectory = Path.GetFullPath(directory);
            SettingsStore.Save(_settings);
            _cudaServerStatus.Text = result.Message;
            _cudaServerStatus.ForeColor = result.GpuReady || requestedMode == AccelerationMode.CpuOnly ? Good : Warning;
            MessageBox.Show(this, result.Message, "Compute mode applied", MessageBoxButtons.OK, result.GpuReady || requestedMode == AccelerationMode.CpuOnly ? MessageBoxIcon.Information : MessageBoxIcon.Warning);
        }
        catch (Exception ex) { ShowError(ex.Message); }
        finally
        {
            _worldgenOperationInProgress = false;
            UpdateWorldgenControls();
        }
    }

    private async Task<(AccelerationModeResult Result, NvrtcInfo? Runtime)> ApplyAccelerationModeToServerAsync(string directory, AccelerationMode requestedMode)
    {
        var (probe, runtime) = requestedMode == AccelerationMode.CpuOnly
            ? (new GpuBackendProbeResult(false, "CPU", "CPU mode", TimeSpan.Zero, "GPU acceleration disabled by request."), (NvrtcInfo?)null)
            : await Task.Run(NvidiaGpuBackendProbe.TestPreferredBackend);
        var result = WgAccelModeService.Apply(directory, requestedMode, probe.Backend, probe.Passed);
        if (requestedMode != AccelerationMode.CpuOnly && probe.Passed)
            result = result with { Message = result.Message + " " + probe.Message };
        else if (requestedMode != AccelerationMode.CpuOnly && !probe.Passed)
            result = result with { Message = result.Message + " " + probe.Message };
        if (_cudaTestResult is not null && requestedMode != AccelerationMode.CpuOnly)
        {
            _cudaTestResult.Text = probe.Passed ? $"Passed · {probe.Backend} GPU kernel" : $"CPU fallback · {probe.Message}";
            _cudaTestResult.ForeColor = probe.Passed ? Good : Warning;
        }
        return (result, runtime);
    }

    private static AccelerationMode ParseAccelerationMode(string? value) => value?.Trim() switch
    {
        "CPU-only" or "CpuOnly" => AccelerationMode.CpuOnly,
        "GPU-accelerated" or "GpuAccelerated" => AccelerationMode.GpuAccelerated,
        _ => AccelerationMode.Hybrid
    };

    private static string AccelerationModeLabel(AccelerationMode mode) => mode switch
    {
        AccelerationMode.CpuOnly => "CPU-only",
        AccelerationMode.GpuAccelerated => "GPU-accelerated",
        _ => "Hybrid"
    };

    private bool IsAccelerationModeConfiguredFor(string directory)
    {
        if (string.IsNullOrWhiteSpace(_settings.AccelerationModeServerDirectory)) return false;
        try { return Path.GetFullPath(directory).Equals(Path.GetFullPath(_settings.AccelerationModeServerDirectory), StringComparison.OrdinalIgnoreCase); }
        catch { return false; }
    }

    private void RefreshMods()
    {
        if (_modsList is null) return;
        _modsList.Items.Clear();
        foreach (var path in ServerFilesService.ListMods(GetCurrentServerDirectory())) _modsList.Items.Add(new ModItem(Path.GetFileName(path), path));
    }

    private void AddMods()
    {
        if (!EnsureSelectedServerStopped("change its mods")) return;
        using var dialog = new OpenFileDialog { Filter = "Mod files (*.jar)|*.jar", Multiselect = true, Title = "Choose server mod files" };
        if (dialog.ShowDialog(this) != DialogResult.OK) return;
        try { ServerFilesService.AddMods(GetCurrentServerDirectory(), dialog.FileNames); RefreshMods(); }
        catch (Exception ex) { ShowError(ex.Message); }
    }

    private void RemoveSelectedMod()
    {
        if (!EnsureSelectedServerStopped("change its mods")) return;
        if (_modsList.SelectedItem is not ModItem selected) return;
        if (MessageBox.Show(this, $"Remove {selected.Name} from this server? The file will be deleted from the server's mods folder.", "Remove mod", MessageBoxButtons.YesNo, MessageBoxIcon.Warning) != DialogResult.Yes) return;
        try { ServerFilesService.RemoveMod(selected.Path); RefreshMods(); }
        catch (Exception ex) { ShowError(ex.Message); }
    }

    private void RefreshWorlds()
    {
        if (_worldList is null) return;
        var current = ServerFilesService.ReadProperties(GetCurrentServerDirectory()).GetValueOrDefault("level-name", "world");
        _worldList.Items.Clear();
        foreach (var world in ServerFilesService.ListWorlds(GetCurrentServerDirectory())) _worldList.Items.Add(world);
        if (_worldList.Items.Contains(current)) _worldList.SelectedItem = current;
        else _worldNameBox.Text = current;
    }

    private void SaveWorldName()
    {
        if (!EnsureSelectedServerStopped("change the active world")) return;
        var name = _worldNameBox.Text.Trim();
        if (string.IsNullOrWhiteSpace(name) || name is "." or ".." || name.IndexOfAny(Path.GetInvalidFileNameChars()) >= 0 || name.Contains('/') || name.Contains('\\'))
        { ShowError("Enter a valid world folder name."); return; }
        try { ServerFilesService.UpdateProperties(GetCurrentServerDirectory(), new Dictionary<string, string> { ["level-name"] = name }); MessageBox.Show(this, $"The server will open '{name}' on its next start.", "World setting saved", MessageBoxButtons.OK, MessageBoxIcon.Information); }
        catch (Exception ex) { ShowError(ex.Message); }
    }

    private async Task CreateBackupAsync()
    {
        if (!EnsureSelectedServerStopped("create a consistent backup")) return;
        try
        {
            var path = await ServerFilesService.CreateBackupAsync(GetCurrentServerDirectory());
            MessageBox.Show(this, $"Backup created:\n{path}", "Backup complete", MessageBoxButtons.OK, MessageBoxIcon.Information);
        }
        catch (Exception ex) { ShowError(ex.Message); }
    }

    private async Task RestoreBackupAsync()
    {
        if (!EnsureSelectedServerStopped("restore a backup")) return;
        using var dialog = new OpenFileDialog { Filter = "Server backup (*.zip)|*.zip", Title = "Choose a server backup" };
        if (dialog.ShowDialog(this) != DialogResult.OK) return;
        var answer = MessageBox.Show(this, "Restoring will overwrite files in the selected server folder. The current server folder will first be backed up. Continue?", "Restore backup", MessageBoxButtons.YesNo, MessageBoxIcon.Warning);
        if (answer != DialogResult.Yes) return;
        try
        {
            var safetyCopy = await ServerFilesService.CreateBackupAsync(GetCurrentServerDirectory());
            await ServerFilesService.RestoreBackupAsync(dialog.FileName, GetCurrentServerDirectory());
            MessageBox.Show(this, $"Backup restored. Previous files were saved to:\n{safetyCopy}", "Restore complete", MessageBoxButtons.OK, MessageBoxIcon.Information);
            RefreshMods(); RefreshWorlds(); UpdateServerState();
        }
        catch (Exception ex) { ShowError(ex.Message); }
    }

    private void AppendLog(string message)
    {
        if (IsDisposed) return;
        _pendingLog.Enqueue($"[{DateTime.Now:HH:mm:ss}] {message}");
    }

    private void FlushLog()
    {
        if (_pendingLog.IsEmpty) return;
        var batch = new List<string>();
        while (_pendingLog.TryDequeue(out var line)) batch.Add(line);
        foreach (var line in batch) _logLines.Enqueue(line);
        while (_logLines.Count > ConsoleLines) _logLines.Dequeue();
        if (_consoleBox is null || _consoleBox.IsDisposed) return;
        // Rebuild instead of appending when the box would grow past the kept history, so it never holds more than
        // ConsoleLines lines.
        if (batch.Count >= ConsoleLines || _consoleBox.Lines.Length + batch.Count > ConsoleLines * 2) { RenderLog(); return; }
        var text = new StringBuilder();
        foreach (var line in batch) text.Append(line).Append(Environment.NewLine);
        _consoleBox.AppendText(text.ToString());
        _consoleBox.SelectionStart = _consoleBox.TextLength;
        _consoleBox.ScrollToCaret();
    }

    private void RenderLog()
    {
        if (_consoleBox is null) return;
        var text = new StringBuilder();
        foreach (var line in _logLines) text.Append(line).Append(Environment.NewLine);
        _consoleBox.Text = text.ToString();
        _consoleBox.SelectionStart = _consoleBox.TextLength;
        _consoleBox.ScrollToCaret();
    }

    private string GetCurrentServerDirectory()
    {
        var path = _serverPathBox?.Text.Trim();
        return string.IsNullOrWhiteSpace(path) ? _settings.ServerDirectory : path;
    }

    private bool IsSelectedServerBusy => _server.IsRunning || ServerFilesService.IsServerSessionActive(GetCurrentServerDirectory());

    private bool EnsureSelectedServerStopped(string action) => EnsureServerStoppedFor(GetCurrentServerDirectory(), action);

    private bool EnsureServerStoppedFor(string directory, string action)
    {
        var managerRunning = _server.IsRunning;
        var activeOutsideManager = !managerRunning && ServerFilesService.IsServerSessionActive(directory);
        if (!managerRunning && !activeOutsideManager) return true;
        var message = managerRunning
            ? $"Stop the server before you {action}."
            : $"The selected server world is open in another process. Shut that server down there before you {action}. The manager will not stop an external server for you.";
        ShowError(message);
        UpdateServerState();
        return false;
    }

    private void SaveCurrentSettings()
    {
        if (_serverPathBox is not null) _settings.ServerDirectory = _serverPathBox.Text.Trim();
        if (_versionBox is not null) _settings.NeoForgeVersion = _versionBox.Text.Trim();
        if (_javaPathBox is not null && !string.IsNullOrWhiteSpace(_javaPathBox.Text)) _settings.JavaPath = _javaPathBox.Text.Trim();
        if (_heapBox is not null) _settings.HeapGigabytes = (int)_heapBox.Value;
        SettingsStore.Save(_settings);
    }

    private void MainForm_FormClosing(object? sender, FormClosingEventArgs e)
    {
        if (_server.IsRunning)
        {
            var answer = MessageBox.Show(this, "The Minecraft server is still running.\n\nYes: send a graceful stop and keep this window open until it exits.\nNo: close the manager and leave the server running.\nCancel: keep the manager open.", "Server is running", MessageBoxButtons.YesNoCancel, MessageBoxIcon.Warning);
            if (answer == DialogResult.Cancel) { e.Cancel = true; return; }
            if (answer == DialogResult.Yes)
            {
                e.Cancel = true;
                _closeAfterStop = true;
                StopServer();
                return;
            }
        }
        _timer.Stop();
        _logTimer.Stop();
        SaveCurrentSettings();
        _server.Dispose();
    }

    private static void OpenUrl(string url)
    {
        try { Process.Start(new ProcessStartInfo(url) { UseShellExecute = true }); }
        catch { }
    }

    private static double GetInstalledMemoryGb()
    {
        try { return GC.GetGCMemoryInfo().TotalAvailableMemoryBytes / 1024d / 1024 / 1024; }
        catch { return 16; }
    }

    private void ShowError(string message) => MessageBox.Show(this, message, "OalgoCraft Server", MessageBoxButtons.OK, MessageBoxIcon.Warning);

    private static Label AddMetric(FlowLayoutPanel row, string name, string value)
    {
        var tile = new Panel { Width = 175, Height = 66, BackColor = SurfaceRaised, Margin = new Padding(0, 0, 8, 6), Padding = new Padding(10) };
        var title = MakeLabel(name, 7.5f, FontStyle.Bold, MutedText); title.Location = new Point(10, 8); tile.Controls.Add(title);
        var valueLabel = MakeLabel(value, 11, FontStyle.Bold, PrimaryText); valueLabel.Location = new Point(10, 28); valueLabel.AutoEllipsis = true; valueLabel.Width = 150; tile.Controls.Add(valueLabel);
        row.Controls.Add(tile);
        return valueLabel;
    }

    private static Label AddMetricTile(TableLayoutPanel grid, int column, int row, string name, string value)
    {
        var tile = new Panel { Dock = DockStyle.Fill, BackColor = SurfaceRaised, Margin = new Padding(3), Padding = new Padding(9) };
        var title = MakeLabel(name, 7.5f, FontStyle.Bold, MutedText); title.Location = new Point(8, 5); tile.Controls.Add(title);
        var valueLabel = MakeLabel(value, 10.5f, FontStyle.Bold, PrimaryText); valueLabel.Location = new Point(8, 27); valueLabel.AutoEllipsis = true; valueLabel.Anchor = AnchorStyles.Left | AnchorStyles.Right | AnchorStyles.Top; tile.Controls.Add(valueLabel);
        tile.Resize += (_, _) => valueLabel.Width = tile.ClientSize.Width - 16;
        grid.Controls.Add(tile, column, row);
        return valueLabel;
    }

    private Button MakeActionButton(string text, Color color, Action action)
    {
        var button = MakeButton(text, color);
        button.Click += (_, _) => action();
        return button;
    }

    private Button MakeActionButton(string text, Color color, Func<Task> action)
    {
        var button = MakeButton(text, color);
        button.Click += async (_, _) => await action();
        return button;
    }

    private static void AddActionButtons(FlowLayoutPanel parent, params Button[] buttons)
    {
        var row = new FlowLayoutPanel { Width = parent.ClientSize.Width, Height = 42, FlowDirection = FlowDirection.LeftToRight, WrapContents = false, BackColor = Surface, Margin = Padding.Empty };
        parent.SizeChanged += (_, _) => row.Width = parent.ClientSize.Width;
        foreach (var button in buttons) { button.Margin = new Padding(0, 0, 8, 0); row.Controls.Add(button); }
        parent.Controls.Add(row);
    }

    private static void AddFieldRow(FlowLayoutPanel body, string labelText, Control editor, Button action)
    {
        var row = new Panel { Width = body.ClientSize.Width, Height = 36, BackColor = Surface, Margin = new Padding(0, 1, 0, 3) };
        body.SizeChanged += (_, _) => row.Width = body.ClientSize.Width;
        var label = MakeLabel(labelText, 9, FontStyle.Regular, MutedText); label.Location = new Point(0, 9); label.Size = new Size(145, 20); row.Controls.Add(label);
        editor.Location = new Point(148, 2); editor.Height = 30; editor.Anchor = AnchorStyles.Left | AnchorStyles.Right | AnchorStyles.Top; editor.Width = 550; row.Controls.Add(editor);
        action.Location = new Point(710, 0); action.Anchor = AnchorStyles.Top | AnchorStyles.Right; row.Controls.Add(action);
        row.Resize += (_, _) => { editor.Width = Math.Max(180, row.ClientSize.Width - 250); action.Left = row.ClientSize.Width - action.Width; };
        body.Controls.Add(row);
    }

    private static void DrawCardBorder(object? sender, PaintEventArgs e)
    {
        if (sender is not Control control) return;
        using var pen = new Pen(Border);
        e.Graphics.SmoothingMode = SmoothingMode.AntiAlias;
        e.Graphics.DrawRectangle(pen, 0, 0, control.Width - 1, control.Height - 1);
    }

    private static Label MakeLabel(string text, float size, FontStyle style, Color color) => new()
    {
        Text = text,
        AutoSize = true,
        BackColor = Color.Transparent,
        ForeColor = color,
        Font = new Font("Segoe UI", size, style, GraphicsUnit.Point)
    };

    private static TextBox MakeTextBox(string text) => new()
    {
        Text = text,
        BorderStyle = BorderStyle.FixedSingle,
        BackColor = SurfaceRaised,
        ForeColor = PrimaryText,
        Font = new Font("Segoe UI", 9.5f),
        Height = 28
    };

    private static RichTextBox MakeLogBox(int height) => new()
    {
        Width = 920,
        Height = height,
        ReadOnly = true,
        BackColor = Color.FromArgb(9, 14, 23),
        ForeColor = Color.FromArgb(195, 211, 230),
        BorderStyle = BorderStyle.FixedSingle,
        Font = new Font("Cascadia Mono", 8.5f),
        DetectUrls = true,
        WordWrap = false
    };

    private static Button MakeButton(string text, Color backColor)
    {
        var button = new Button
        {
            Text = text,
            AutoSize = true,
            MinimumSize = new Size(105, 34),
            Height = 34,
            FlatStyle = FlatStyle.Flat,
            BackColor = backColor,
            ForeColor = backColor == Good ? Canvas : PrimaryText,
            Font = new Font("Segoe UI", 9, FontStyle.Bold),
            Cursor = Cursors.Hand,
            Padding = new Padding(8, 0, 8, 0),
            Margin = new Padding(0)
        };
        button.FlatAppearance.BorderColor = Border;
        button.FlatAppearance.BorderSize = 1;
        button.FlatAppearance.MouseOverBackColor = Color.FromArgb(Math.Min(backColor.R + 13, 255), Math.Min(backColor.G + 13, 255), Math.Min(backColor.B + 13, 255));
        return button;
    }

    private static Button MakeNavButton(string text) => new()
    {
        Text = text,
        TextAlign = ContentAlignment.MiddleLeft,
        Padding = new Padding(14, 0, 0, 0),
        Size = new Size(195, 42),
        FlatStyle = FlatStyle.Flat,
        BackColor = Sidebar,
        ForeColor = MutedText,
        Font = new Font("Segoe UI", 9.5f, FontStyle.Bold),
        Cursor = Cursors.Hand
    };

    private sealed record ModItem(string Name, string Path)
    {
        public override string ToString() => Name;
    }
}
