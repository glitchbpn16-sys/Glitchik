# Energy and thermal policy

This profile is a design and implementation contract, not a claim that battery use has already been measured on every device. Battery and thermal results must be checked on real hardware before release.

## Operating modes

- **Normal:** responsive playback, modest queue preloading and user-requested library operations.
- **Battery saver:** stop preloading, disable animated visualizers and expensive blur, reduce refresh frequency, defer nonessential scans and synchronization, and prefer cached metadata.
- **Thermal limited:** immediately stop optional visual effects and preloading, serialize library work, lower preview quality, and pause nonessential tasks until the device cools.
- **Offline:** no background network retry loops; use local Room/DataStore state and retry only after an explicit user action or a bounded connectivity event.

## Always-on rules

- Do not acquire a wake lock for UI, library browsing, AI chat, settings, or idle connection state.
- Do not run periodic polling while the app is idle or the screen is off.
- Keep the Shizuku binder disconnected until the user enters Connect mode or starts an approved operation. Release it when the session ends; do not poll Shizuku availability continuously.
- Run only one expensive library scan or media transformation at a time. Cancel work when its owner screen/session closes unless the user explicitly starts a supported ongoing task.
- Never start AI inference or remote agent tasks silently. Every task must be user initiated, cancellable, and visible.
- Use bounded caches and LRU eviction. Never prefetch an unbounded playlist or remote catalogue.
- Use exponential backoff only for a failed user-requested network task; cap attempts and expose a retry action.

## Playback

- Keep Media3 ExoPlayer as the single playback engine and avoid duplicate decoder instances.
- Keep preload limited to one next item, disable it in Battery saver and Thermal limited modes.
- Do not continuously render a spectrum analyser. Update visualizers only while visible and throttle their frame rate.
- Persist playback position on meaningful state changes and at bounded intervals, not every animation frame.
- Reuse existing artwork and metadata; avoid repeated media rescans on every Activity resume.

## AI and Connect mode

- Make provider/model discovery an explicit user action and cache its result for a bounded time.
- Do not keep streaming sockets alive when the Connect screen is closed unless the user deliberately enables a visible foreground session.
- Limit concurrent remote requests and set request timeouts. Do not silently fall back to a provider that may incur charges.
- Treat Shizuku as an optional, short-lived capability. Display the requested operation and its scope; require approval for every write operation. No arbitrary shell command tool is exposed.

## Media and video integration

- Large exports must be started by the user, show progress and cancellation, and preserve the source file.
- Permit one export at a time per device by default. Offer a low-resolution preview and allow the user to choose export quality.
- Do not decode full-resolution frames for timeline thumbnails. Generate small thumbnails on demand and retain a bounded cache.
- Stop nonessential analysis during export. Do not keep the display awake unless the user explicitly chooses that behavior.

## Verification before release

1. Measure idle drain with the app installed and with the app force-stopped; record the test device, OS build, screen state and duration.
2. Test one hour of playback with preload both enabled and disabled.
3. Test a large media import while monitoring temperature, memory and battery.
4. Test Battery saver and thermal throttling transitions, including cancellation of a queued job.
5. Verify that no background task or wake lock remains after playback/export/Connect mode ends.

A build is not described as "energy efficient" until these checks have been completed on physical devices and the results are recorded.
