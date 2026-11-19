# Responsive Player QA Matrix

Status: planned device-validation matrix. Source-level adaptive rules and Android system Picture-in-Picture are implemented in the Design System 22 branch; none of the physical-device cases below are certified until run.

## Display configurations

| Class | Suggested test window | Orientation | Expected behaviour |
|---|---:|---|---|
| Compact phone | 320×640 dp | Portrait | Bottom navigation; no clipped player actions |
| Compact phone | 360×800 dp | Portrait | Bottom navigation; standard player controls |
| Tall phone | 393×873 dp | Portrait | Same geometry; extra vertical breathing room |
| 20:9 phone | 432×960 dp | Portrait | Artwork scales without stretching; player stays centred |
| Small phone | 640×360 dp | Landscape | Navigation rail; reduced-height artwork |
| Wide phone | 800×360 dp | Landscape | Rail plus compact horizontal composition |
| Tablet portrait | 800×1280 dp | Portrait | Navigation rail; larger artwork limit |
| Tablet landscape | 1280×800 dp | Landscape | Rail; no over-wide control row |
| Split-screen | 420×720 dp | Resizable | Controls remain reachable; content scrolls |
| Freeform window | 600×600 dp | Square | Layout recomputes from current window bounds |
| Foldable outer | Device-dependent compact dp | Portrait | Compact layout |
| Foldable inner | Device-dependent expanded dp | Portrait/landscape | Rail/adaptive spacing; no hinge overlap |

## Aspect-ratio coverage

Run screenshots and interaction tests for 16:9, 16:10, 18:9, 19.5:9, 20:9, 21:9, 4:3, square 1:1 and freely resized windows. These ratios are not hard-coded; Android window bounds drive the current adaptive layout.

## Functional checks

- Rotate during playback: track, queue, seek position, repeat/shuffle state and selected theme remain intact.
- Enter Android PiP while playing: compact mini-player appears; Play/Pause still works; returning restores the full player.
- Enter PiP while paused: no unexpected audio start.
- Resize split-screen continuously: no crash, no player controls hidden outside the window.
- Check each mini-player position: top, bottom, left and right, in portrait and landscape.
- Check typography scales 1.0×, 1.3× and 1.5×; labels may wrap or ellipsize but never overlap controls.
- Check touch targets, TalkBack labels, RTL, display cutouts, gesture insets and keyboard/IME.
- Try 22 themes in light and dark device modes; verify contrast and active/inactive/disabled states.
- Test battery saver on/off while the mascot is dancing; animations must stop/resume cleanly.
- Set system Animator duration scale to 0; mascot remains readable in a static pose.
- Change tracks while playing; clear stale mood features before using the next track's features.
- Verify named metadata rules: scar for the requested Three Days of Rain songs, glow for guitar/rock examples, dance for «Люди» by «Дайте Танк!».
- Play PCM16, other PCM formats, passthrough/offload and seek rapidly; playback must remain unchanged if analysis is unavailable.

## Test automation

- Unit tests: `MascotEngineTest` and `MoodAudioProcessorTest`.
- UI screenshot tests: 22 themes × compact portrait / compact landscape / tablet / split-screen.
- UI interaction tests: orientation changes, theme persistence, character selection, PiP enter/exit, mini-player placement.
- Performance checks: measure CPU, frame time and battery drain with music only vs. music + mascot animations.

## Known limitations

- The current UI uses compact-vs-expanded width selection and a landscape height adjustment; it is not a complete WindowSizeClass/foldable-hinge implementation.
- Android's system PiP is implemented. A custom draw-over-other-apps floating window is not.
- The Android PiP window has a 16:9 aspect ratio. Other window ratios adapt in the main app but must be tested on device.
- No claim of device validation or APK build success is made by this matrix.
