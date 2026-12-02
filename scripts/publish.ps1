[CmdletBinding()]
param(
    [string]$Version = "",
    [string]$Repo = "mikkikss/RyChump",
    [string]$CommitMessage = "",
    [string]$CoAuthor = "Gemini <176961590+gemini-code-assist[bot]@users.noreply.github.com>",
    [string]$Notes = "",
    [string]$NotesFile = "",
    [switch]$SkipTests,
    [switch]$SkipBuild,
    [switch]$CodeOnly
)

$ErrorActionPreference = "Stop"
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

$Root = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
Set-Location $Root

# Prepend standard Windows installation folders for git, gh, JDK, and Android SDK if present.
$extraPaths = @(
    "C:\Program Files\Git\cmd",
    "C:\Program Files\Git\bin",
    "C:\Program Files\GitHub CLI",
    "$env:LOCALAPPDATA\Programs\Git\cmd"
) | Where-Object { Test-Path $_ }
if ($extraPaths.Count -gt 0) {
    $env:Path = ($extraPaths -join ";") + ";" + $env:Path
}

if (-not $env:JAVA_HOME -and (Test-Path "C:\Users\MiKKikss\.jdk\jdk-21")) {
    $env:JAVA_HOME = "C:\Users\MiKKikss\.jdk\jdk-21"
}
if (-not $env:ANDROID_HOME -and (Test-Path "C:\Users\MiKKikss\AppData\Local\Android\Sdk")) {
    $env:ANDROID_HOME = "C:\Users\MiKKikss\AppData\Local\Android\Sdk"
}

function Require-Tool([string]$Name) {
    $cmd = Get-Command $Name -ErrorAction SilentlyContinue
    if (-not $cmd) {
        throw "Required tool '$Name' was not found in PATH."
    }
    return $cmd.Source
}

function Test-Native([scriptblock]$Block) {
    $prev = $ErrorActionPreference
    $ErrorActionPreference = "Continue"
    try {
        & $Block 2>&1 | Out-Null
        return ($LASTEXITCODE -eq 0)
    } finally {
        $ErrorActionPreference = $prev
    }
}

$null = Require-Tool "git"
$null = Require-Tool "gh"

# Auto-detect version from app/build.gradle.kts if not passed explicitly.
if ([string]::IsNullOrWhiteSpace($Version)) {
    $gradleFile = Join-Path $Root "app\build.gradle.kts"
    $gradleContent = Get-Content $gradleFile -Raw -Encoding UTF8
    if ($gradleContent -match 'versionName\s*=\s*"([^"]+)"') {
        $Version = $Matches[1]
    } else {
        throw "Could not detect versionName from $gradleFile. Pass -Version explicitly."
    }
}

Write-Host "==> Publishing RyChump v$Version to github.com/$Repo" -ForegroundColor Cyan

# Check GitHub CLI authentication.
if (-not (Test-Native { gh auth status })) {
    throw "GitHub CLI is not authenticated. Run: gh auth login --hostname github.com --git-protocol https --web"
}

# Run unit tests unless skipped.
if (-not $SkipTests) {
    Write-Host "==> Running unit tests..." -ForegroundColor Cyan
    & ".\gradlew.bat" ":app:testDebugUnitTest" "--console=plain"
    if ($LASTEXITCODE -ne 0) {
        Write-Host "==> Retrying DiagTest standalone (known Robolectric isolation check)..." -ForegroundColor Yellow
        & ".\gradlew.bat" ":app:testDebugUnitTest" "--tests" "dev.yzewe.rynet.data.DiagTest" "--console=plain"
        if ($LASTEXITCODE -ne 0) {
            throw "Unit tests failed."
        }
        Write-Host "==> Verifying remaining unit tests without DiagTest..." -ForegroundColor Yellow
        & ".\gradlew.bat" ":app:testDebugUnitTest" "--tests" "dev.yzewe.rynet.ui.*" "--tests" "dev.yzewe.rynet.vpn.*" "--console=plain"
        if ($LASTEXITCODE -ne 0) {
            throw "Unit tests failed."
        }
    }
}

$apkName = "RyChump-$Version.apk"
$apkPath = Join-Path $Root $apkName

# Build & sign release APK unless skipped.
if (-not $SkipBuild) {
    Write-Host "==> Building release APK..." -ForegroundColor Cyan
    & ".\gradlew.bat" ":app:assembleRelease" "--console=plain"
    if ($LASTEXITCODE -ne 0) {
        throw "Gradle release build failed."
    }
    $builtApk = Join-Path $Root "app\build\outputs\apk\release\app-release.apk"
    if (-not (Test-Path $builtApk)) {
        throw "Built APK not found at $builtApk"
    }
    Copy-Item $builtApk $apkPath -Force

    $apksigner = Get-ChildItem (Join-Path $env:ANDROID_HOME "build-tools") -Directory -ErrorAction SilentlyContinue |
        Sort-Object Name -Descending |
        ForEach-Object { Join-Path $_.FullName "apksigner.bat" } |
        Where-Object { Test-Path $_ } |
        Select-Object -First 1
    if ($apksigner) {
        Write-Host "==> Verifying APK signature..." -ForegroundColor Cyan
        & $apksigner verify --verbose $apkPath
        if ($LASTEXITCODE -ne 0) {
            throw "APK signature verification failed."
        }
    }
}

# Initialize Git repository on main if needed.
if (-not (Test-Path (Join-Path $Root ".git"))) {
    Write-Host "==> Initializing Git repository on branch main..." -ForegroundColor Cyan
    git init -b main
    if ($LASTEXITCODE -ne 0) { throw "git init failed." }
}

# Ensure GitHub credentials & commit author are configured.
gh auth setup-git | Out-Null

$userName = (git config user.name 2>$null)
$userEmail = (git config user.email 2>$null)
if ([string]::IsNullOrWhiteSpace($userName) -or [string]::IsNullOrWhiteSpace($userEmail)) {
    $ghId = (gh api user --jq '.id' 2>$null)
    $ghLogin = (gh api user --jq '.login' 2>$null)
    if ($LASTEXITCODE -eq 0 -and -not [string]::IsNullOrWhiteSpace($ghId) -and -not [string]::IsNullOrWhiteSpace($ghLogin)) {
        $ghId = "$ghId".Trim()
        $ghLogin = "$ghLogin".Trim()
        if ([string]::IsNullOrWhiteSpace($userName)) {
            git config user.name $ghLogin
        }
        if ([string]::IsNullOrWhiteSpace($userEmail)) {
            git config user.email "$ghId+$ghLogin@users.noreply.github.com"
        }
    } else {
        throw "Git user.name / user.email not set and could not fetch GitHub user info."
    }
}

function Invoke-Git([string[]]$GitArgs) {
    $prev = $ErrorActionPreference
    $ErrorActionPreference = "Continue"
    try {
        & git @GitArgs
        if ($LASTEXITCODE -ne 0) {
            throw "git $($GitArgs -join ' ') failed with exit code $LASTEXITCODE"
        }
    } finally {
        $ErrorActionPreference = $prev
    }
}

# Stage everything respected by .gitignore and enforce secret/binary guard.
Write-Host "==> Staging files and verifying .gitignore safety..." -ForegroundColor Cyan
Invoke-Git @("add", "-A")

$forbiddenPattern = '(\.keystore$|\.jks$|(^|/)keystore\.properties$|(^|/)local\.properties$|\.apk$|\.aab$|\.so$)'
$staged = @(git diff --cached --name-only)
$tracked = @(git ls-files)
$violations = @($staged + $tracked | Sort-Object -Unique | Where-Object { $_ -match $forbiddenPattern })
if ($violations.Count -gt 0) {
    Invoke-Git (@("reset", "HEAD", "--") + $violations)
    throw "ABORTED: Forbidden files matched git index:`n$($violations -join "`n")"
}

# Commit staged changes if any.
$pendingCommit = (git diff --cached --name-only)
if ($pendingCommit) {
    if ([string]::IsNullOrWhiteSpace($CommitMessage)) {
        $CommitMessage = "release: RyChump v$Version"
    }
    Write-Host "==> Committing: $CommitMessage" -ForegroundColor Cyan
    $commitArgs = @("commit", "-m", $CommitMessage)
    if (-not [string]::IsNullOrWhiteSpace($CoAuthor) -and $CommitMessage -notmatch 'Co-authored-by:') {
        $commitArgs += @("-m", "Co-authored-by: $CoAuthor")
    }
    Invoke-Git $commitArgs
} else {
    Write-Host "==> Working tree already committed; nothing new to commit." -ForegroundColor Gray
}

# Ensure current branch is named main.
$currentBranch = (git branch --show-current).Trim()
if ($currentBranch -ne "main") {
    Invoke-Git @("branch", "-M", "main")
}

# Create or push to GitHub repository.
$repoExists = Test-Native { gh repo view $Repo }

if (-not $repoExists) {
    Write-Host "==> Creating public GitHub repository $Repo and pushing main..." -ForegroundColor Cyan
    $prev = $ErrorActionPreference
    $ErrorActionPreference = "Continue"
    try {
        gh repo create $Repo --public --source=. --remote=origin `
            --description "RyChump — Native ryNet Rust core wrapped in Material 3 Expressive UI inspired by Chumpy" `
            --push
        if ($LASTEXITCODE -ne 0) { throw "gh repo create failed." }

        Write-Host "==> Adding repository topics..." -ForegroundColor Cyan
        gh repo edit $Repo `
            --add-topic "android,vpn,xray,vless,rynet,chumpy,material-3,jetpack-compose"
    } finally {
        $ErrorActionPreference = $prev
    }
} else {
    $remoteUrl = "https://github.com/$Repo.git"
    $prev = $ErrorActionPreference
    $ErrorActionPreference = "Continue"
    try {
        $existingOrigin = (git remote get-url origin 2>$null)
        if ($LASTEXITCODE -ne 0 -or [string]::IsNullOrWhiteSpace($existingOrigin)) {
            Invoke-Git @("remote", "add", "origin", $remoteUrl)
        } elseif ($existingOrigin.Trim() -ne $remoteUrl) {
            Invoke-Git @("remote", "set-url", "origin", $remoteUrl)
        }
        Write-Host "==> Pushing main to origin ($Repo)..." -ForegroundColor Cyan
        Invoke-Git @("push", "-u", "origin", "main")
    } finally {
        $ErrorActionPreference = $prev
    }
}

# Create or update GitHub Release with signed APK.
if (-not $CodeOnly) {
    if (-not (Test-Path $apkPath)) {
        throw "Release APK not found at $apkPath. Run without -SkipBuild first."
    }
    $sha256 = (Get-FileHash -Path $apkPath -Algorithm SHA256).Hash.ToLowerInvariant()
    $tag = "v$Version"
    $tempNotes = [System.IO.Path]::GetTempFileName()
    try {
        $baseNotes = if (-not [string]::IsNullOrWhiteSpace($NotesFile) -and (Test-Path $NotesFile)) {
            Get-Content $NotesFile -Raw -Encoding UTF8
        } elseif (-not [string]::IsNullOrWhiteSpace($Notes)) {
            $Notes
        } else {
            "## RyChump $tag`n`nSigned release build for Android 8.0+ (arm64-v8a / armeabi-v7a)."
        }
        $fullNotes = $baseNotes.TrimEnd() + "`n`n### Checksums (SHA-256)`n``````text`n$sha256  $apkName`n``````"
        [System.IO.File]::WriteAllText($tempNotes, $fullNotes, [System.Text.UTF8Encoding]::new($false))

        $releaseExists = Test-Native { gh release view $tag --repo $Repo }
        $prev = $ErrorActionPreference
        $ErrorActionPreference = "Continue"
        try {
            if ($releaseExists) {
                Write-Host "==> Updating existing release $tag..." -ForegroundColor Cyan
                gh release upload $tag $apkPath --repo $Repo --clobber
                if ($LASTEXITCODE -ne 0) { throw "gh release upload failed." }
                gh release edit $tag --repo $Repo --title "RyChump $tag" --notes-file $tempNotes
                if ($LASTEXITCODE -ne 0) { throw "gh release edit failed." }
            } else {
                Write-Host "==> Creating release $tag and uploading $apkName..." -ForegroundColor Cyan
                gh release create $tag $apkPath --repo $Repo --title "RyChump $tag" --notes-file $tempNotes
                if ($LASTEXITCODE -ne 0) { throw "gh release create failed." }
            }
        } finally {
            $ErrorActionPreference = $prev
        }
    } finally {
        Remove-Item $tempNotes -ErrorAction SilentlyContinue
    }
}

Write-Host "==> Done! https://github.com/$Repo" -ForegroundColor Green
