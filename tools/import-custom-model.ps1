<#
.SYNOPSIS
  Levincia general custom-model importer.
  Converts a Blender-authored model (.fbx or .obj) into a 317 cache model file
  (<ModelId>.gz + <ModelId>_317.dat) using Blender as the converter, following the
  same encoding used by the working angel-wing tools in this repo.

.DESCRIPTION
  Two stages, both run through Blender in --background mode:
    1. If the input is .fbx, import it and export a clean .obj (materials preserved).
    2. Parse the .obj, optionally mirror it, scale/position it, colour it, and
       encode it into the 317 model byte format, then gzip it as <ModelId>.gz.

  No cache files are modified. The output .gz is a model payload you wire into the
  client cache / model loader yourself (see CUSTOM_MODELS.md).

.EXAMPLE
  powershell -ExecutionPolicy Bypass -File .\tools\import-custom-model.ps1 `
    -InputPath .\custom-assets\incoming\armor\my_helm\my_helm.fbx `
    -ModelId 100600 -Scale 90 -ColorHex "C0392B"

.EXAMPLE
  # Wings/capes (double-sided) with the built-in white/gold feather shading:
  powershell -ExecutionPolicy Bypass -File .\tools\import-custom-model.ps1 `
    -InputPath .\custom-assets\incoming\wings\my_wings\wings.fbx `
    -ModelId 100700 -Scale 171 -YOffset -150 -ZOffset 18 -Mirror -ColorMode wing
#>
param(
    [Parameter(Mandatory = $true)][string]$InputPath,
    [Parameter(Mandatory = $true)][int]$ModelId,
    [string]$OutDir,
    [double]$Scale = 100.0,
    [int]$YOffset = 0,
    [int]$ZOffset = 0,
    [switch]$Mirror,
    [ValidateSet('flat', 'wing')][string]$ColorMode = 'flat',
    [string]$ColorHex = 'C0C0C0'
)

$ErrorActionPreference = 'Stop'

if ($ModelId -le 0) { throw "ModelId must be a positive integer." }
if (!(Test-Path -LiteralPath $InputPath)) { throw "Input model not found: $InputPath" }

$ext = [System.IO.Path]::GetExtension($InputPath).ToLowerInvariant()
if ($ext -ne '.fbx' -and $ext -ne '.obj') {
    throw "Input must be a .fbx or .obj file (got $ext)."
}

if ([string]::IsNullOrWhiteSpace($OutDir)) {
    $OutDir = ".\custom-assets\converted\custom\$ModelId"
}
New-Item -ItemType Directory -Force -Path $OutDir | Out-Null
$OutDirFull = (Resolve-Path -LiteralPath $OutDir).Path

# ---- locate Blender (same search strategy as the proven angel-wing tools) ----
$candidates = @()
$cmd = Get-Command blender.exe -ErrorAction SilentlyContinue
if ($cmd) { $candidates += $cmd.Source }
$candidates += @(Get-ChildItem 'C:\Program Files\Blender Foundation' -Recurse -Filter blender.exe -ErrorAction SilentlyContinue | Select-Object -ExpandProperty FullName)
$candidates = @($candidates | Where-Object { $_ -and (Test-Path -LiteralPath $_) } | Select-Object -Unique)
if ($candidates.Count -eq 0) {
    throw 'Blender was not found. Install Blender, then rerun this script.'
}
$blender = $candidates | Select-Object -First 1

# ---- Stage 1: FBX -> OBJ (skipped when already an OBJ) ----
$srcObj = if ($ext -eq '.obj') { (Resolve-Path -LiteralPath $InputPath).Path } else {
    $converted = Join-Path $OutDirFull (([System.IO.Path]::GetFileNameWithoutExtension($InputPath)) + '.obj')
    $py1 = Join-Path $env:TEMP "levincia_fbx2obj_$ModelId.py"
    $python1 = @"
import bpy, os
src = r'''$((Resolve-Path -LiteralPath $InputPath).Path)'''
dst = r'''$converted'''
bpy.ops.object.select_all(action='SELECT')
bpy.ops.object.delete(use_global=False)
bpy.ops.import_scene.fbx(filepath=src)
for obj in list(bpy.context.scene.objects):
    if obj.type != 'MESH':
        bpy.data.objects.remove(obj, do_unlink=True)
for obj in bpy.context.scene.objects:
    obj.select_set(True)
    bpy.context.view_layer.objects.active = obj
    try:
        bpy.ops.object.transform_apply(location=False, rotation=True, scale=True)
    except Exception:
        pass
os.makedirs(os.path.dirname(dst), exist_ok=True)
if hasattr(bpy.ops.wm, 'obj_export'):
    bpy.ops.wm.obj_export(filepath=dst, export_materials=True)
else:
    bpy.ops.export_scene.obj(filepath=dst, use_materials=True)
print('LEVINCIA_FBX2OBJ_OK=' + dst)
"@
    [System.IO.File]::WriteAllText($py1, $python1, (New-Object System.Text.UTF8Encoding($false)))
    Write-Host "Converting FBX -> OBJ via Blender..."
    & $blender --background --python $py1
    if ($LASTEXITCODE -ne 0) { throw "FBX->OBJ conversion failed (exit $LASTEXITCODE)." }
    if (!(Test-Path -LiteralPath $converted)) { throw 'Blender finished but produced no OBJ.' }
    $converted
}

# ---- Stage 2: OBJ -> 317 model (.dat + <ModelId>.gz) ----
$outRaw = Join-Path $OutDirFull ("${ModelId}_317.dat")
$outGz = Join-Path $OutDirFull ("$ModelId.gz")
$py2 = Join-Path $env:TEMP "levincia_encode_$ModelId.py"

$mirrorFlag = if ($Mirror) { 'True' } else { 'False' }

$python2 = @"
import gzip, os, struct
SRC = r'''$srcObj'''
RAW = r'''$outRaw'''
GZ  = r'''$outGz'''
MODEL_ID = $ModelId
SCALE = $Scale
PLAYER_Y_OFFSET = $YOffset
PLAYER_Z_OFFSET = $ZOffset
MIRROR = $mirrorFlag
COLOR_MODE = r'''$ColorMode'''
COLOR_HEX = r'''$ColorHex'''

# --- 15-bit colour helpers ---
def hex_to_15bit(h):
    h = h.strip().lstrip('#')
    if len(h) != 6:
        raise ValueError('ColorHex must be 6 hex chars, e.g. C0392B')
    r = int(h[0:2], 16); g = int(h[2:4], 16); b = int(h[4:6], 16)
    r5 = round(r / 255.0 * 31); g5 = round(g / 255.0 * 31); b5 = round(b / 255.0 * 31)
    return (r5 << 10) | (g5 << 5) | b5

FLAT_COLOR = hex_to_15bit(COLOR_HEX)
WHITE_BRIGHT = 127; WHITE_MID = 126; WHITE_SHADE = 125
GOLD_LIGHT = (6 << 10) | (3 << 7) | 108
GOLD_DEEP  = (6 << 10) | (4 << 7) | 82

def smart(v):
    if -64 <= v < 64: return bytes((v + 64,))
    if -16384 <= v < 16384: return struct.pack('>H', v + 49152)
    raise ValueError('signed-smart delta out of range: %s' % v)

def parse(path):
    vs = []; fs = []
    for line in open(path, 'r', encoding='utf-8', errors='ignore'):
        if line.startswith('v '):
            p = line.split(); vs.append(tuple(map(float, p[1:4])))
        elif line.startswith('f '):
            ids = []
            for t in line.split()[1:]:
                n = int(t.split('/')[0]); ids.append(len(vs) + n if n < 0 else n - 1)
            for j in range(1, len(ids) - 1):
                fs.append((ids[0], ids[j], ids[j + 1]))
    return vs, fs

def mirror(vs, fs):
    xs = [v[0] for v in vs]; ys = [v[1] for v in vs]; zs = [v[2] for v in vs]
    cx = (min(xs) + max(xs)) / 2; cy = (min(ys) + max(ys)) / 2; cz = (min(zs) + max(zs)) / 2
    shift = (max(xs) - min(xs)) * .53
    r = [(x - cx + shift, y - cy, z - cz) for x, y, z in vs]
    l = [(-x, y, z) for x, y, z in r]; o = len(r)
    return r + l, fs + [(a + o, c + o, b + o) for a, b, c in fs]

def center(vs):
    xs = [v[0] for v in vs]; ys = [v[1] for v in vs]; zs = [v[2] for v in vs]
    cx = (min(xs) + max(xs)) / 2; cy = (min(ys) + max(ys)) / 2; cz = (min(zs) + max(zs)) / 2
    return [(x - cx, y - cy, z - cz) for x, y, z in vs]

def face_color(vs, f):
    if COLOR_MODE == 'flat':
        return FLAT_COLOR
    a, b, c = (vs[f[0]], vs[f[1]], vs[f[2]])
    cx = (a[0] + b[0] + c[0]) / 3.0; cy = (a[1] + b[1] + c[1]) / 3.0
    maxx = max(abs(v[0]) for v in vs) or 1.0; inner = abs(cx) / maxx
    if inner < 0.19: return GOLD_LIGHT
    if inner < 0.29 and cy < 0: return GOLD_DEEP
    ux = b[0] - a[0]; uy = b[1] - a[1]; vx = c[0] - a[0]; vy = c[1] - a[1]; nz = ux * vy - uy * vx
    if nz > 0.002: return WHITE_BRIGHT
    if nz < -0.002: return WHITE_SHADE
    return WHITE_MID

def encode(vs, fs):
    vf = bytearray(); xs = bytearray(); ys = bytearray(); zs = bytearray(); px = py = pz = 0
    for x, y, z in vs:
        dx, dy, dz = x - px, y - py, z - pz
        f = (1 if dx else 0) | (2 if dy else 0) | (4 if dz else 0); vf.append(f)
        if dx: xs.extend(smart(dx))
        if dy: ys.extend(smart(dy))
        if dz: zs.extend(smart(dz))
        px, py, pz = x, y, z
    ft = bytearray(); ind = bytearray(); last = 0
    for a, b, c in fs:
        ft.append(1)
        for n in (a, b, c):
            ind.extend(smart(n - last)); last = n
    cols = b''.join(struct.pack('>H', face_color(vs, f)) for f in fs)
    body = bytes(vf) + bytes(ft) + bytes(ind) + cols + bytes(xs) + bytes(ys) + bytes(zs)
    footer = struct.pack('>HHBBBBBBHHHH', len(vs), len(fs), 0, 0, 0, 0, 0, 0, len(xs), len(ys), len(zs), len(ind))
    return body + footer

vs, fs = parse(SRC)
if not vs or not fs:
    raise RuntimeError('OBJ contained no usable vertices/faces')
if MIRROR:
    vs, fs = mirror(vs, fs)
else:
    vs = center(vs)
q = [(round(x * SCALE), round(-y * SCALE) + PLAYER_Y_OFFSET, round(z * SCALE) + PLAYER_Z_OFFSET) for x, y, z in vs]
raw = encode(q, fs)
os.makedirs(os.path.dirname(RAW), exist_ok=True)
open(RAW, 'wb').write(raw)
with open(GZ, 'wb') as out:
    with gzip.GzipFile(filename='', mode='wb', fileobj=out, compresslevel=9, mtime=0) as g:
        g.write(raw)
print('LEVINCIA_CUSTOM_ENCODE_OK=1')
print('MODEL_ID=%d' % MODEL_ID)
print('MODE=%s MIRROR=%s SCALE=%s Y=%d Z=%d' % (COLOR_MODE, MIRROR, SCALE, PLAYER_Y_OFFSET, PLAYER_Z_OFFSET))
print('VERTICES=%d FACES=%d RAW_BYTES=%d GZIP_BYTES=%d' % (len(q), len(fs), len(raw), os.path.getsize(GZ)))
print('RAW=' + RAW)
print('GZ=' + GZ)
"@

[System.IO.File]::WriteAllText($py2, $python2, (New-Object System.Text.UTF8Encoding($false)))

Write-Host ''
Write-Host '=== Levincia Custom Model Importer ==='
Write-Host "Blender : $blender"
Write-Host "Source  : $srcObj"
Write-Host "ModelId : $ModelId"
Write-Host "Mode    : $ColorMode (mirror=$([bool]$Mirror))  Scale=$Scale Y=$YOffset Z=$ZOffset"
Write-Host "Output  : $outGz"
Write-Host ''

& $blender --background --python $py2
if ($LASTEXITCODE -ne 0) { throw "317 encoding failed (exit $LASTEXITCODE)." }
if (!(Test-Path -LiteralPath $outRaw) -or !(Test-Path -LiteralPath $outGz)) {
    throw 'Expected output files were not produced.'
}

Write-Host ''
Write-Host '[OK] Custom model encoded.'
Write-Host "  317 dat : $outRaw"
Write-Host "  gzip    : $outGz"
Write-Host ''
Write-Host 'NEXT: wire this ModelId into the client (ItemDefinition modelID / maleEquip1 /'
Write-Host '      femaleEquip1, or MobDefinition npcModels) and load the .gz through your'
Write-Host '      model loader. See CUSTOM_MODELS.md.'
