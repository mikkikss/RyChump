param(
    [string]$OutDir = "..\app\src\main\jniLibs",
    [string[]]$Abis = @("arm64-v8a", "armeabi-v7a"),
    [string]$NdkPath = "$env:LOCALAPPDATA\Android\Sdk\ndk\29.0.14206865",
    [int]$Api = 26,
    [switch]$ForceStable
)

$ErrorActionPreference = "Stop"
$coreDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$tc = Join-Path $NdkPath "toolchains\llvm\prebuilt\windows-x86_64\bin"

if (!(Test-Path $tc)) {
    throw "Android NDK LLVM toolchain not found at: $tc"
}

$env:PATH = "$env:USERPROFILE\.cargo\bin;$tc;$env:PATH"
$hasNightly = $false
if (-not $ForceStable) {
    try {
        $sysroot = (& rustup run nightly rustc --print sysroot 2>$null).Trim()
        if ($LASTEXITCODE -eq 0 -and $sysroot -and (Test-Path (Join-Path $sysroot "lib\rustlib\src\rust\library"))) {
            $hasNightly = $true
        }
    } catch {
        $hasNightly = $false
    }
}

Push-Location $coreDir
try {
    foreach ($abi in $Abis) {
        switch ($abi) {
            "arm64-v8a" {
                $target = "aarch64-linux-android"
                $clang = "aarch64-linux-android$Api-clang.cmd"
            }
            "armeabi-v7a" {
                $target = "armv7-linux-androideabi"
                $clang = "armv7a-linux-androideabi$Api-clang.cmd"
            }
            "x86_64" {
                $target = "x86_64-linux-android"
                $clang = "x86_64-linux-android$Api-clang.cmd"
            }
            default {
                throw "Unsupported ABI: $abi"
            }
        }

        $targetUpper = ($target -replace "-", "_").ToUpperInvariant()
        $targetLower = $target -replace "-", "_"
        $clangPath = Join-Path $tc $clang
        $arPath = Join-Path $tc "llvm-ar.exe"

        Set-Item -Path "env:CC_$targetLower" -Value $clangPath
        Set-Item -Path "env:AR_$targetLower" -Value $arPath
        Set-Item -Path "env:CARGO_TARGET_${targetUpper}_LINKER" -Value $clangPath

        $linkFlags = "-C link-arg=-Wl,-z,max-page-size=16384 -C link-arg=-Wl,--icf=all -C link-arg=-Wl,--pack-dyn-relocs=android"
        $built = $false

        if ($hasNightly) {
            Write-Host "Building $abi ($target) with nightly + -Zbuild-std..."
            Set-Item -Path "env:CARGO_TARGET_${targetUpper}_RUSTFLAGS" -Value "$linkFlags -Zlocation-detail=none -C force-unwind-tables=no -Zunstable-options -Cpanic=immediate-abort"
            & cargo +nightly build --release -p rv-android --features plugins --target $target "-Zbuild-std=std,panic_abort"
            if ($LASTEXITCODE -eq 0) {
                $built = $true
            } else {
                Write-Warning "Nightly build failed for $abi (exit $LASTEXITCODE); falling back to stable..."
            }
        }

        if (-not $built) {
            Write-Host "Building $abi ($target) with stable..."
            Set-Item -Path "env:CARGO_TARGET_${targetUpper}_RUSTFLAGS" -Value $linkFlags
            & cargo build --release -p rv-android --features plugins --target $target
            if ($LASTEXITCODE -ne 0) {
                throw "Cargo build failed for $abi with exit code $LASTEXITCODE"
            }
        }

        $destDir = Join-Path $coreDir (Join-Path $OutDir $abi)
        New-Item -ItemType Directory -Force -Path $destDir | Out-Null
        Get-ChildItem -Path $destDir -Filter "*.so" -ErrorAction SilentlyContinue | Remove-Item -Force
        $soSrc = Join-Path $coreDir "target\$target\release\librynet.so"
        $soDst = Join-Path $destDir "librynet.so"
        Copy-Item -Path $soSrc -Destination $soDst -Force
        $size = (Get-Item $soDst).Length
        Write-Host "Built $abi -> $soDst ($size bytes)"
    }
} finally {
    Pop-Location
}
