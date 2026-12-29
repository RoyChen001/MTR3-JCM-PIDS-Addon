param(
    [switch]$SkipBuild,
    [string]$ExternalPacksDir = '..\00 PIDS扩展包'
)

$ErrorActionPreference = 'Stop'
$repo = Split-Path -Parent $PSScriptRoot
Set-Location $repo

# Auto-detect java/javac (prefers JAVA_HOME, falls back to PATH).
if ($env:JAVA_HOME -and (Test-Path "$env:JAVA_HOME\bin\javac.exe")) {
    $javaExe = "$env:JAVA_HOME\bin\java.exe"
    $javacExe = "$env:JAVA_HOME\bin\javac.exe"
} else {
    $javaCmd = Get-Command java -ErrorAction Stop
    $javacCmd = Get-Command javac -ErrorAction Stop
    $javaExe = $javaCmd.Source
    $javacExe = $javacCmd.Source
}

$NativeExitCode = 0
function Invoke-Native {
    param(
        [Parameter(Mandatory)][string]$FilePath,
        [string[]]$Arguments = @()
    )
    $previous = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try {
        & $FilePath @Arguments
        $script:NativeExitCode = $LASTEXITCODE
    } finally {
        $ErrorActionPreference = $previous
    }
}

if (-not $SkipBuild) {
    Write-Host '== building (:common + classpath dump) ==' -ForegroundColor Cyan
    Invoke-Native -FilePath '.\gradlew.bat' -Arguments @(
        ':common:classes', ':common:dumpRuntimeClasspath',
        '-I', 'tools/init-pids-check.gradle',
        '--no-daemon', '--console=plain'
    )
    if ($NativeExitCode -ne 0) { throw "gradle build failed ($NativeExitCode)" }
}

$classpath = (Get-Content 'common\build\runtime-classpath.txt' -Raw).Trim()
$commonClasses = (Resolve-Path 'common\build\classes\java\main').Path
$commonResources = (Resolve-Path 'common\src\main\resources').Path
$fullCp = "$commonClasses;$commonResources;$classpath"
$outDir = 'build\pids-check'
New-Item -ItemType Directory -Force -Path $outDir | Out-Null

$checkSources = Get-ChildItem -Recurse 'tools\checks' -Filter '*.java' | Select-Object -ExpandProperty FullName
Write-Host "== compiling $($checkSources.Count) check sources ==" -ForegroundColor Cyan
Invoke-Native -FilePath $javacExe -Arguments (@(
    '-nowarn', '-encoding', 'UTF-8', '-cp', $fullCp, '-d', $outDir
) + $checkSources)
if ($NativeExitCode -ne 0) { throw "javac failed ($NativeExitCode)" }

$failures = @()
$runCp = "$fullCp;$outDir"

function Run-Check([string]$label, [string]$mainClass, [string[]]$extraArgs = @()) {
    Write-Host ''
    Write-Host "== $label ($mainClass) ==" -ForegroundColor Cyan
    Invoke-Native -FilePath $javaExe -Arguments (@(
        '-Dfile.encoding=UTF-8', '-Dstdout.encoding=UTF-8',
        '-cp', $runCp, $mainClass
    ) + $extraArgs)
    if ($NativeExitCode -ne 0) { $script:failures += "$label (exit $NativeExitCode)" }
}

Run-Check 'component presets' 'com.jspids.pids.PIDSPresetCheck'
Run-Check 'pixelation sizing' 'com.jspids.pids.PixelationCheck'
Run-Check 'script sandbox' 'com.jspids.script.ScriptShutterCheck'
Run-Check 'script importer' 'com.jspids.script.ScriptImporterCheck'
Run-Check 'script file access' 'com.jspids.script.ScriptPathCheck'
Run-Check 'script canvas' 'com.jspids.script.ScriptCanvasCheck'
Run-Check 'script file storage' 'com.jspids.script.FilesCheck'
Run-Check 'script reference spelling' 'com.jspids.script.ScriptCaseCheck'
Run-Check 'script font fallback' 'com.jspids.script.ScriptFontFallbackCheck'
Run-Check 'asynchronous script execution' 'com.jspids.script.ScriptAsyncCheck'
Run-Check 'HKR terminus rule' 'com.jspids.script.ScriptHkrCheck' @('common\src\main\resources')
Run-Check 'StationData script API (fallback)' 'com.jspids.script.StationDataApiCheck'

$stationDataClasses = Join-Path (Split-Path -Parent $repo) 'StationData\common\build\classes\java\main'
if (Test-Path $stationDataClasses) {
    Write-Host ''
    Write-Host '== StationData script API (live bridge) (com.jspids.script.StationDataApiCheck) ==' -ForegroundColor Cyan
    Invoke-Native -FilePath $javaExe -Arguments @(
        '-Dfile.encoding=UTF-8', '-Dstdout.encoding=UTF-8',
        '-cp', "$runCp;$stationDataClasses", 'com.jspids.script.StationDataApiCheck', '--live'
    )
    if ($NativeExitCode -ne 0) { $script:failures += "StationData script API (live bridge) (exit $NativeExitCode)" }
}

foreach ($arrivals in @(0, 1, 2, 4)) {
    Run-Check "builtin pids_1a.js (arrivals=$arrivals)" 'com.jspids.script.ScriptApiCheck' @(
        'common\src\main\resources\assets\jsblock\scripts\builtin\pids_1a.js',
        'common\src\main\resources',
        "--arrivals=$arrivals", '--iterations=2'
    )
}

if (Test-Path $ExternalPacksDir) {
    Run-Check 'external PIDS packs' 'com.jspids.script.ExternalPacksCheck' @($ExternalPacksDir, 'common\src\main\resources')
} else {
    Write-Host "WARN: External packs directory not found at $ExternalPacksDir" -ForegroundColor Yellow
}

Write-Host ''
if ($failures.Count -eq 0) {
    Write-Host 'RESULT: ALL CHECKS PASSED' -ForegroundColor Green
    exit 0
}
Write-Host "RESULT: $($failures.Count) FAILING CHECK(S)" -ForegroundColor Red
foreach ($failure in $failures) { Write-Host "  - $failure" -ForegroundColor Red }
exit 1
