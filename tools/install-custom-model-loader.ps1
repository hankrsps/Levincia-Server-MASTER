<#
.SYNOPSIS
  Installs a one-time, generic loose-model loader into the Levincia client so ANY
  model id >= 100000 can be loaded from a loose gzip file, no cache repack needed.

.DESCRIPTION
  Patches OnDemandFetcher.get(int i) so that, before the normal cache path, it looks
  for %USERPROFILE%\.Levincia\custom-models\<id>.gz and loads it directly. This is the
  generalised form of the proven angel-wing direct loader (which hard-coded model 100500).

  After running this once, every custom model you produce with import-custom-model.ps1
  only needs its <id>.gz dropped into the custom-models folder (this script can stage
  them for you) and a client rebuild - no cache editor required.

.EXAMPLE
  powershell -ExecutionPolicy Bypass -File .\tools\install-custom-model-loader.ps1

.EXAMPLE
  # Also stage every .gz from a folder into the custom-models directory:
  powershell -ExecutionPolicy Bypass -File .\tools\install-custom-model-loader.ps1 `
    -StageDir .\custom-assets\converted\custom
#>
param(
    [string]$StageDir
)

$ErrorActionPreference = 'Stop'

$repoRoot = Split-Path -Parent $PSScriptRoot
$fetcherPath = Join-Path $repoRoot 'Levincia-Client-Master\Levincia-Client\src\main\java\org\necrotic\client\cache\ondemand\OnDemandFetcher.java'
$customDir = Join-Path $env:USERPROFILE '.Levincia\custom-models'
$marker = 'LEVINCIA CUSTOM MODEL LOADER (GENERIC)'
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'

if (!(Test-Path -LiteralPath $fetcherPath)) { throw "Missing OnDemandFetcher.java: $fetcherPath" }

New-Item -ItemType Directory -Force -Path $customDir | Out-Null

Write-Host ''
Write-Host '=== Levincia Generic Custom Model Loader ==='
Write-Host ''

# --- Optionally stage loose models ---
if ($StageDir) {
    if (!(Test-Path -LiteralPath $StageDir)) { throw "StageDir not found: $StageDir" }
    $gz = Get-ChildItem -LiteralPath $StageDir -Recurse -Filter *.gz -File
    $count = 0
    foreach ($f in $gz) {
        # only stage files whose name is purely a numeric model id, e.g. 100600.gz
        if ($f.BaseName -match '^\d+$') {
            Copy-Item -LiteralPath $f.FullName -Destination (Join-Path $customDir $f.Name) -Force
            Write-Host "[STAGE] $($f.Name) -> $customDir"
            $count++
        }
    }
    Write-Host "[OK] Staged $count model file(s)."
}

# --- Patch OnDemandFetcher.get(int i) once ---
$fetchText = [System.IO.File]::ReadAllText($fetcherPath)

if ($fetchText.Contains($marker)) {
    Write-Host '[OK] Generic custom model loader already installed. Nothing to do.'
    Write-Host ''
    exit 0
}

$needle = "public void get(int i) {`r`n`t`ttry {"
$idx = $fetchText.IndexOf($needle, [System.StringComparison]::Ordinal)
if ($idx -lt 0) {
    $needle = "public void get(int i) {`n`t`ttry {"
    $idx = $fetchText.IndexOf($needle, [System.StringComparison]::Ordinal)
}
if ($idx -lt 0) { throw 'Could not locate OnDemandFetcher.get(int i) insertion point.' }

$insertAt = $idx + $needle.IndexOf('try {')

$block = @'
// LEVINCIA CUSTOM MODEL LOADER (GENERIC) - loads loose custom-models/<id>.gz for any id >= 100000
		if (i >= 100000) {
			try {
				File custom = new File(Signlink.getCacheDirectory(), "custom-models" + File.separator + i + ".gz");
				if (custom.exists()) {
					try (GZIPInputStream gzip = new GZIPInputStream(new FileInputStream(custom));
						 ByteArrayOutputStream out = new ByteArrayOutputStream()) {
						byte[] buffer = new byte[8192];
						int read;
						while ((read = gzip.read(buffer)) != -1) {
							out.write(buffer, 0, read);
						}
						Model.load(out.toByteArray(), i);
						return;
					}
				}
			} catch (Exception e) {
				System.out.println("[LEVINCIA CUSTOM] loose load failed: " + i + " - " + e.getMessage());
			}
		}

'@

Copy-Item -LiteralPath $fetcherPath -Destination "$fetcherPath.custom-loader-backup-$stamp" -Force
$fetchText = $fetchText.Insert($insertAt, $block)
[System.IO.File]::WriteAllText($fetcherPath, $fetchText, (New-Object System.Text.UTF8Encoding($false)))

Write-Host '[OK] Installed generic custom model loader (any model id >= 100000).'
Write-Host ''
Write-Host 'NEXT:'
Write-Host '1. Rebuild the client.'
Write-Host '2. Put each encoded <id>.gz in:'
Write-Host "     $customDir"
Write-Host '3. Point your item/npc at that model id and spawn it.'
Write-Host ''
