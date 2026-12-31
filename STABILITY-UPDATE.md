# Levincia stability and client improvements

This update is independent of the universal weapon AoE branch and the pending custom content/model changes. No item IDs, NPC models, character-save schema or combat balance tables are changed.

## Server

- Character saves are serialized into a new same-directory temporary file, flushed, then used to replace the existing JSON. This prevents serialization errors or interrupted writes from truncating the old character file. Atomic rename is used when the filesystem supports it; otherwise a same-directory replace is used. Existing platform character encoding is retained.
- Automatic periodic saves start about every five minutes instead of fifteen. Up to five registered players are saved per tick, with a soft 25 ms batch budget checked between saves. Slow storage or a large player count can extend a round. Shutdown and manual saves remain unchanged.
- Incoming game packets are capped to the existing limit of 50 per queued batch; priority ordering is preserved, excess packets are dropped rather than clearing valid queued actions, and packets arriving during processing wait for the next tick. A deliberate queue clear during a duel or teleport also cancels the previous batch.
- Entity-list lookups tolerate out-of-range packet indices and reject stale object references. Inventory use checks reject invalid slots, empty items and mismatched client-reported items. Item-on-player interactions require a visible-distance, registered target.
- Invalid player-shop search input is ignored instead of throwing a parsing exception.

## Client

- When cache auto-updates are disabled, startup does not contact the old cache-version host. A missing local archive produces an actionable error instead of contacting the disabled file server. A loading failure no longer deletes the local cache or custom models. Optional artwork downloads use finite timeouts, a brief failed-host cooldown, file-size and PNG-header checks, and temporary files before replacement.
- The optional full-cache downloader validates archive paths, ZIP sizes/CRC, and required cache indexes in a staging directory. It closes/reopens cache handles around installation, preserves unrelated local files, rolls back failed file replacements, and writes the version only after installation and cache reopening succeed. The existing auto-update switch remains disabled; the legacy URLs have **not** been validated as current Levincia hosting. Do not enable automatic cache updates until the project has a verified Levincia-owned cache host and full archive. A staged update needs space for a new cache plus its backup.
- The network writer checks queue capacity before accepting a packet so the ring buffer cannot transmit half an overflowing packet. Writer shutdown and thread synchronization are tightened, and TCP connection attempts have a 10-second connect timeout.
- Game-frame preference, clan chat color, particles/fog settings and quick-prayer/curses loading are corrected. Settings are saved via a temporary file.
- Set the server address without editing or rebuilding the client using JVM arguments `-Dlevincia.server.host=YOUR_HOST -Dlevincia.server.port=43594`. Existing localhost and port defaults are unchanged. Windows detection follows the operating system.

## Verification and rollout

Build both Maven projects with Java 11. Existing GitHub pull request CI builds the server and client. Standalone regression classes are included for the save replacement, bounded input queue, cache archive installation and TCP outgoing connection.

After compiling, run the regression mains from their respective project directories (Windows, use `:` rather than `;` for the classpath on Linux/macOS):
- Server: `java -cp "target/classes;target/test-classes" com.ruse.util.AtomicSaveFileRegression`
- Server: `java -cp "target/classes;target/test-classes" com.ruse.net.TickPacketQueueRegression`
- Client: `java -cp "target/classes;target/test-classes" org.necrotic.client.CacheArchiveRegression`
- Connection regression also requires the client runtime dependencies on the classpath; see `org.necrotic.client.net.ConnectionRegression`.

Before live rollout, back up `Levincia-Server/data/saves` and the local cache. Start a test server/client; log in, move, equip, trade, use items, fight NPCs, test a duel/teleport, log out and back in, and verify settings survive a restart. Confirm an autosave cycle creates valid JSON and observe the server's tick timing with real players. Automatic cache updates remain off.
