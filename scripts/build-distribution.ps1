param(
    [string]$VersionName = "0.1.0"
)

$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $PSScriptRoot
$privateDir = Join-Path $root "private"
$distDir = Join-Path $root "dist"
$keystorePath = Join-Path $privateDir "tota-release.keystore"
$propertiesPath = Join-Path $privateDir "tota-release.properties"
$unsignedApk = Join-Path $root "app\build\outputs\apk\release\app-release-unsigned.apk"
$unsignedAab = Join-Path $root "app\build\outputs\bundle\release\app-release.aab"
$signedApk = Join-Path $distDir ("TOTA-android-v{0}-signed.apk" -f $VersionName)
$signedAab = Join-Path $distDir ("TOTA-android-v{0}-signed.aab" -f $VersionName)
$alias = "tota-release"

New-Item -ItemType Directory -Force -Path $privateDir, $distDir | Out-Null

function Find-AndroidSdk {
    $sdk = "C:\Users\vehaa\AppData\Local\Android\Sdk"
    if (Test-Path $sdk) { return $sdk }
    if ($env:ANDROID_HOME -and (Test-Path $env:ANDROID_HOME)) { return $env:ANDROID_HOME }
    throw "Could not find Android SDK."
}

if (!(Test-Path $propertiesPath)) {
    $storePassword = "TOTA-" + [Guid]::NewGuid().ToString("N") + "!"
    @(
        "storePassword=$storePassword"
        "keyPassword=$storePassword"
        "keyAlias=$alias"
    ) | Set-Content -Path $propertiesPath -Encoding ASCII
}

$props = @{}
Get-Content $propertiesPath | ForEach-Object {
    if ($_ -match "^\s*([^#][^=]+)=(.*)$") {
        $props[$Matches[1].Trim()] = $Matches[2].Trim()
    }
}

if (!(Test-Path $keystorePath)) {
    keytool -genkeypair `
        -v `
        -keystore $keystorePath `
        -storepass $props.storePassword `
        -keypass $props.keyPassword `
        -alias $props.keyAlias `
        -keyalg RSA `
        -keysize 4096 `
        -validity 10000 `
        -dname "CN=TOTA Distribution, OU=Games, O=TOTA, L=Local, ST=Local, C=IN"
    if ($LASTEXITCODE -ne 0) {
        throw "keytool failed to create the release keystore."
    }
}

& (Join-Path $root "gradlew.bat") assembleRelease bundleRelease
if ($LASTEXITCODE -ne 0) {
    throw "Gradle release build failed."
}

$androidSdk = Find-AndroidSdk
$apksigner = Get-ChildItem (Join-Path $androidSdk "build-tools") -Recurse -Filter apksigner.bat |
    Sort-Object FullName -Descending |
    Select-Object -First 1

if ($null -eq $apksigner) {
    throw "Could not find apksigner.bat under the Android SDK build-tools directory."
}

& $apksigner.FullName sign `
    --ks $keystorePath `
    --ks-key-alias $props.keyAlias `
    --ks-pass ("pass:" + $props.storePassword) `
    --key-pass ("pass:" + $props.storePassword) `
    --out $signedApk `
    $unsignedApk
if ($LASTEXITCODE -ne 0) {
    throw "apksigner failed to sign the release APK."
}

& $apksigner.FullName verify --verbose --print-certs $signedApk
if ($LASTEXITCODE -ne 0) {
    throw "apksigner verification failed for the signed release APK."
}

if (!(Test-Path $unsignedAab)) {
    throw "Could not find release AAB at $unsignedAab."
}

Copy-Item -Force -Path $unsignedAab -Destination $signedAab

& jarsigner `
    -keystore $keystorePath `
    -storepass $props.storePassword `
    -keypass $props.storePassword `
    $signedAab `
    $props.keyAlias
if ($LASTEXITCODE -ne 0) {
    throw "jarsigner failed to sign the release AAB."
}

& jarsigner -verify -certs $signedAab
if ($LASTEXITCODE -ne 0) {
    throw "jarsigner verification failed for the signed release AAB."
}

Write-Host "Signed APK: $signedApk"
Write-Host "Signed AAB: $signedAab"
Write-Host "Keep this private signing key safe: $keystorePath"
