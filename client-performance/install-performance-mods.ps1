$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'

Write-Host 'Ancient Builders - Minecraft 1.21.1 NeoForge performance setup' -ForegroundColor Cyan
Write-Host 'This installs optional client/runtime optimizers into ONE selected NeoForge profile.'
Write-Host 'Sodium must not be installed with Embeddium or Rubidium.' -ForegroundColor Yellow

$defaultMods = Join-Path $env:APPDATA '.minecraft\mods'
$entered = Read-Host "Mods folder for your NeoForge 1.21.1 profile [$defaultMods]"
$modsDir = if ([string]::IsNullOrWhiteSpace($entered)) { $defaultMods } else { $entered.Trim('"') }

if (-not (Test-Path -LiteralPath $modsDir)) {
    New-Item -ItemType Directory -Path $modsDir -Force | Out-Null
}
$modsDir = (Resolve-Path -LiteralPath $modsDir).Path

$conflicts = Get-ChildItem -LiteralPath $modsDir -File -Filter '*.jar' -ErrorAction SilentlyContinue |
    Where-Object { $_.Name -match '(?i)(embeddium|rubidium)' }
if ($conflicts) {
    $names = ($conflicts | ForEach-Object { $_.Name }) -join ', '
    throw "Renderer conflict detected: $names. Remove Embeddium/Rubidium before installing Sodium."
}

# Each ID is a pinned Modrinth version release for Minecraft 1.21.1 + NeoForge.
$mods = @(
    @{ Name = 'Sodium'; VersionId = 'npJ9iftz'; Purpose = 'Rendering and FPS'; },
    @{ Name = 'ModernFix'; VersionId = 'ujMe59ec'; Purpose = 'Memory, loading and general fixes'; },
    @{ Name = 'FerriteCore'; VersionId = 'x7kQWVju'; Purpose = 'Memory usage optimization'; },
    @{ Name = 'ImmediatelyFast'; VersionId = 'EJzmEPZV'; Purpose = 'GUI/immediate-mode rendering'; }
)

foreach ($mod in $mods) {
    Write-Host "`nFetching $($mod.Name) metadata..." -ForegroundColor Cyan
    $metadataUrl = "https://api.modrinth.com/v2/version/$($mod.VersionId)"
    $metadata = Invoke-RestMethod -Uri $metadataUrl -Method Get -TimeoutSec 30

    if ($metadata.version_type -ne 'release' -or $metadata.game_versions -notcontains '1.21.1' -or $metadata.loaders -notcontains 'neoforge') {
        throw "$($mod.Name) metadata no longer matches the pinned 1.21.1 NeoForge release. Stop rather than installing an incompatible file."
    }
    $file = $metadata.files | Where-Object { $_.primary } | Select-Object -First 1
    if ($null -eq $file -or [string]::IsNullOrWhiteSpace($file.hashes.sha512)) {
        throw "No primary file with SHA-512 metadata found for $($mod.Name)."
    }

    $destination = Join-Path $modsDir $file.filename
    if (Test-Path -LiteralPath $destination) {
        $existingHash = (Get-FileHash -LiteralPath $destination -Algorithm SHA512).Hash.ToLowerInvariant()
        if ($existingHash -eq $file.hashes.sha512.ToLowerInvariant()) {
            Write-Host "Already installed and hash-verified: $($file.filename)" -ForegroundColor DarkYellow
            continue
        }
        throw "A file named $($file.filename) already exists but has a different hash. Move it out of the mods folder before rerunning."
    }

    $temporary = "$destination.download"
    try {
        Write-Host "Downloading $($mod.Name): $($mod.Purpose)"
        Invoke-WebRequest -Uri $file.url -OutFile $temporary -TimeoutSec 180
        $actual = (Get-FileHash -LiteralPath $temporary -Algorithm SHA512).Hash.ToLowerInvariant()
        if ($actual -ne $file.hashes.sha512.ToLowerInvariant()) {
            throw "SHA-512 verification failed for $($mod.Name)."
        }
        Move-Item -LiteralPath $temporary -Destination $destination
        Write-Host "Installed and verified: $($file.filename)" -ForegroundColor Green
    } catch {
        Remove-Item -LiteralPath $temporary -Force -ErrorAction SilentlyContinue
        throw
    }
}

Write-Host "`nFinished. Open the NeoForge 1.21.1 profile and launch Minecraft." -ForegroundColor Green
Write-Host 'If Minecraft crashes, remove the newly added mods and re-add them one at a time.'
Write-Host 'Keep only ONE renderer: Sodium OR Embeddium/Rubidium, never both.'
