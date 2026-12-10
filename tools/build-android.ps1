param(
    [string]$JavaHome,
    [string]$AndroidSdk
)

$ErrorActionPreference = "Stop"
$project = Split-Path $PSScriptRoot -Parent
$toolchain = Join-Path $env:LOCALAPPDATA "Temp\opencode\baglama-akort-toolchain"

if (-not $JavaHome) {
    $JavaHome = $env:JAVA_HOME
    if (-not $JavaHome) {
        $JavaHome = Join-Path $toolchain "zulu17.70.201-ca-jdk17.0.21.1-win_x64"
    }
}
if (-not $AndroidSdk) {
    $AndroidSdk = $env:ANDROID_HOME
    if (-not $AndroidSdk) { $AndroidSdk = Join-Path $toolchain "sdk" }
}
if (-not (Test-Path (Join-Path $JavaHome "bin\java.exe"))) {
    throw "JDK 17 bulunamadi. -JavaHome belirtin veya bootstrap_android.py calistirin."
}
if (-not (Test-Path (Join-Path $AndroidSdk "platforms\android-36\android.jar"))) {
    throw "Android SDK 36 bulunamadi. -AndroidSdk belirtin veya bootstrap_android.py calistirin."
}

$env:JAVA_HOME = $JavaHome
$env:ANDROID_HOME = $AndroidSdk
$build = Join-Path $env:LOCALAPPDATA ("Temp\opencode\baglama-akort-build-" + [Guid]::NewGuid().ToString("N"))
New-Item -ItemType Directory -Path $build | Out-Null
foreach ($name in @("settings.gradle.kts", "build.gradle.kts", "gradle.properties", "app")) {
    if ($name -eq "app") {
        New-Item -ItemType Directory -Path (Join-Path $build "app") | Out-Null
        Copy-Item (Join-Path $project "app\src") (Join-Path $build "app\src") -Recurse
        Copy-Item (Join-Path $project "app\build.gradle.kts") (Join-Path $build "app")
        Copy-Item (Join-Path $project "app\proguard-rules.pro") (Join-Path $build "app")
    } else {
        Copy-Item (Join-Path $project $name) $build
    }
}
# Build outside OneDrive and non-ASCII paths; source files remain untouched.
$sdkLine = "sdk.dir=" + $AndroidSdk.Replace("\", "/").Replace(":", "\:")
[IO.File]::WriteAllText((Join-Path $build "local.properties"), $sdkLine)
$wrapper = Join-Path $project "gradlew.bat"
if (Test-Path $wrapper) {
    Copy-Item (Join-Path $project "gradle") $build -Recurse
    Copy-Item $wrapper $build
    Copy-Item (Join-Path $project "gradlew") $build
    $gradle = Join-Path $build "gradlew.bat"
} else {
    $gradle = Get-ChildItem (Join-Path $HOME ".gradle\wrapper\dists\gradle-8.14.5-bin") -Filter "gradle.bat" -Recurse |
        Select-Object -First 1 -ExpandProperty FullName
    if (-not $gradle) { throw "Once Gradle 8.14.5 kurun veya Android Studio kullanin." }
}

Write-Output "Build directory: $build"
& $gradle -p $build --no-daemon --console=plain wrapper testDebugUnitTest assembleDebug lintDebug
if ($LASTEXITCODE -ne 0) { throw "Android build failed: $LASTEXITCODE" }

foreach ($name in @("gradlew", "gradlew.bat", "gradle")) {
    Copy-Item (Join-Path $build $name) $project -Recurse -Force
}
$dist = Join-Path $project "dist"
New-Item -ItemType Directory -Path $dist -Force | Out-Null
Copy-Item (Join-Path $build "app\build\outputs\apk\debug\app-debug.apk") (Join-Path $dist "Baglama-Akort.apk") -Force
$testResults = Join-Path $dist "test-results"
New-Item -ItemType Directory -Path $testResults -Force | Out-Null
Copy-Item (Join-Path $build "app\build\test-results\testDebugUnitTest\*.xml") $testResults -Force
Copy-Item (Join-Path $build "app\build\reports\lint-results-debug.html") (Join-Path $dist "lint-results.html") -Force
Write-Output "APK ready: $dist\Baglama-Akort.apk"
