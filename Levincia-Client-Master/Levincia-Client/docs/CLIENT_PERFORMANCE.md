# Client performance and frame pacing

This update targets **rendering stalls and unnecessary allocations** without
changing the default 20 ms client game-update interval, packet handling, combat,
assets, maps, player data, or server tick (the default client target is about
50 FPS; actual frame rate depends on the machine).

## Changes

- Raw model overrides: retain native model bytes and missing-ID lookups in an
  access-order cache (64 MiB of positive data, 16,384 entries maximum).
  A hot lookup does not access disk. File metadata is rechecked at most once
  per 10 seconds per cached ID, and changed files are reloaded. Unreadable or
  deleted overrides fall back to the regular cache. Restart after editing
  models if an editor preserves both file length and modification timestamp.
  Mutable decoded models are **not** shared. Synchronous local model fetches
  become usable immediately instead of deferring to a subsequent lookup.
  The original on-demand byte cache is deliberately not evicted by this
  change, avoiding disk decompression churn in large populated regions.
- Frame buffers: regular software rendering writes directly into each
  `BufferedImage`'s RGB integer array. The extra legacy ImageProducer pixel
  delivery on each normal canvas blit is avoided; the frame buffer and alpha
  interpretation are unchanged. Blits now dispose only Graphics they acquire
  themselves, not a caller's paint Graphics. The original ImageProducer path
  is still available via VM option `-Dlevincia.graphics.legacyProducer=true`.
- Depth rendering: reuse exact-size depth arrays across inventory icons,
  world rendering and model widgets (bounded pool, 64 MiB or six buffers).
  Arrays are cleared to exactly the same Float.MAX_VALUE depth before reuse.
  Also clear the pixel surface using Arrays.fill. This avoids repeatedly
  allocating a full-screen depth array when icon and scene sizes alternate.
- Textures: scroll only textures sampled during the current render, skip
  zero-shift updates, and use reusable scratch bytes and array copies rather
  than a Java per-pixel loop. The active textures keep the same scroll speed;
  off-screen textures no longer advance while invisible. Mixed 64x64/128x128
  textures cannot accidentally swap in a too-small scratch array.
- Transitions: remove the two explicit System.gc() calls on region transitions
  and explicit collections on logo resets/logout. JVM-managed collection remains
  active. Final shutdown cleanup is unchanged. GZIP streams from on-demand
  loading are closed after use.
- FPS: the existing `::fps` overlay counts completed drawing-loop frames over
  actual elapsed monotonic time instead of estimating FPS from tick catch-up.
  The timing loop still uses the original update/catch-up algorithm.

## Local verification

Compile both projects as usual with Java 11 and Maven. From the client
directory run:

```powershell
mvn test-compile
java -cp "target/classes;target/test-classes" org.necrotic.client.world.ModelAndDepthCacheRegression
java -cp "target/classes;target/test-classes" org.necrotic.client.FrameAndTextureRegression
java -Djava.awt.headless=true -cp "target/classes;target/test-classes" org.necrotic.client.graphics.ImageProducerRegression
```

On Linux/macOS use a colon rather than semicolon in the classpath.

The tests cover repeated model lookup identity, cache limits and new/edited/
removed overrides, 200 alternating scene/icon accesses using just two depth
arrays, full clears, frame-rate/stall measurement, texture pixel equivalence
and signed usage-counter wrap, and exact RGB output, offsets and redraw using
headless Java2D. These are targeted regressions, not a live game FPS benchmark.

## Before/after gameplay verification

1. On a separate staging client, back up the cache and keep the same Java 11
   launcher, resolution, graphics settings, view distance and cache for both
   builds. No new cache download is required.
2. Use `::fps` to display FPS and memory; the old counter was an estimate, so
   compare subjective stutters and use measured frame times where possible.
   For updated builds the optional VM option `-Dlevincia.performance.log=true`
   prints one rolling-second sample of completed FPS, mean and worst frame
   interval. In IntelliJ this goes in Run Configuration > VM options.
3. Run the same route for at least 60 seconds: login, crowded home area,
   inventory of custom gear, movement/camera rotation, teleport and region
   loading, a dense NPC/PvM area, and fixed/resizable mode switching.
4. Validate that all UI panels, bank sprites, transparent sprites, animated
   textures, armor and custom models render correctly. Watch for visual
   corruption, missing models, increasing memory and long frame intervals.
   Run the same scene several times, including a warmed cache. The new byte
   and depth caches are bounded, but the JVM can legitimately retain heap
   and existing on-demand/animation caches are unchanged.
5. If your Windows graphics driver has a blitting issue, run the same build
   with `-Dlevincia.graphics.legacyProducer=true` and report the comparison.
   If any other issue appears, revert the staging branch before releasing.

**Integration:** This branch starts from main, independently of PR #10 and
PR #12. They also touch Client.java and/or Model.java. When combining PR #12,
preserve its verified bundled Armory lookup **before** the raw override cache
fallback in Model.getData. Keep prior stability fixes in Client.java. Do not
replace an entire file from another branch when resolving these changes.

Do not claim a particular FPS increase until it has been measured on the
actual client's game cache and hardware. The code is ready for a staged test;
the live server and deployed client are untouched.
