param(
    [int]$MaxMemGB = 4,
    [string]$Username = "Dev26",
    [switch]$GraphicsApiVulkan = $true
)

$ErrorActionPreference = "Stop"
$ScriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$Cfg = Get-Content (Join-Path $ScriptDir "platform.json") -Raw | ConvertFrom-Json

$JavaExe = Join-Path $Cfg.jdk.install_dir "bin\java.exe"
$ClientDir = Join-Path $Cfg.runtime_dir "client"
$ClientGradleDir = Join-Path $ScriptDir "client-harness"

if (-not (Test-Path $JavaExe)) {
    throw "JDK 25 not found at $JavaExe. Run bootstrap.ps1 first."
}
if (-not (Test-Path $ClientGradleDir)) {
    throw "Client harness not found at $ClientGradleDir"
}

$env:JAVA_HOME = $Cfg.jdk.install_dir
$env:PATH = "$($Cfg.jdk.install_dir)\bin;$env:PATH"
$env:GRADLE_USER_HOME = "C:\Users\SHC\Desktop\bebbe\_build\gradle-home"

New-Item -ItemType Directory -Force -Path $ClientDir | Out-Null

# Ensure options.txt prefers native Vulkan if requested (MC 26.4)
$optionsPath = Join-Path $ClientDir "options.txt"
if ($GraphicsApiVulkan -and -not (Test-Path $optionsPath)) {
    @("onboardAccessibility:false") | Set-Content -Path $optionsPath -Encoding ASCII
}

Write-Host "[platform] Launching empty MC $($Cfg.minecraft) / NeoForge $($Cfg.neoforge_version) client (user=$Username, Xmx=${MaxMemGB}G) with Java 25..."
Push-Location $ClientGradleDir
try {
    & (Join-Path $ClientGradleDir "gradlew.bat") runClient --no-daemon "-Dorg.gradle.java.home=$($Cfg.jdk.install_dir)" "-Poalgo.maxMemGB=$MaxMemGB" "-Poalgo.username=$Username"
} finally {
    Pop-Location
}
