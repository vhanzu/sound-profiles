# Builds SoundProfiles.apk with the Android SDK tools directly (no Gradle needed).
# Usage: .\build.ps1            build only
#        .\build.ps1 -Install   build, then install on the connected phone
param([switch]$Install)
$ErrorActionPreference = 'Stop'

$sdk = @($env:ANDROID_HOME, "${env:ProgramFiles(x86)}\Android\android-sdk", "$env:LOCALAPPDATA\Android\Sdk") |
    Where-Object { $_ -and (Test-Path "$_\build-tools") } | Select-Object -First 1
if (-not $sdk) { throw 'Android SDK not found. Set ANDROID_HOME.' }

$jdk = @($env:JAVA_HOME) + @(Get-ChildItem "$env:ProgramFiles\Android\openjdk" -Directory -ErrorAction SilentlyContinue | ForEach-Object FullName) |
    Where-Object { $_ -and (Test-Path "$_\bin\javac.exe") } | Select-Object -First 1
if (-not $jdk) { throw 'JDK not found. Set JAVA_HOME.' }

$tools      = "$sdk\build-tools\36.0.0"
$androidJar = "$sdk\platforms\android-36\android.jar"
$src        = "$PSScriptRoot\app\src\main"
$out        = "$PSScriptRoot\build"
$apk        = "$PSScriptRoot\SoundProfiles.apk"
$keystore   = "$PSScriptRoot\debug.keystore"

function Invoke-Tool([string]$exe, [string[]]$arguments) {
    & $exe @arguments
    if ($LASTEXITCODE -ne 0) { throw "$(Split-Path $exe -Leaf) failed with exit code $LASTEXITCODE" }
}

if (Test-Path $out) { Remove-Item $out -Recurse -Force }
New-Item -ItemType Directory "$out\gen", "$out\classes", "$out\dex" | Out-Null

# Resources and manifest
Invoke-Tool "$tools\aapt2.exe" @('compile', '--dir', "$src\res", '-o', "$out\res.zip")
Invoke-Tool "$tools\aapt2.exe" @('link', '-I', $androidJar, '--manifest', "$src\AndroidManifest.xml",
    '--java', "$out\gen", '-o', "$out\unsigned.apk", "$out\res.zip")

# Java -> class files -> dex
$java = @(Get-ChildItem "$src\java", "$out\gen" -Recurse -Filter *.java | ForEach-Object FullName)
Invoke-Tool "$jdk\bin\javac.exe" (@('-source', '8', '-target', '8', '-Xlint:-options', '-encoding', 'UTF-8',
    '-bootclasspath', "$androidJar;$tools\core-lambda-stubs.jar", '-d', "$out\classes") + $java)
$classes = @(Get-ChildItem "$out\classes" -Recurse -Filter *.class | ForEach-Object FullName)
Invoke-Tool "$jdk\bin\java.exe" (@('-cp', "$tools\lib\d8.jar", 'com.android.tools.r8.D8', '--release',
    '--min-api', '28', '--lib', $androidJar, '--output', "$out\dex") + $classes)
Invoke-Tool "$jdk\bin\jar.exe" @('uf', "$out\unsigned.apk", '-C', "$out\dex", 'classes.dex')

# Align and sign. Keep debug.keystore: updates only install over an app signed with the same key.
if (-not (Test-Path $keystore)) {
    Invoke-Tool "$jdk\bin\keytool.exe" @('-genkeypair', '-keystore', $keystore, '-storepass', 'android',
        '-alias', 'debug', '-keyalg', 'RSA', '-keysize', '2048', '-validity', '10000', '-dname', 'CN=Android Debug')
}
Invoke-Tool "$tools\zipalign.exe" @('-f', '4', "$out\unsigned.apk", "$out\aligned.apk")
Invoke-Tool "$jdk\bin\java.exe" @('-jar', "$tools\lib\apksigner.jar", 'sign', '--v4-signing-enabled', 'false', '--ks', $keystore,
    '--ks-pass', 'pass:android', '--out', $apk, "$out\aligned.apk")
Write-Host "Built $apk"

if ($Install) { Invoke-Tool "$sdk\platform-tools\adb.exe" @('install', '-r', $apk) }
