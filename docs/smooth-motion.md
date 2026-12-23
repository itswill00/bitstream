# Smooth motion (experimental) - unstable

> **Experimental and unstable.** Frame interpolation can flicker, stutter, or
> corrupt the video on some devices and sources. It is off by default and should
> be treated as a testing feature.
>
> **Debug builds only.** Release builds do not create the controller, expose the
> settings page, or show the player chip/stats. The feature stays in the source
> for testing until it is stable enough to ship.

An optional player feature that turns 24, 25 or 30 fps video into 60, 90 or
120 fps by drawing in-between frames on the GPU. It is off by default: it costs
battery and makes the phone warmer.

## What it uses

- Library: [Ivorisnoob/smoothmotion-android](https://github.com/Ivorisnoob/smoothmotion-android),
  Apache-2.0, for the Media3 effect pipeline, the clock, the status types and
  the `ComputeMotionEngine` that estimates motion and warps the two real frames.
- The app does **not** ship or patch its own interpolation shaders or a CPU
  motion engine. The library's compute engine is used unchanged, so there is
  one motion pipeline to keep correct.
- Needs OpenGL ES 3.2. On a phone without it, or with a driver that rejects the
  shaders, `FrameInterpolationSupport.isSupported(context)` is false and nothing
  is installed.
- It times frames to the display and asks for the higher refresh rate itself.

## Where it is wired

`ui/screens/player/PlayerScreen.kt`:

- `MotionController(context, exo)` (in `ui/screens/player/motion/`) is created
  right after `ExoPlayer.Builder(...).build()` and before the first `prepare()`.
- The effect is installed with
  `exo.setVideoEffects(listOf(FrameInterpolationEffect(motion.control)))` only
  when smooth motion is enabled before the first prepare. Media3 decides once
  per player whether video goes through an effect pipeline, and an installed
  effect routes every frame through GL even while switched off, which changes
  the picture path (and can wash HDR out on some GPUs). Turning the feature on
  during playback reports `NeedsRestart` and applies on the next player.
- `motion.effectInstalled` tracks that decision.
- `smoothMotion?.release()` runs before `exo.release()`.
- The `PlayerView` keeps its shape through `keepKnownAspectRatio`, fed from the
  controller's `videoAspectRatio`, only while the effect is installed;
  `releaseKnownAspectRatio` runs in `onRelease`.
- **The player reports a video size of 0x0 while the effect is in the pipeline**,
  so the resolution badge falls back to the selected video track's `Format`
  (`trackVideoSize` in `onTracksChanged`). The aspect keeper keeps the picture's
  shape and zoom correct.

`ui/screens/settings/SmoothMotionSettingsScreen.kt`:

- A dedicated **Smooth motion** page under Settings > Playback owns the support
  and panel status, the on/off switch, the stats overlay switch and the frame
  rate cap. The quick sheet in the player writes the same prefs.
- The stored choice is `SettingsPrefs.smoothMotion`; the cap is
  `SettingsPrefs.smoothMotionMaxFps` (0 = match screen).

## Panel matching

A 120 Hz phone does not have to run at 120: the system can keep the app at 90 or
60. If the engine targets 120 while the panel sits at 60, every output frame
lands on one or two refreshes and the picture hitches. While the player is open
with the effect installed and enabled, the app sets the window's
`preferredDisplayModeId` to the supported mode closest to the engine target
(the highest mode for Match screen) and clears it on exit. The stats readout
follows the panel's real mode through `DisplayManager.DisplayListener`.

If the readout still hitches with `output` and `screen` equal, the GPU is
missing frames. Lower the cap (120 to 90 to 60) or the video resolution until
`output` holds steady.

## Rate control

`ui/screens/player/motion/MotionController.kt` drives the library's control
surface itself instead of the default facade governor:

- The gates are the user's switch, the effect being installed, an HDR video
  track (PQ/HLG, reported as `Paused: HDR video` because Media3's GL path can
  wash HDR out differently per GPU), a report from the shader program that the
  GPU cannot run it, and a source already at the output rate. Nothing pauses for
  heat, battery saver, live video or dropped frames.
- The output target is the lower of the stored cap and the panel's fastest mode
  at the current resolution, and never under 60.
- A source that already plays at the output rate is reported as not needed, and
  the engine refuses to draw for a pair that close.
- The panel mode is chosen among modes at the current resolution, so a rate that
  only exists at another size cannot resize the panel and glitch the picture.

## In the player

- An icon-only chip sits in the bottom action bar. It tints cyan while
  interpolation is running. It is shown when the effect was installed.
- Tapping it opens a sheet with the live state, an on/off switch, a **Stats on
  screen** switch, a **Match screen / 60 / 90 / 120** cap, a live rate chart and
  a two-column panel of counters: source and output fps, target, screen Hz,
  frames drawn and emitted, frame pairs, unmatched percentage and engine name.
- **Match screen** (the default) asks the engine for the display's own rate, so
  the output equals the panel and every frame is shown for the same time.
- **Stats on screen** shows a plain two-line monospace readout while a video
  plays, independent of the controls, so it can be watched with the chrome
  hidden. Tapping it opens the sheet.
- The counters come from `smoothMotion.control`, which the GPU writes; the
  overlay and the sheet poll it every 500 ms into Compose state.
- The cap is stored in `SettingsPrefs.smoothMotionMaxFps` (0 = match screen).

## Interface settings

Settings > Interface > Player covers the smooth motion chip, the live stats
overlay and the icon-only button switch.

## Device check

The emulator cannot run the engine (no ES 3.2); test on a phone with a 90 or
120 Hz screen.

```bash
adb logcat -s SmoothMotion
```

Look for the installed/engine lines, then a counters line every ten seconds with
`out=` near the screen rate.

Acceptance points:

1. With it off, playback takes the normal decoder-to-surface path: seek,
   quality switch, next episode, picture-in-picture, rotation and HDR are
   untouched.
2. With it on, a 24 or 30 fps SDR video plays smoother and the status line says
   so; HDR reads `Paused: HDR video`.
3. Subtitles do not regress: delay, a side-loaded track, the sync screen, and the
   embedded caption position.
4. The resolution badge still shows the real size.
5. A 60 fps video reads "Not needed". Nothing pauses on battery saver, a warm
   phone, a live stream or dropped frames.
6. Turning it on from the player sheet when it was off shows "On after the
   player is rebuilt"; closing and reopening the video installs the effect.

## Removing it

Delete the `smoothmotion` version and libraries from the catalog, the two
`implementation` lines, the install/release/bind/unbind calls, the
`trackVideoSize` fallback, the settings switch and its strings, and the credit
line. Put Media3 and minSdk back if nothing else needs them.
