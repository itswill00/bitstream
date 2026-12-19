# Smooth motion (frame interpolation)

An optional player feature that turns 24, 25 or 30 fps video into 60 fps by
drawing in-between frames on the GPU. It is off by default: it costs battery and
makes the phone warmer.

## What it uses

- Library: [Ivorisnoob/smoothmotion-android](https://github.com/Ivorisnoob/smoothmotion-android),
  Apache-2.0, for the clock, the Media3 effect pipeline and the status types.
- Engine: [askairt/flowsync](https://github.com/askairt/flowsync), GPL-3.0. Its
  two-level block matcher and per-pixel MCFI warp are copied into
  `FlowMotionEngine.kt`; it estimates motion on a 160x90 grid and warps the two
  real frames rather than blending them.
- Needs OpenGL ES 3.2. On a phone without it, or with a driver that rejects the
  shaders, `FrameInterpolationSupport.isSupported(context)` is false and nothing
  is installed.
- It times frames to the display and asks for the higher refresh rate itself.
- It is not paused automatically. The app owns that decision (see Rate control),
  and the only thing that stops it is the user's own switch.

## Costs it imposed on the app

- **Media3 1.9.3 to 1.11.0.** The library is tested against 1.11.0 and uses the
  effect pipeline. The app's `media3` version in `gradle/libs.versions.toml` was
  raised to match.
- **minSdk 23 to 24.** The library requires 24. The version catalog and
  `AGENTS.md` were updated.

## Where it is wired

`ui/screens/player/PlayerScreen.kt`:

- `MotionController(context, exo)` (in `ui/screens/player/motion/`) is created
  right after `ExoPlayer.Builder(...).build()` and before the first `prepare()`.
  The effect is installed with `exo.setVideoEffects(...)` only when the feature
  is enabled at that point: Media3 decides once, before the first prepare,
  whether video goes through an effect pipeline, and an installed effect routes
  every frame through GL even while switched off (which can wash HDR out on
  some GPUs). Turning it on during playback reports `NeedsRestart` and applies
  on the next player.
- `smoothMotion?.release()` runs before `exo.release()`.
- The `PlayerView` keeps its shape through `keepKnownAspectRatio`, fed from the
  controller's `videoAspectRatio`; `releaseKnownAspectRatio` runs in `onRelease`.
- **The player reports a video size of 0x0 while the effect is in the pipeline**,
  so the resolution badge falls back to the selected video track's `Format`
  (`trackVideoSize` in `onTracksChanged`). `bindSmoothMotion` keeps the picture's
  aspect and zoom correct.

`ui/screens/settings/SmoothMotionSettingsScreen.kt`:

- A dedicated **Smooth motion** page under Settings > Playback owns every control:
  the support and panel status, the on/off switch, the frame rate cap, the
  smoothness tier, and the battery and engine notes. The quick switch in Player
  settings and the sheet in the player write the same prefs.
- The stored choice is `SettingsPrefs.smoothMotion`; the cap is
  `SettingsPrefs.smoothMotionMaxFps` (0 = match screen).

## Panel matching

A 120 Hz phone does not have to run at 120: the system can keep the app at 90 or
60. If the engine targets 120 while the panel sits at 60, every output frame
lands on one or two refreshes and the picture hitches. While the player is open,
the app therefore sets the window's `preferredDisplayModeId` to the supported
mode closest to the engine target (the highest mode for Match screen) and clears
it on exit. The stats readout follows the panel's real mode through
`DisplayManager.DisplayListener`, so `screen` is the current mode, not the
capability.

If the readout still hitches with `output` and `screen` equal, the panel is not
the problem: the GPU is missing frames. Lower the cap (120 to 90 to 60) or the
video resolution until `output` holds steady.

## Rate control

The library ships a governor that pauses interpolation for a warm phone, battery
saver, live and HDR video, and a video that drops frames. On a phone that plays
fine those trips are invisible and then sudden, so the app does not use it.
`ui/screens/player/motion/MotionController.kt` drives the same control surface
itself:

- The gates are the user's switch, the effect being installed, an HDR video
  track (PQ/HLG, reported as `Paused: HDR video` because Media3's GL path can
  wash HDR out differently per GPU), and a report from the shader program that
  the GPU cannot run it. Nothing pauses for heat, battery saver, live video or
  dropped frames.
- The output target is the lower of the stored cap and the panel's fastest mode
  at the current resolution, and never under 60.
- A source that already plays at the output rate is reported as not needed, and
  the engine also refuses to draw for a pair that close.
- The panel mode is chosen among modes at the current resolution, so a rate that
  only exists at another size cannot resize the panel and glitch the picture.

## Engine backend: GPU or CPU

Settings > Playback > Smooth motion > Engine backend picks where the work
runs (stored in `SettingsPrefs.smoothMotionBackend`, applied the next time a
video opens):

- **GPU** (default) is the FlowSync shader engine below.
- **CPU** is `ui/screens/player/motion/CpuMotionEngine.kt`: the same estimation
  shape run in plain Kotlin over read-back frames, with the GPU only blitting
  the result. A half-resolution coarse pass seeds a full fine-grid refinement,
  flow is interpolated bilinearly between cells, and the Smoother/Smoothest
  tiers sample the warped colours bilinearly as well. It is the fallback for a
  weak or thermally throttled GPU and for drivers that dislike the shader
  pipeline.

The CPU path still goes through the Media3 effect pipeline, so it needs the
same device support (`FrameInterpolationSupport.isSupported`). Its honest
cost is the readback stall: two full frames leave the GPU per pair, so at
1080p it may not hold a high output rate. If `out` falls below `tgt` on the
stats readout, lower the cap or the video quality, or go back to GPU.

## Fast motion and the smoothness setting

The engine is FlowSync's, rebuilt behind the library's `MotionEngine`. It never
classifies a whole pair as easy or hard. Every pixel is gated by how well its two
warped samples agree, so a badly matched patch blends or falls back on its own
instead of stopping the whole region.

`Settings > Playback > Smooth motion > Smoothness` scales that gate:

- **Balanced** (default) estimates on FlowSync's own 160x90 grid with a strong
  occlusion gate (0.70).
- **Smoother** doubles the grid area to 240x135 and loosens the gate to 0.58.
- **Smoothest** goes to 320x180 and 0.45.

The grid is what fixes detailed texture. At 160x90 one vector covers 12 px at
1080p, so two neighbours share it, the warps over a textured patch disagree,
and the blend paints a thin double image. At 320x180 a vector covers 6 px, so
the texture keeps its own motion and the gate has less to catch. The cost is
quadratic: 240 is 2.25x the search of 160, 320 is 4x. Nothing steps down or
pauses, so if `out` falls below `tgt`, go back a mode.

Only a source already at the output rate is skipped, and nothing steps down or
pauses automatically. If the phone cannot hold the work it drops frames and
`out` falls below `tgt` on the live stats.

A panel rate that is not an integer multiple of the source (24 into 60 is 2.5,
25 into 120 is 4.8) also judders whatever the setting, because the number of
in-between frames alternates. Match screen on a 120 Hz panel gives 5:1 for 24
fps and 4:1 for 30 fps, which is where the engine has nothing to smooth over.

### Where the engine lives

`ui/screens/player/motion/FlowMotionEngine.kt` is FlowSync's shader pipeline
run from the app behind the library's `MotionEngine`: a two-level dense block
matcher that seeds a fine local refinement, a 3x3 median with a divergence
signal, a 1x1 cut probe, and a single-pass motion-compensated warp with
per-pixel confidence and occlusion gates. The shaders are copied from
[askairt/flowsync](https://github.com/askairt/flowsync), which is GPL-3.0 like
this app; the Kotlin around them is ours. It is installed through the library's
extension point:

```kotlin
val effects: List<Effect> = listOf(FrameInterpolationEffect(motion.control) {
    FlowMotionEngine(MotionTuning.fromMode(mode))
})
exo.setVideoEffects(effects)
```

Media3 still owns the clock, the output pool and the frame timing. When FlowSync
changes a shader, diff it against the copies in `FlowMotionEngine.kt`.

## In the player

- An icon-only chip sits in the bottom action bar. It tints cyan while
  interpolation is running. It is only shown when the effect was installed and
  the setting allows it.
- Tapping it opens a sheet with the live state, an on/off switch, a **Match
  screen / 60 / 90 / 120** cap, a **Stats on screen** switch and a two-column
  panel of live counters: source and output fps, target, screen Hz, frames
  drawn and emitted, frame pairs and the unmatched percentage.
- **Match screen** (the default) asks the engine for the display's own rate, so
  the output equals the panel and every frame is shown for the same time. A cap
  below the panel's rate is the usual cause of judder: 60 output on a 90 Hz
  screen gives each frame one or two refreshes, alternating.
- **Stats on screen** shows a plain two-line monospace readout while a video
  plays, independent of the controls, so it can be watched with the chrome
  hidden. Tapping it opens the sheet.
- The counters come from `smoothMotion.control`, which the GPU writes; the
  overlay and the sheet poll it every 500 ms into Compose state.
- The cap is stored in `SettingsPrefs.smoothMotionMaxFps` (0 = match screen).

## Interface settings

Settings > Interface > Player now also covers the title, the lock, the settings
gear, the smooth motion chip, the live stats overlay and an **Icon-only
buttons** switch. With icon-only on, the player chips drop their labels and
their icons grow from 20 dp to 22 dp over a stronger scrim, so an unlabelled row
still reads clearly.

## Device check

The emulator cannot run the engine (no ES 3.2); test on a phone with a 90 or
120 Hz screen.

```bash
adb logcat -s SmoothMotion
```

Look for `Installed`, `Motion engine: compute (GLES 3.2)`, `Interpolating up to
60 fps`, then a counters line every ten seconds with `out=` near the screen rate.

Then confirm the acceptance points:

1. With it off, playback is exactly as before: seek, quality switch, next
   episode, picture-in-picture and rotation.
2. With it on, a 24 or 30 fps video plays at 60 and the status line says so.
3. Subtitles do not regress: delay, a side-loaded track, the sync screen, and the
   embedded caption position.
4. The resolution badge still shows the real size.
5. A 60 fps video reads "Not needed". Nothing pauses on battery saver, a warm
   phone, a live stream or dropped frames; HDR reads "Paused: HDR video".

## Removing it

Delete the `smoothmotion` version and libraries from the catalog, the two
`implementation` lines, the install/release/bind/unbind calls, the
`trackVideoSize` fallback, the settings switch and its strings, and the credit
line. Put Media3 and minSdk back if nothing else needs them.

## Live diagnostics and comparison

The player's Smooth motion sheet and the draggable on-screen telemetry share a
4 Hz rate history. It is drawn as a dark trading-style panel: the source rate is
a faint line, the interpolated output is the bright line with an area fill, and
the target rate is an amber dashed guide. Collapsed, the overlay keeps a small
sparkline; expanded, it shows the full chart and counters.

Two FlowSync diagnostics are available while interpolating:

- **A/B split compare** draws the real source frame on the left and the
  interpolated result on the right, with a red divider. The split position is
  adjustable in the sheet and the player shows Native/Interpolated badges.
- **Motion vectors** overlays the live flow grid (12 to 32 cells across) on the
  interpolated half; cyan is ordinary motion, amber is a fast vector.

The same sheet exposes the GPU shader's film shutter blend and in-shader picture
grade (contrast, saturation, warmth and sharpness). They apply immediately on
the GPU backend; the CPU backend applies the split, vectors and colour grade,
while sharpness stays a GPU-only pass. With every picture control at its neutral
default the grade is a strict pass-through, so interpolated and real frames stay
identical in colour instead of alternating between a graded and an ungraded
frame.
