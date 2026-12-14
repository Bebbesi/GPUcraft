param(
    [switch]$SkipServerInstall,
    [switch]$ForceInstallerDownload
)

$ErrorActionPreference = "Stop"
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12

$ScriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$Cfg = Get-Content (Join-Path $ScriptDir "platform.json") -Raw | ConvertFrom-Json

$JdkDir = $Cfg.jdk.install_dir
$JavaExe = Join-Path $JdkDir "bin\java.exe"
$RuntimeDir = $Cfg.runtime_dir
$InstallerDir = Join-Path $RuntimeDir "installers"
$ServerDir = Join-Path $RuntimeDir "server"
$ClientDir = Join-Path $RuntimeDir "client"
$JarsDir = $Cfg.jars_dir

New-Item -ItemType Directory -Force -Path $InstallerDir, $ServerDir, $ClientDir, $JarsDir | Out-Null

# 1. Portable JDK 25 (no system-wide install)
if (-not (Test-Path $JavaExe)) {
    $zipPath = Join-Path (Split-Path -Parent $JdkDir) $Cfg.jdk.archive
    Write-Host "[platform] Downloading $($Cfg.jdk.release)..."
    Invoke-WebRequest -Uri $Cfg.jdk.url -OutFile $zipPath -UseBasicParsing
    $actual = (Get-FileHash -Path $zipPath -Algorithm SHA256).Hash.ToLower()
    if ($actual -ne $Cfg.jdk.sha256.ToLower()) {
        throw "JDK 25 SHA256 mismatch! expected=$($Cfg.jdk.sha256) actual=$actual"
    }
    $tmp = Join-Path (Split-Path -Parent $JdkDir) "jdk25_tmp"
    if (Test-Path $tmp) { Remove-Item -Recurse -Force $tmp }
    Expand-Archive -Path $zipPath -DestinationPath $tmp -Force
    $inner = Get-ChildItem $tmp | Select-Object -First 1
    if (Test-Path $JdkDir) { Remove-Item -Recurse -Force $JdkDir }
    Move-Item -Path $inner.FullName -Destination $JdkDir
    Remove-Item -Recurse -Force $tmp
    Remove-Item -Force $zipPath
}

Write-Host "[platform] JDK 25: $JavaExe"
& $JavaExe -version

# 2. NeoForge 26.4 installer
$installerName = "neoforge-$($Cfg.neoforge_version)-installer.jar"
$installerPath = Join-Path $InstallerDir $installerName
if ($ForceInstallerDownload -or -not (Test-Path $installerPath)) {
    Write-Host "[platform] Downloading $installerName..."
    Invoke-WebRequest -Uri $Cfg.neoforge_installer_url -OutFile $installerPath -UseBasicParsing
}
Write-Host "[platform] Installer: $installerPath ($((Get-Item $installerPath).Length) bytes)"

# 3. Install dedicated server (empty, 0 mods)
if (-not $SkipServerInstall) {
    $runBat = Join-Path $ServerDir "run.bat"
    if (-not (Test-Path $runBat)) {
        Write-Host "[platform] Installing NeoForge $($Cfg.neoforge_version) dedicated server into $ServerDir..."
        Push-Location $ServerDir
        try {
            & $JavaExe -jar $installerPath --installServer $ServerDir
            if ($LASTEXITCODE -ne 0) {
                throw "NeoForge installer failed with exit code $LASTEXITCODE"
            }
        } finally {
            Pop-Location
        }
    } else {
        Write-Host "[platform] Dedicated server already installed at $ServerDir"
    }

    # Ensure eula.txt and isolated server.properties
    Set-Content -Path (Join-Path $ServerDir "eula.txt") -Value "eula=true" -Encoding ASCII
    $propsPath = Join-Path $ServerDir "server.properties"
    if (-not (Test-Path $propsPath)) {
        @(
            "server-port=25569"
            "online-mode=false"
            "motd=OalgoCraft 26.4 Platform Test"
            "max-players=4"
            "view-distance=6"
            "simulation-distance=4"
            "enable-command-block=false"
            "spawn-protection=0"
        ) | Set-Content -Path $propsPath -Encoding ASCII
    }
    New-Item -ItemType Directory -Force -Path (Join-Path $ServerDir "mods") | Out-Null
}

Write-Host "[platform] Bootstrap complete."
