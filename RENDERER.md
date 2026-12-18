# Client graphics

Enter these commands in game chat. The client handles them locally and saves the selected mode in `graphics-mode.txt` in the client settings directory.

| Command | Result |
| --- | --- |
| `::graphics` | Show the device, active mode and average GPU pass time including transfers. |
| `::graphics auto` | Default. Use High through 1.5 million scene pixels and Balanced above that. |
| `::graphics high` | Directional lighting, depth-based light spill, screen-space contact shadows, ambient occlusion, bloom and edge smoothing. |
| `::graphics balanced` | Keep directional lighting and edge smoothing with gentler bloom. Skip the shadow and light spill calculations. |
| `::graphics classic` | Release the GPU buffers and show the original software scene. |

The CPU still draws the geometry. The GPU processes scene color and depth before chat, minimap and interface drawing. Lighting only uses surfaces visible in the current frame. Offscreen objects cannot cast shadows, and thin objects can show halos. This is not a replacement for Blender's scene lighting.

The GPU path requires a 64-bit JVM and an OpenCL 1.2 GPU driver. Driver loading runs in the background. The client continues drawing in classic mode while loading and on failure. Select Auto again to retry.

## Verification

Compile the client with Maven. With the client classes, resources and JNA on the classpath, compile and run `tools/RendererSmoke.java` as `org.necrotic.client.world.RendererSmoke`. It checks mode persistence, resizing, depth separation, bloom, contact shadows and empty frames. Run the compiled smoke test without JNA and pass `no-driver` to check fallback.

Run `tools/ForgePreview.java` with a local game cache directory and three PNG output paths for the classic preview, creature sheet and [graphics comparison](custom-assets/nightveil/Renderer.png). The first row shows Classic and the second shows High.
