# Glitchik Living Mascot & Music Emotion Engine

Status: partially implemented prototype; see implementation notes below
Branch: feature/design-system-22

## Product intent

Blobby is a resident of the music player, not a static decoration. A character reacts to the currently playing track's energy, dynamics, instrumentation, vocal character and the user's chosen scene. Reactions are optional, non-intrusive, battery-aware and disabled from microphone capture by default.

## Track mood model

Represent a track with a normalized, explainable profile:
- energy: 0..1
- valence: 0..1 (dark/tense to bright/positive; never presented as a judgement of the listener)
- arousal: 0..1 (calm to intense)
- danceability: 0..1
- acousticness: 0..1
- instrumentalness: 0..1
- vocalPresence: 0..1
- tempoBpm: optional
- dominantTags: guitar, bass, drums, synth, piano, strings, ambient, voice, etc.
- confidence: 0..1 and source: user, local-analysis, provider-metadata, fallback

Do not claim perfect emotion recognition. Prefer provider metadata or user-selected tags. Optional on-device audio feature extraction must run locally, be opt-in, avoid uploading audio, and expose a low-power mode. Do not continuously record microphone input.

## Mascot reaction rules

- Calm/ambient: idle breathing, slow blink, soft floating.
- Warm/bright: cheerful bounce, little star particles.
- High energy/rock: confident stance, energetic bounce, head/ear? accents; avoid covering controls.
- Danceable: looping 2D dance with beat-synced motion, capped to low frame rate when battery saver is active.
- Sad/low energy: quiet sitting, gentle expression; never shame or diagnose the listener.
- Strong guitar profile: show Blobby's optional red glowing cheek/eye-side lightning scar accent, with intensity mapped to the track's guitar confidence. This is a fictional cosmetic cue, not injury imagery.
- Vocal-forward: subtle mouth animation and speech-reactive idle only if a licensed/available audio feature or user metadata exists. Do not synthesize lyrics or imitate a real singer.
- Special artist/track presets are user-editable cosmetic mappings. Initial examples requested: the user-named tracks "Nonstop Obsession" and "Не смотри наверх" (scar); "Гитары" and "Криптонайт" by «Три дня дождя» (red glowing scar); and "Люди" by «Дайте Танк!» (dance). These are opt-in examples, not hard-coded assumptions about the whole artist catalogue. Resolve tracks by local metadata/IDs and let the user edit or disable mappings.

## Scene and time-of-day system

Scenes:
- Dawn: cool pale sky, gradual warm horizon, birds/soft wind ambience only if enabled.
- Daylight: clear light, brighter palette and active idle.
- Golden hour / sunset: orange-pink horizon, long shadows and relaxed idle.
- Twilight: violet-blue sky, first stars and dimmed interface accents.
- Night: dark navy sky, moon/stars, subdued brightness and sleep-friendly animations.
- Walk: gentle parallax landscape, slow footstep loop; no location tracking required.
- Bicycle: optional cycling scene with rolling background and wind lines; show only while user selects it, never infer movement from sensors.
- Rain: optional weather-like visual scene, rain particles and matching ambience toggle.

Scene can be selected manually or follow local clock using on-device time only. Weather is decorative unless user explicitly enables a weather source. All scenes must preserve contrast and respect system dark mode, reduced motion, and battery saver.

## Character roster

- Blobby: primary pink jelly mascot, original 2D anime/game design, short feet, tiny arms, expressive face, no 3D assets.
- Bloop: first boy companion, blue palette, forward fringe and neckerchief silhouette, energetic and slightly impatient voice lines.
- Nox: second boy companion, violet palette, separate swept fringe and scarf silhouette, calmer dry humour and lower-pitched voice lines. They are optional player companions; never gender-lock features or assume a user's gender.
- Character packs use a shared 2D rig/animation contract: idle, blink, happy, curious, annoyed, sleepy, dance, walk, listen, loading, reduced-motion static pose.
- Character choice and visibility are user-controlled. Avoid sexualized designs and direct copies of existing game/anime characters.

## Voice

Voice is opt-in and can be muted globally or per scene. Use an original high-pitched, bright, playful, slightly demanding/capricious Russian character voice. It may be energetic and expressive, but must not clone or closely imitate Kirby, a named actor, singer, or other protected character. Provide short original lines only; no song lyrics. Cache generated voice lines locally and provide text alternatives. ElevenLabs generation is a separate paid-credit operation and must not run without the account owner's explicit approval of the quoted cost.

## Responsive player and window system

The layout engine must support:
- portrait and landscape;
- compact, medium and expanded width classes;
- phone, tablet, foldable and desktop-window layouts;
- aspect ratios including 16:9, 16:10, 18:9, 19.5:9, 20:9, 21:9, square and resizable freeform;
- mini-player positions top, bottom, left, right and hidden;
- system Picture-in-Picture and app-level floating mini-window where Android permits;
- multi-window resizing, safe insets, cutouts, keyboard/IME and edge-to-edge;
- rotation without losing playback position, queue, selected track, or settings.

Use WindowSizeClass and adaptive panes, not fixed dp assumptions. For PiP use Android Media3/Activity PiP APIs, declare required manifest support, and provide correct media actions. A custom overlay window must be optional, require explicit user-granted overlay permission, and never be enabled silently. Prefer system PiP over draw-over-other-apps.

## Quality gates

- Screenshot tests for each of 22 themes across compact portrait, compact landscape, tablet and split-screen.
- Automated checks for clipped text, overlapping controls, inaccessible contrast, touch targets and layout overflow.
- UI tests for changing orientation, resizing, opening PiP and returning to the app.
- Animation tests under reduced-motion and battery-saver modes.
- No theme may change layout geometry in a way that breaks navigation or playback controls.
- Every cosmetic system must be independently previewable and exportable as tokens/components.

## Privacy and performance

- No microphone capture for mood inference.
- No location permission for walk/bicycle scenes.
- No network upload of local audio for analysis.
- Respect battery saver and reduced motion.
- User can disable all character animation and voice.
- Keep playback stable if all mascot systems are disabled.


## Current implementation status (Design System 22 branch)

Implemented in Kotlin:
- MascotCharacter has two selectable variants: pink Blobby and blue Bloop.
- MascotScene follows local time for sunrise, day, sunset, twilight and night. These are small 2D visual cues, not full animated landscape backgrounds.
- MascotPose currently covers idle, walk, bicycle, dance, sleep, pout and rock.
- Track-title/artist matching in resolveMascotBehavior implements the named special cases. These rules are deterministic metadata matching, not whole-catalogue emotion recognition.
- The Canvas renderer has short arms and feet, face/mood states, the red cosmetic scar and its glow state, plus distinct Bloop/Nox hair-and-scarf silhouettes.
- Infinite mascot motion is suspended while paused, in Android battery saver, or when the system animator scale is set to zero.
- AudioMoodFeatures and moodFromAudioFeatures define a future audio-feature interface. They are not wired to an audio decoder, DSP pipeline or Media3 PCM output. No microphone is requested and no audio is uploaded.
- Android Text-to-Speech remains the active greeting path. The ElevenLabs sample was estimated at 64 credits ($0.64) and has not been generated or embedded.
- Android PiP and landscape navigation support are added in this branch; custom overlay-window permission is not requested.

Still outstanding: tempo/BPM extraction, vocal-presence and instrument recognition, beat-synced timing, rich multi-frame anime sprites/rigs, additional boy/girl character packs beyond the first three mascots, optional rain ambience/scene backgrounds, reduced-motion/battery-saver controls, a manual track-mapping editor, and screenshot/device QA across screen sizes.
