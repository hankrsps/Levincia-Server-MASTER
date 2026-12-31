# Making Genuinely Custom Models (Blender → 317)

This guide is how you create brand-new 3D models (not reused cache art) for Levincia and get
them into the client. It runs on **your Windows PC with Blender installed** — the tools use
Blender as a command-line converter and patch the client source. Nothing here can run in the
cloud sandbox, so these are steps you (or I, once your PC is connected as a device) run locally.

If you want me to do it for you, connect your PC as a device (Perplexity CLI →
`perplexity connect`) and I can run everything below on your machine.

---

## What you get

- `tools/import-custom-model.ps1` — converts a Blender `.fbx` or `.obj` into a 317 model file
  (`<ModelId>.gz`), with configurable scale, position, mirroring and colour.
- `tools/install-custom-model-loader.ps1` — one-time client patch so any model id `>= 100000`
  loads from a loose `.gz` file in `%USERPROFILE%\.Levincia\custom-models`, with no cache
  repacking. This is the generalised version of the repo's working angel-wing loader.

These build on the proven `tools/convert-angel-wing-fbx.ps1` and `tools/encode-angel-wing-317.ps1`.

---

## Prerequisites

1. Blender installed (any recent version). The scripts auto-find `blender.exe` via PATH or
   `C:\Program Files\Blender Foundation`.
2. Windows PowerShell.
3. The repo cloned locally.

---

## Step 1 — Model it in Blender

Practical tips that save a lot of pain in a 317 client:

- Keep it **low-poly**. A few hundred to a few thousand triangles renders well and converts fast.
- Use a **single mesh** where possible (the scripts drop non-mesh objects).
- Centre the mesh near the origin; the encoder recentres it for you.
- Finish with **Ctrl+A → All Transforms** (apply rotation and scale) before export.
- Textures/UVs may not survive the 317 colour pipeline; the encoder applies a solid or
  shaded colour (see the `-ColorMode` / `-ColorHex` options) rather than sampling textures.
  Pick a colour that matches your design.

## Step 2 — Export

Export as **FBX** (File → Export → FBX) or **OBJ**. Put it somewhere under `custom-assets/incoming/`
to match the repo's staging convention, e.g. `custom-assets/incoming/armor/my_helm/my_helm.fbx`.

## Step 3 — Encode to a 317 model

Pick a **model id >= 100000** that you are not already using (custom models live in the 100000+
range; the generic loader keys on that). Example for a helm:

```powershell
powershell -ExecutionPolicy Bypass -File .\tools\import-custom-model.ps1 `
  -InputPath .\custom-assets\incoming\armor\my_helm\my_helm.fbx `
  -ModelId 100600 -Scale 90 -ColorHex "C0392B"
```

Useful parameters:

| Param | Meaning |
|-------|---------|
| `-ModelId` | Target model id (>= 100000). Output is `<ModelId>.gz`. |
| `-Scale` | Size multiplier. Start ~90–120 for armour, ~170 for large wings. |
| `-YOffset` / `-ZOffset` | Nudge position; tune per model until it sits right on the body. |
| `-Mirror` | Double-sides the mesh — use for wings/capes, not for solid armour. |
| `-ColorMode` | `flat` (solid `-ColorHex`) or `wing` (built-in white/gold feather shading). |
| `-ColorHex` | 6-digit hex, e.g. `C0392B`. Used when `-ColorMode flat`. |

It writes `custom-assets/converted/custom/<ModelId>/<ModelId>.gz` (plus a `_317.dat` debug file)
and prints vertex/face/byte counts. Tune `-Scale`/offsets and re-run until happy — iterate a few
times, that's normal.

## Step 4 — Install the loader once, and stage the model

```powershell
powershell -ExecutionPolicy Bypass -File .\tools\install-custom-model-loader.ps1 `
  -StageDir .\custom-assets\converted\custom
```

This patches `OnDemandFetcher.get(int i)` once (idempotent — safe to re-run) and copies every
numeric `<id>.gz` it finds into `%USERPROFILE%\.Levincia\custom-models`. After that, any custom
model id `>= 100000` with a loose `.gz` present will load automatically.

## Step 5 — Wire the model id into the client

### For an armour / weapon item

Add a case in `ItemDefinition.java` (in the `switch (customId)`), pointing the render fields at
your model id instead of `copyItem`:

```java
case 24000:
    // Custom helm rendered from a freshly authored model.
    itemDef.name = "Emberforged helm";
    itemDef.modelID = 100600;
    itemDef.maleEquip1 = 100600;
    itemDef.femaleEquip1 = 100600;
    itemDef.modelZoom = 800;
    itemDef.actions = new String[]{null, "Wear", null, null, "Drop"};
    break;
```

And add the matching server stats block in `Levincia-Server/data/def/txt/items.txt` (see any
existing item block for the format). Item ids under 24000 work for the server.

### For a custom monster

In `MobDefinition.java` (a custom-NPC switch), set the model:

```java
case 10001:
    definition.name = "New Custom Boss";
    definition.npcModels = new int[]{100600};
    definition.actions = new String[]{null, "Attack", null, null, null};
    definition.drawYellowDotOnMap = true;
    break;
```

Server-side, give the NPC a definition in `data/def/json/npc_definitions.json` and, if it drops
anything, an entry in `drops.json`.

## Step 6 — Rebuild and test

1. Rebuild the client (`mvn compile`, then your normal client run step).
2. Equip the item or spawn the NPC.
3. Check the console for `[LEVINCIA CUSTOM]` messages if a model fails to load — they usually
   point at a missing `.gz` or a bad model id.

---

## Honest limitations

- **Custom wear/attack animations for items are not supported** in this 317 client. You can have
  custom model geometry, but not new animation frames on worn gear. NPCs can use existing
  animation ids, not brand-new ones authored in Blender.
- **Auras** are effect/sprite based, not 3D models; treat them separately.
- **Textures generally won't carry through**; the encoder colours the mesh (flat or the built-in
  wing shading). Plan designs that read well as solid-coloured geometry.
- **First-run tuning is expected.** Scale and Y/Z offsets almost always need a couple of passes
  before a model sits correctly on the character.
- These scripts are modelled closely on the repo's working angel-wing pipeline, but they have
  not been executed in this cloud environment (no Blender/Windows here). If a run errors, the
  console output will point at the stage (FBX→OBJ vs encode), and I can help adjust.
