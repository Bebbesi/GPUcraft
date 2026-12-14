param(
    [int]$MaxMemGB = 4,
    [int]$Port = 25569,
    [string]$World = "",
    [string]$AotCache = "",
    [switch]$Background
)

$ErrorActionPreference = "Stop"
$ScriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$Cfg = Get-Content (Join-Path $ScriptDir "platform.json") -Raw | ConvertFrom-Json

$JavaExe = Join-Path $Cfg.jdk.install_dir "bin\java.exe"
$ServerDir = Join-Path $Cfg.runtime_dir "server"
$WinArgsFile = Join-Path $ServerDir "libraries\net\neoforged\neoforge\$($Cfg.neoforge_version)\win_args.txt"

if (-not (Test-Path $JavaExe)) {
    throw "JDK 25 not found at $JavaExe. Run bootstrap.ps1 first."
}
if (-not (Test-Path $WinArgsFile)) {
    throw "NeoForge win_args.txt not found at $WinArgsFile. Run bootstrap.ps1 first."
}

$argsList = @(
    "-Xms1G"
    "-Xmx${MaxMemGB}G"
    # Java 25 LTS optimizations (verified supported on Temurin 25.0.5.1+2-LTS)
    "-XX:+UseCompactObjectHeaders"
    "-XX:+UseG1GC"
    "-XX:MaxGCPauseMillis=100"
    "-XX:+UseStringDeduplication"
    "-XX:+DisableExplicitGC"
    "-Dfile.encoding=UTF-8"
    "-Dneoforge.readTimeout=300"
)
if ($AotCache -and (Test-Path $AotCache)) {
    $argsList += "-XX:AOTCache=$AotCache"
}
$argsList += @(
    "@libraries/net/neoforged/neoforge/$($Cfg.neoforge_version)/win_args.txt"
    "nogui"
    "--port"
    "$Port"
)
if ($World) {
    $argsList += @("--world", $World)
}

if ($Background) {
    $stdoutLog = Join-Path $ServerDir "stdout.log"
    $stderrLog = Join-Path $ServerDir "stderr.log"
    $proc = Start-Process -FilePath $JavaExe -ArgumentList $argsList -WorkingDirectory $ServerDir -RedirectStandardOutput $stdoutLog -RedirectStandardError $stderrLog -PassThru -WindowStyle Hidden
    Write-Host "[platform] Started MC 26.4 / NeoForge $($Cfg.neoforge_version) server PID=$($proc.Id)"
    Write-Host "[platform] Logs: $stdoutLog / $stderrLog"
    return $proc
} else {
    Push-Location $ServerDir
    try {
        & $JavaExe @argsList
    } finally {
        Pop-Location
    }
}
