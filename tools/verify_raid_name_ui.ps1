# Run after :desktop:release. All temporary saves, preferences and profiles stay under ._tmp_checks.
param([string]$Jar,[switch]$VersionCheck)
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
if (!$Jar) {
    $Jar = Get-ChildItem -LiteralPath (Join-Path $root 'desktop/build/libs') -Filter '*.jar' |
        Sort-Object LastWriteTime -Descending | Select-Object -First 1 -ExpandProperty FullName
}
$jarPath = (Resolve-Path -LiteralPath $Jar).Path
$work = Join-Path $root ('._tmp_checks/raid-name-' + [guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $work | Out-Null
$jdk = Join-Path $env:JAVA_HOME 'bin'
& (Join-Path $jdk 'javac.exe') -encoding UTF-8 -cp $jarPath -d $work (Join-Path $PSScriptRoot 'RaidNameUiCheck.java')
if ($LASTEXITCODE) { throw 'UI fixture compilation failed' }
foreach ($mode in 'wide','portrait','narrow') {
    $dir = New-Item -ItemType Directory (Join-Path $work "ui-$mode")
    Push-Location $dir
    try {
        $extra = @()
        if ($VersionCheck) { $extra += '--version' }
        & (Join-Path $jdk 'java.exe') "-Djava.io.tmpdir=$dir" "-Duser.home=$dir" -cp "$work;$jarPath" RaidNameUiCheck $mode @extra
        if ($LASTEXITCODE) { throw "UI regression failed on $mode" }
    } finally { Pop-Location }
}
