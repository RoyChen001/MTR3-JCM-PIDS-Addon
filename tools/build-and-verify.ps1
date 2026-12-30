param(
    [switch]$Offline,
    [switch]$SkipBuild,
    [string]$InitScript = '',
    [string]$ExternalPacksDir = '..\00 PIDS扩展包'
)

$ErrorActionPreference = 'Stop'
$repo = Split-Path -Parent $PSScriptRoot
Set-Location $repo

if ($env:JAVA_HOME -and (Test-Path "$env:JAVA_HOME\bin\javac.exe")) {
    $javaExe = "$env:JAVA_HOME\bin\java.exe"
    $javacExe = "$env:JAVA_HOME\bin\javac.exe"
    $jarExe = "$env:JAVA_HOME\bin\jar.exe"
    $javapExe = "$env:JAVA_HOME\bin\javap.exe"
} else {
    $javaExe = (Get-Command java -ErrorAction Stop).Source
    $javacExe = (Get-Command javac -ErrorAction Stop).Source
    $jarExe = (Get-Command jar -ErrorAction Stop).Source
    $javapExe = (Get-Command javap -ErrorAction Stop).Source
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
    # Clear stale Loom lock files left by interrupted runs
    $loomCache = Join-Path $env:USERPROFILE '.gradle\caches\fabric-loom'
    if (Test-Path $loomCache) {
        Get-ChildItem $loomCache -Recurse -Filter '*.lock' -ErrorAction SilentlyContinue | Remove-Item -Force
    }
    $localLoom = Join-Path $repo '.gradle\loom-cache'
    if (Test-Path $localLoom) {
        Get-ChildItem $localLoom -Recurse -Filter '*.lock' -ErrorAction SilentlyContinue | Remove-Item -Force
    }

    $gradleArgs = @(
        'build', ':common:dumpRuntimeClasspath',
        '-I', 'tools/init-pids-check.gradle',
        '--no-daemon', '--max-workers=1', '--console=plain'
    )
    if ($InitScript -ne '') {
        $gradleArgs += @('-I', $InitScript)
    }
    if ($Offline) {
        $gradleArgs += '--offline'
    }

    Write-Host '== 1. Building multi-loader jars (common + fabric + forge + Forgix) ==' -ForegroundColor Cyan
    Invoke-Native -FilePath '.\gradlew.bat' -Arguments $gradleArgs
    if ($NativeExitCode -ne 0) { throw "Gradle build failed ($NativeExitCode)" }
}

$mergedJar = 'build\MTR3-JCM-PIDS-Addon-1.20-1.0.0.jar'
if (-not (Test-Path $mergedJar)) {
    throw "Merged jar not found: $mergedJar"
}

Write-Host ''
Write-Host "== 2. Inspecting merged jar ($mergedJar) ==" -ForegroundColor Cyan
$entries = & $jarExe tf $mergedJar

$required = @(
    'fabric.mod.json',
    'META-INF/mods.toml',
    'assets/jsblock/scripts/pids_util.js',
    'assets/jsblock/scripts/builtin/pids_1a.js'
)
foreach ($req in $required) {
    if ($entries -notcontains $req) {
        throw "Missing required entry in merged jar: $req"
    }
    Write-Host "  OK  $req"
}

$fabricMixins = $entries | Where-Object { $_ -like '*jspids-fabric.mixins.json' }
$forgeMixins = $entries | Where-Object { $_ -like '*jspids-forge.mixins.json' }
if (-not $fabricMixins) { throw 'Missing Fabric mixin config in merged jar' }
if (-not $forgeMixins) { throw 'Missing Forge mixin config in merged jar' }
Write-Host "  OK  Fabric mixins json: $($fabricMixins -join ', ')"
Write-Host "  OK  Forge mixins json:  $($forgeMixins -join ', ')"

$relocatedRhino = $entries | Where-Object { $_ -like '*com/jspids/lib/org/mozilla/*' }
if (-not $relocatedRhino) { throw 'Missing relocated Rhino classes under com/jspids/lib/org/mozilla/' }
Write-Host "  OK  Relocated Rhino entries: $($relocatedRhino.Count)"

$leakedYjcm = $entries | Where-Object { $_ -match '^(fabric/|forge/)?com/jsblock/.*\.class$' }
if ($leakedYjcm) {
    throw "Proprietary YJCM classes leaked into jar: $($leakedYjcm -join ', ')"
}
Write-Host '  OK  Zero com/jsblock/ .class entries in merged jar'

Write-Host ''
Write-Host '== 3. Verifying Forgix Mixin @Mixin targets via javap -v ==' -ForegroundColor Cyan
$inspectDir = 'build\verify-mixins'
if (Test-Path $inspectDir) { Remove-Item -Recurse -Force $inspectDir }
New-Item -ItemType Directory -Force -Path $inspectDir | Out-Null

$fabricMixinClass = ($entries | Where-Object { $_ -like 'fabric/com/jspids/fabric/mixin/MixinRenderPIDSBase.class' -or $_ -like 'com/jspids/fabric/mixin/MixinRenderPIDSBase.class' } | Select-Object -First 1)
$forgeMixinClass = ($entries | Where-Object { $_ -like 'forge/com/jspids/forge/mixin/MixinRenderPIDSBase.class' -or $_ -like 'com/jspids/forge/mixin/MixinRenderPIDSBase.class' } | Select-Object -First 1)
if (-not $fabricMixinClass -or -not $forgeMixinClass) {
    throw "Could not locate MixinRenderPIDSBase in merged jar (fabric=$fabricMixinClass, forge=$forgeMixinClass)"
}

Push-Location $inspectDir
try {
    & $jarExe xf (Resolve-Path (Join-Path $repo $mergedJar)).Path $fabricMixinClass $forgeMixinClass
} finally {
    Pop-Location
}

$fabricJavap = (& $javapExe -v (Join-Path $inspectDir $fabricMixinClass)) -join "`n"
$forgeJavap = (& $javapExe -v (Join-Path $inspectDir $forgeMixinClass)) -join "`n"
if ($fabricJavap -notmatch 'fabric\.com\.jsblock\.render\.RenderPIDSBase|fabric/com/jsblock/render/RenderPIDSBase') {
    throw 'Fabric MixinRenderPIDSBase does not target fabric.com.jsblock.render.RenderPIDSBase!'
}
if ($forgeJavap -notmatch 'forge\.com\.jsblock\.render\.RenderPIDSBase|forge/com/jsblock/render/RenderPIDSBase') {
    throw 'Forge MixinRenderPIDSBase does not target forge.com.jsblock.render.RenderPIDSBase!'
}
Write-Host '  OK  Fabric MixinRenderPIDSBase -> fabric.com.jsblock.render.RenderPIDSBase'
Write-Host '  OK  Forge  MixinRenderPIDSBase -> forge.com.jsblock.render.RenderPIDSBase'

Write-Host ''
Write-Host '== 4. Relocated Rhino RegExp smoke test ==' -ForegroundColor Cyan
$fabricJar = 'fabric\build\libs\fabric-1.20-1.0.0.jar'
if (Test-Path $fabricJar) {
    $smokeDir = 'build\verify-rhino'
    New-Item -ItemType Directory -Force -Path $smokeDir | Out-Null
    $smokeSrc = Join-Path $smokeDir 'RhinoSmokeTest.java'
    $smokeCode = @'
import com.jspids.lib.org.mozilla.javascript.Context;
import com.jspids.lib.org.mozilla.javascript.Scriptable;
public class RhinoSmokeTest {
    public static void main(String[] args) {
        Context cx = Context.enter();
        cx.setOptimizationLevel(-1);
        try {
            Scriptable scope = cx.initStandardObjects();
            Object res = cx.evaluateString(scope, "/(a+)(b+)/.exec(\"aaabb\").join(\",\")", "smoke.js", 1, null);
            if (!"aaabb,aaa,bb".equals(String.valueOf(res))) {
                throw new AssertionError("Unexpected RegExp result: " + res);
            }
            System.out.println("  OK  Relocated Rhino RegExp -> " + res);
        } finally {
            Context.exit();
        }
    }
}
'@
    [System.IO.File]::WriteAllText((Resolve-Path $smokeDir).Path + '\RhinoSmokeTest.java', $smokeCode, [System.Text.UTF8Encoding]::new($false))
    Invoke-Native -FilePath $javacExe -Arguments @('-encoding', 'UTF-8', '-cp', $fabricJar, '-d', $smokeDir, $smokeSrc)
    if ($NativeExitCode -ne 0) { throw 'RhinoSmokeTest compile failed' }
    Invoke-Native -FilePath $javaExe -Arguments @('-cp', "$fabricJar;$smokeDir", 'RhinoSmokeTest')
    if ($NativeExitCode -ne 0) { throw 'RhinoSmokeTest execution failed' }
} else {
    Write-Host "  SKIP  $fabricJar not found" -ForegroundColor Yellow
}

Write-Host ''
Write-Host '== 5. Running headless PIDS & external packs checks ==' -ForegroundColor Cyan
& powershell -NoProfile -ExecutionPolicy Bypass -File 'tools\run-pids-check.ps1' -SkipBuild -ExternalPacksDir $ExternalPacksDir
if ($LASTEXITCODE -ne 0) { throw "run-pids-check.ps1 failed ($LASTEXITCODE)" }

Write-Host ''
Write-Host 'ALL BUILD AND VERIFICATION CHECKS PASSED!' -ForegroundColor Green
