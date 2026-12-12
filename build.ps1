$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
New-Item -ItemType Directory -Force .deps,build | Out-Null
$paths = foreach ($item in (Get-Content dependencies.json -Raw | ConvertFrom-Json)) {
    $file = Join-Path .deps $item.file
    if (!(Test-Path $file)) {
        Invoke-WebRequest -Uri $item.url -OutFile $file -UseBasicParsing
    }
    if ((Get-FileHash $file -Algorithm SHA256).Hash -ne $item.sha256) {
        throw "Checksum mismatch for $file"
    }
    $file
}

function Get-SdkSource($folder, $repo, $tag, $revision, $includes) {
    if (!(Test-Path $folder)) {
        git clone --depth 1 --filter=blob:none --sparse --branch $tag $repo $folder
        if ($LASTEXITCODE) {throw "Clone failed for $repo"}
        git -C $folder sparse-checkout set @includes
        if ($LASTEXITCODE) {throw "Checkout failed for $repo"}
    }
    if ((git -C $folder rev-parse HEAD) -ne $revision) {throw "Wrong revision for $folder"}
}
Get-SdkSource .deps/ffx https://github.com/GPUOpen-LibrariesAndSDKs/FidelityFX-SDK.git v1.1.4 c6efa6bf7f2027b3ec94f28578bb5965eabb9e55 @('ffx-api/include','PrebuiltSignedDLL')
Get-SdkSource .deps/dlss https://github.com/NVIDIA/DLSS.git v310.9.1 374959484e79a640feaba44c93ac8cfb0a03f5b5 @('include','lib/Windows_x86_64/x64')
$env:FFX_SDK="$PWD\.deps\ffx"
$env:DLSS_SDK="$PWD\.deps\dlss"
$env:VULKAN_HEADERS=$env:VULKAN_SDK
$runtime="$env:FFX_SDK\PrebuiltSignedDLL\amd_fidelityfx_vk.dll"
if ((Get-AuthenticodeSignature $runtime).Status -ne 'Valid') {throw 'AMD runtime signature invalid'}
$stage = Join-Path build ([Guid]::NewGuid().ToString())
New-Item -ItemType Directory "$stage/main/natives/windows-x64" -Force | Out-Null
try {
    foreach ($lib in 'loader','api') {
        jar xf ".deps/$lib.jar" -C $stage META-INF/jars
        if ($LASTEXITCODE) {throw 'Nested library extraction failed'}
    }
    $cp = ($paths -join ';') + ";$stage/META-INF/jars/*"
    javac --release 25 -proc:none -cp $cp -d "$stage/main" (Get-ChildItem port/main/java -Recurse -Filter *.java).FullName
    if ($LASTEXITCODE) {throw 'Java compilation failed'}
    javac --release 25 -proc:none -cp "$stage/main;$cp" -d "$stage/test" tests/OfflineTest.java
    if ($LASTEXITCODE) {throw 'Test compilation failed'}
    java --enable-native-access=ALL-UNNAMED -ea -cp "$stage/test;$stage/main;$cp" dev.fsrcraft.OfflineTest
    if ($LASTEXITCODE) {throw 'Offline tests failed'}
    python tests/targets.py
    if ($LASTEXITCODE) {throw 'Mixin target checks failed'}
    ./port/tools/build_native.bat "$PWD\$stage\native"
    if ($LASTEXITCODE) {throw 'Native compilation failed'}
    Copy-Item "$stage/native/dlss_bridge.dll",$runtime "$stage/main/natives/windows-x64"
    jar --create --file build/FSRCraft-26.4.jar -C "$stage/main" . -C port/main/resources .
    if ($LASTEXITCODE) {throw 'Packaging failed'}
    python tests/package_check.py "$stage/native/exports.txt"
    if ($LASTEXITCODE) {throw 'Archive check failed'}
} finally {
    if ((Test-Path $stage) -and (Resolve-Path $stage).Path.StartsWith("$PSScriptRoot\build\")) {
        Remove-Item -LiteralPath $stage -Force -Recurse
    }
}

