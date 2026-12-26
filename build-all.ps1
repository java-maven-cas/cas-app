<#
.SYNOPSIS
  Builds the 19 cas-app projects in order (mvn install).

.DESCRIPTION
  The projects are found next to cas-app (the folder that holds this script), so it works in any folder
  on any PC, as long as the 19 projects sit together under their repository names.

.EXAMPLE
  .\build-all.ps1                    # build all 19, with tests
  .\build-all.ps1 -SkipTests         # faster, no tests
  .\build-all.ps1 -From cas-po       # start at cas-po (e.g. after fixing a failure there)
  .\build-all.ps1 -JavaHome "C:\Program Files\Eclipse Adoptium\jdk-21.0.5.11-hotspot"   # only if it can't find JDK 21 itself
#>
param(
    [switch]$SkipTests,
    [string]$From = '',
    [string]$JavaHome = ''
)

$order = @(
    'appdriver-constant', 'appdriver-iface', 'appdriver-base', 'appdriver-agent', 'login',
    'cas-security', 'cas-sysmonitor', 'cas-core', 'cas-param', 'cas-clt', 'cas-fund',
    'cas-invx', 'cas-invx-whse', 'cas-poqt', 'cas-po', 'cas-porc', 'cas-disb', 'cas-sls', 'cas-app'
)
$root = Split-Path -Parent $PSScriptRoot

# JDK: -JavaHome if given, else JAVA_HOME if it is 21+, else the newest JDK 21+ installed in the usual folders
function Get-JavaMajor([string]$jdk) {
    $exe = Join-Path $jdk 'bin\java.exe'
    if (-not $jdk -or -not (Test-Path $exe)) { return 0 }
    $line = (& $exe -version 2>&1 | Select-Object -First 1).ToString()
    if ($line -match 'version "(\d+)') { return [int]$Matches[1] }
    return 0
}
$jdk = ''
if ($JavaHome) {
    if ((Get-JavaMajor $JavaHome) -ge 21) { $jdk = $JavaHome }
    else { Write-Host "-JavaHome is not a JDK 21 or later: $JavaHome" -ForegroundColor Red; exit 1 }
} elseif ((Get-JavaMajor $env:JAVA_HOME) -ge 21) {
    $jdk = $env:JAVA_HOME
} else {
    $found = foreach ($base in @("$env:ProgramFiles\Eclipse Adoptium", "$env:ProgramFiles\Java", "$env:ProgramFiles\Microsoft",
                                 "$env:ProgramFiles\Zulu", "$env:ProgramFiles\Amazon Corretto", "$env:ProgramFiles\BellSoft")) {
        if (Test-Path $base) {
            Get-ChildItem $base -Directory -ErrorAction SilentlyContinue | Where-Object { $_.Name -match '^(jdk|zulu|openjdk|liberica)' } |
                ForEach-Object { [pscustomobject]@{ Path = $_.FullName; Major = (Get-JavaMajor $_.FullName) } }
        }
    }
    # prefer exactly 21 (the projects' level), else the newest above it
    $pick = $found | Where-Object { $_.Major -eq 21 } | Sort-Object Path -Descending | Select-Object -First 1
    if (-not $pick) { $pick = $found | Where-Object { $_.Major -gt 21 } | Sort-Object Major -Descending | Select-Object -First 1 }
    if ($pick) { $jdk = $pick.Path }
}
if (-not $jdk) {
    Write-Host 'JDK 21 not found. Install it, or set JAVA_HOME to it, or run: .\build-all.ps1 -JavaHome "<JDK 21 folder>"' -ForegroundColor Red
    exit 1
}
$env:JAVA_HOME = $jdk
$version = (& (Join-Path $jdk 'bin\java.exe') -version 2>&1 | Select-Object -First 1).ToString()

# Maven: mvn on PATH, else MAVEN_HOME / M2_HOME
$mvn = (Get-Command mvn -ErrorAction SilentlyContinue).Source
if (-not $mvn) {
    foreach ($mavenHome in @($env:MAVEN_HOME, $env:M2_HOME)) {
        if ($mavenHome -and (Test-Path (Join-Path $mavenHome 'bin\mvn.cmd'))) { $mvn = Join-Path $mavenHome 'bin\mvn.cmd'; break }
    }
}
if (-not $mvn) {
    Write-Host 'Maven not found: add its bin folder to PATH, or set MAVEN_HOME.' -ForegroundColor Red
    exit 1
}

if ($From) {
    $i = [array]::IndexOf($order, $From)
    if ($i -lt 0) { Write-Host "Unknown project: $From" -ForegroundColor Red; exit 1 }
    $order = $order[$i..($order.Count - 1)]
}
$mvnArgs = @('-q', 'install')
if ($SkipTests) { $mvnArgs += '-DskipTests' }

Write-Host "Folder: $root"
Write-Host "Java:   $version ($jdk)"
Write-Host "Maven:  $mvn"
$start = Get-Date
foreach ($p in $order) {
    $dir = Join-Path $root $p
    if (-not (Test-Path (Join-Path $dir 'pom.xml'))) {
        Write-Host "$p not found in $root" -ForegroundColor Red
        exit 1
    }
    Write-Host "===== $p" -ForegroundColor Cyan
    Push-Location $dir
    try { & $mvn @mvnArgs; $rc = $LASTEXITCODE } finally { Pop-Location }
    if ($rc -ne 0) {
        Write-Host "$p FAILED. After fixing it, continue with:  .\build-all.ps1 -From $p" -ForegroundColor Red
        exit $rc
    }
}
Write-Host ("All {0} projects built in {1:mm\:ss}." -f $order.Count, ((Get-Date) - $start)) -ForegroundColor Green
