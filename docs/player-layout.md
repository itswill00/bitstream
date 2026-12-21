# Player controls layout

The player is a full-screen video with one set of overlays on top. The design
follows ExoPlayer's `PlayerControlView` and MX Player: a title bar at the top, the
transport in the centre, and a single bottom band for the seek bar and the
frequent buttons. Everything else lives in one settings gear, so the video stays
clear on both sides.

```
┌──────────────────────────────────────────────────────────────┐
│  TOP BAND: back · title/source · resolution · lock · gear     │
├──────────────────────────────────────────────────────────────┤
│  [telemetry]                                                 │  draggable readout
│  [resume / auto-next]                                        │  top-centre notices
│                                                              │
│                        CENTRE                                 │
│                      rewind / play / forward                 │
│                                                              │
│                  [seek / gesture feedback]                    │  centre, -104 dp
├──────────────────────────────────────────────────────────────┤
│  BOTTOM BAND: skip · seek + times · action bar (right)        │
└──────────────────────────────────────────────────────────────┘
```

## The zones

- **Top band** (`TopStart`, gradient): one row with back, a centred title and
  source (optional), the resolution pill, the lock and the settings gear
  (optional). The title is centred on the full band width and only slides aside
  when a long title would touch the side controls. It only grows as tall as what
  it is set to show.
- **Telemetry** (`TopStart`, draggable, optional): a two-line monospace readout of
  the interpolation stats. It is outside the controls, so it can be watched with
  the chrome hidden; tap it to expand into the full counters.
- **Transient notices** (`TopCenter`): resume and auto-next share one column.
- **Centre**: the transport (rewind, play/pause, forward). Transient feedback
  (seek pill, gesture HUD, scrub preview) uses the same centred slot, `-104 dp`
  up. A pinch shows the zoom factor in that slot too.
- **Bottom band** (`BottomStart`, gradient): the contextual skip button, then the
  seek bar with the elapsed time on the left and the duration on the right, then
  the action bar. The action bar is one centred, scrollable row of the
  frequent buttons: smooth motion (optional), subtitles, audio, speed, aspect,
  quality, source, next episode and episodes.

## The settings gear

The gear in the top-right corner opens a compact, content-sized dialog for
everything the player can change, following ExoPlayer's menu flow:

- **Playback**: speed, aspect, quality, source, volume boost.
- **Tracks**: subtitles, audio, subtitle style, subtitle sync.
- **Tools**: episodes, download, sleep timer, picture-in-picture, external player.
- **Smooth motion**: the interpolation dialog.

The main dialog lists those groups with their current values and opens each
group as a short submenu. Each row opens the same compact picker the direct
buttons use, so a concern has one implementation and two entry points.

## Custom button layout

Player settings offers **Button layout** inside the player, and Settings >
Interface > Player offers the same **Button layout** entry before a video is
open. Both open the editor over a dimmed preview, using the real player control
visuals and a grid. The settings entry switches to landscape automatically and
shows the same band preview (title, resolution, seek bar and action row) as the
in-player editor. The starting positions follow the player bands: corner buttons
at the top, transport in the centre, and the action chips stacked above the seek
bar.

Drag a button to move it. While dragging, it snaps to the screen centre, safe
margins, other buttons' centres, and other buttons' edges, with cyan guide lines
showing the match. Tap a button to open its size choices, **Choose action**, and
the eye toggle that hides or shows that slot.

The action picker covers every player action: navigation and transport, all HUD
chips, subtitle style and sync, volume boost, download, sleep timer,
picture-in-picture, and external player. Choosing an action that already sits on
another slot swaps the two; choosing an unused action frees the old one for
later while the physical slot keeps its position. Hidden slots stay dimmed in
the editor so they remain selectable and can be shown again. Reset returns
positions, sizes, actions and visibility to the default layout. Done or Back
saves the layout.

Positions are stored normalized to the safe drawing area, with a separate layout
for landscape and portrait, so rotating does not squeeze one orientation's
positions into the other. Moving one button leaves the rest of the band intact.
Actions that are unavailable for the current title, or turned off in Interface
settings, stay hidden while their slot, assignment and saved positions are kept
for when they reappear.

## Gestures

Tap toggles the chrome, double-tap the sides seeks by the configured step,
double-tap the centre toggles play/pause, a horizontal drag scrubs, a vertical
drag on the right changes the volume and on the left the brightness, a long press
boosts the speed, and a two-finger pinch zooms the video from fit to 3x. The
side-loaded captions are a separate overlay, so zoom does not move them.

## Rules that keep it tidy

1. **Every element belongs to a band or the centre.** Nothing is positioned at a
   guessed `y` in the middle of the screen.
2. **The action bar is the only button row.** It is right-aligned and scrolls when
   a narrow screen cannot hold every chip, so it never runs under the seek bar.
3. **Notices share one column.** Resume and auto-next stack instead of colliding.
4. **Feedback shares one slot.** Seek, gesture, zoom and scrub feedback all use
   the centred slot, so two of them cannot draw in different places.
5. **Compact mode is a width change, not a new layout.** Icon-only hides labels
   and grows the icons (20 to 22 dp) over a stronger scrim. The zones do not move.

## What Settings can hide

Every element above has a switch under Settings > Interface > Player: source,
episode title, resolution, action bar, seek bar, title, lock, settings gear,
smooth motion chip, stats overlay and icon-only. Hiding an element removes it from
its zone and the neighbours close the gap.
