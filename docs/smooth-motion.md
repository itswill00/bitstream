# Smooth motion (frame interpolation)

An optional player feature that turns 24, 25 or 30 fps video into 60 fps by
drawing in-between frames on the GPU. It is off by default: it costs battery and
makes the phone warmer.

## What it uses

- Library: [Ivorisnoob/smoothmotion-android](https://github.com/Ivorisnoob/smoothmotion-android),
  Apache-2.0. It is a port of `open-svpflow`, an independent reimplementation of
  SmoothVideo Project's method. It estimates motion block by block on the GPU and
  warps each new frame along it; it does not blend two frames together.
- Needs OpenGL ES 3.2. On a phone without it, or with a driver that rejects the
  shaders, `SmoothMotion.isSupported(context)` is false and nothing is installed.
- It times frames to the display and asks for the higher refresh rate itself.
- It backs off by itself for live streams, HDR, battery saver, a warm phone, and
  when more than 10% of frames drop over about ten seconds.

## Costs it imposed on the app

- **Media3 1.9.3 to 1.11.0.** The library is tested against 1.11.0 and uses the
  effect pipeline. The app's `media3` version in `gradle/libs.versions.toml` was
  raised to match.
- **minSdk 23 to 24.** The library requires 24. The version catalog and
  `AGENTS.md` were updated.

## Where it is wired

`ui/screens/player/PlayerScreen.kt`:

- `SmoothMotion.install(player, context, SmoothMotionConfig(enabled, maxFps = 60))`
  runs right after `ExoPlayer.Builder(...).build()` and before the first
  `prepare()`. Media3 decides on the first prepare whether video goes through an
  effect pipeline, so installing later throws. The initial media item and
  `prepare()` were moved into a one-shot `LaunchedEffect` so the install still
  happens first.
- `smoothMotion?.release()` runs before `exo.release()`.
- The `PlayerView` is bound with `bindSmoothMotion` after its player is set, and
  unbound in `onRelease`.
- **The player reports a video size of 0x0 while the effect is in the pipeline**,
  so the resolution badge falls back to the selected video track's `Format`
  (`trackVideoSize` in `onTracksChanged`). `bindSmoothMotion` keeps the picture's
  aspect and zoom correct.

`ui/screens/settings/SmoothMotionSettingsScreen.kt`:

- A dedicated **Smooth motion** page under Settings > Playback owns every control:
  the support and panel status, the on/off switch, the frame rate cap with its
  trade-off, the automatic step-down and guard rules, the pause reasons, and the
  battery and engine notes. The quick switch in Player settings and the sheet in
  the player write the same two prefs.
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

## Adaptive tuning

The library has its own drop guard, but it only sees decoder drops and it pauses
the effect. The player adds a faster governor while a video plays, sampled every
500 ms:

- More than 5 fps below the target for 1.5 s steps the cap down: 120 to 90 to 60,
  with a 4 s cooldown so it does not thrash.
- At 60, more than 5 fps below for 3 s turns interpolation off for this video
  (session only) when **Stop instead of stutter** is on, rather than showing
  dropped frames. With it off, the player stays at 60.
- The rate that held is stored as the **learned rate**. Match screen starts there
  next time, so a phone that cannot do its panel maximum stops switching the
  panel mode mid-playback after the first video. The page shows the learned rate
  and resets it. Until a rate is learned, a low-RAM device starts at 60 rather
  than the panel maximum.
- The panel mode is chosen among modes at the current resolution, so a rate that
  only exists at another size cannot resize the panel and glitch the picture.

## Fast motion and the smoothness setting

Block matching cannot follow everything. Where a block's match is poor, the
engine falls back: the pixel becomes a plain blend of the two real frames, or
the nearer real frame. That keeps warping out of the picture, but during a hard
pan it makes parts of the frame advance at the source rate while the rest
advances at the output rate, and that reads as judder.

`Settings > Playback > Smooth motion > Smoothness` chooses how eagerly the
engine gives up:

- **Balanced** (default) is upstream unchanged: motion searched at a 320 px long
  side, which is a 40x23 vector grid at any frame size, bad-area mask 100,
  coverage 100, and SVP's hard-pair re-timing on. Never worse than the
  reference output.
- **Smoother** searches at 640 px (an 80x45 grid), lowers the bad-area mask to
  50, turns the re-timing off and renders every pair with SVP's Standard
  shader (its 13) instead of switching to it only on hard pairs.
- **Smoothest** searches at 1280 px (a 160x90 grid, the density FlowSync's
  engine uses), lowers the mask to 20 and the coverage strength to 85, and
  also renders every pair with Standard.

Drawing every pair with Standard removes two per-pair switches that a hard pan
otherwise flickers through: the 21/13 algorithm and the re-timed phases. Its
bad-area fallback is a time blend rather than a repeated real frame, so a block
that matched badly ghosts instead of freezing for a tick.

Vector density is what makes fast motion survive. At 320 px one vector covers
about 48x48 frame pixels at 1080p, so a hand, a ball or a thin limb moving fast
has no vector of its own: its block matches the background, the match score is
poor, and the bad-area mask freezes that patch to the nearest real frame for a
tick. The rest of the picture keeps moving, so the frozen patch reads as
"stutter in one area", which is the symptom a coarse grid produces. At 1280 px
a vector covers about 12x12 pixels, which is where FlowSync's engine runs.

The cost is quadratic in the level, so this is the expensive knob: 640 is 4x the
search of 320, 1280 is 16x. If the phone cannot hold the extra work, the
governor steps the output rate down and eventually pauses interpolation, so a
tier that is too heavy degrades instead of breaking playback.

The trade-off is SVP's own: greater smoothness always costs more visible
artifacts, and stronger artifact masking (which is the default) "can
dramatically reduce smoothness". The choice is stored in
`SettingsPrefs.smoothMotionSmoothness` and applies the next time a video opens.

A panel rate that is not an integer multiple of the source (24 into 60 is 2.5,
25 into 120 is 4.8) also judders whatever the setting, because the number of
in-between frames alternates. Match screen on a 120 Hz panel gives 5:1 for 24
fps and 4:1 for 30 fps, which is where the engine has nothing to smooth over.

### Where the engine lives

`ui/screens/player/motion/ComputeMotionEngine.kt` is a copy of
`smoothmotion-core` 0.1.0 (Apache-2.0) with three values parameterised in
`MotionTuning`. The app installs it through the library's documented extension
point:

```kotlin
val motion = SmoothMotion.create(context, config)
val effects: List<Effect> = listOf(FrameInterpolationEffect(motion.control) {
    ComputeMotionEngine(MotionTuning.fromMode(mode))
})
exo.setVideoEffects(effects)
motion.attach(exo)
```

Everything else (clock, governor, status, `bindSmoothMotion`) stays the
published library. When upstream changes the engine, diff it against the copy
in `ui/screens/player/motion/` and carry the same three tuning points over.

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
5. A 60 fps video reads "Not needed"; battery saver reads "Paused: battery
   saver"; a live stream reads "Paused: live stream".

## Removing it

Delete the `smoothmotion` version and libraries from the catalog, the two
`implementation` lines, the install/release/bind/unbind calls, the
`trackVideoSize` fallback, the settings switch and its strings, and the credit
line. Put Media3 and minSdk back if nothing else needs them.