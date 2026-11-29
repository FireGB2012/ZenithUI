# The drawer and the pages as one picture, in Lite

- Date: 2026-11-29
- Branch: `claude/project-thread-v1jnzx`, on top of the new app icon (PR #30), from 118 / 4.0.2. No
  new version: no APK was asked for.
- Status: built. From comments under the video, on phones nobody here knows: "its kinda laggy its
  good, but you need to optimize the liquid glass", and "on the home screen it's so laggy even when
  I turn it on lite and reduced the animation ... it's laggy on the home screen when I pull the app
  drawer".

## What was looked at

The JVM perf rig (`tools/jvm-perf-rig/` in project files) at the A55's size, in Lite and in Full,
with a slow pull of the drawer (up 14 px a frame, then held half way with the finger trembling, then
let go) and a slow drag of a page (12 px a frame, held part way, let go) on a page of glass icons
and glass widgets. It counts the layers Zenith has to draw again on each frame. Before this, in
Lite, on every frame of the pull:

- **The home screen behind the drawer was drawn again.** It sinks back as the drawer comes up, so
  every pane of glass on it moved across the wallpaper, and a pane that moves takes a new piece of
  wallpaper: every widget, icon, the dock and Search, drawn and shaded again, behind a drawer that
  hides them.
- **So was the drawer.** It slides in by being placed further up on each frame, so the glass in it
  (Search, the close button, the tabs, the app tiles) moved across the wallpaper too.
- **The apps rose one by one** in their rows as it opened, each its own little animation.
- **The veil** that dims the wallpaper behind the drawer (Lite, and Clean) changed how dark it was
  drawn on every frame, so what it was drawn in was drawn again with it.

A page turn was the same story: a slow swipe across a page of glass icons drew every pane on both
pages again on every frame, about 26 of them.

What the rig cannot do is time the drawing on a phone: its stand-in for Android's renderer keeps no
pictures between frames, so a picture kept whole costs it as much as one drawn afresh. How many
layers are drawn again is what it can count, and that is what is compared here.

## What changed

- **Something that only moves is drawn once and then moved as a picture** (`HeldPicture`). Android
  keeps such a picture between frames and only moves, fades or grows it, as long as nothing in it
  changes. Held this way:
  - the home screen behind the drawer and the library, in every mode, while either covers it;
  - in Lite, the drawer or the library while it slides (`DrawerSlide.held`): once it is still it is
    drawn as it is again;
  - in Lite, the pages on the screen while they turn (`PageEffects.held`).
- **Glass that is held keeps one piece of wallpaper** (`GlassPlace`, `LocalGlassPlace`), so nothing in
  the picture changes:
  - behind the drawer, a pane keeps the wallpaper it was showing, and takes its true place again
    once the drawer has gone;
  - in Lite, a pane on the drawer or on a turning page shows the wallpaper of where it will rest
    (`GlassAtRest`), however it is moved, grown or turned on the way, to the nearest whole pixel so
    the same place worked out on every frame is the same place. Coming to rest there, nothing
    jumps. Still, a pane is where it is, to the fraction.
- **In Lite the apps come in with the drawer** already in their places (`DrawerRise.oneByOne`), and
  the icons on a page no longer drift apart as it turns (`PageEffects.drifts`): both meant drawing
  every one of them again on every frame.
- **The veil fades on a layer of its own** (`DrawerFrost.veilShown`): drawn once at the same
  darkness as before, and only faded.

## What the rig shows after

Layers drawn again, before and after, at the A55's size:

| | Lite | Lite, reduced motion | Full |
|---|---|---|---|
| Drawer pulled up slowly (52 frames) | 378 → 101 | 378 → 99 | 380 → 193 |
| Drawer held half way (40 frames) | 284 → 42 | 282 → 42 | 288 → 128 |
| Drawer let go (50 frames) | 193 → 72 | 193 → 71 | 196 → 113 |
| Page dragged slowly (42 frames) | 1079 → 188 | 1076 → 167 | 1060 → 1112 |
| Page held part way (30 frames) | 821 → 69 | 822 → 64 | 844 → 871 |
| Page let go (50 frames) | 735 → 111 | 733 → 107 | 733 → 735 |

What is left on the pull is one layer as big as the screen that holds the others, which costs
little to draw again when what it holds is kept. What is left on a page turn is the widget under
the finger (its light follows the finger), the ring of light where the finger went down, and the
dots under Search. In Full a page turn is as it was: the same layers are drawn again, and how many
times differs more from one run to the next than from before to after (four runs of each: 1060 to
1109 times on the drag before, 1084 to 1112 after; 741 to 847 held before, 818 to 871 after).

## What it looks like

In Lite, while the drawer slides or a page turns, its glass shows the wallpaper of where it is
going rather than where it is: the drawer's close button, on its way up, is already the colour of
the top of the screen. Once it is still, nothing changes. Behind the drawer, in every mode, the
home screen's glass stays as it was as the screen sinks back, under the blur or the veil.

## Not changed

Full keeps all its motion: the apps still rise one by one, the icons still drift on a page turn,
and the drawer and the pages draw their glass where they are on every frame. The only change in
Full is the home screen held as one picture behind the drawer and the library, and the veil.

## Costs

A picture kept whole is the size of what it holds: the screen, for the home screen, the drawer and
a page, held only while they move or are covered, and let go once they are still.

## Untested on a phone

All of it, on the A55 and on the commenters' phones, which nobody here knows. The frame check in
Settings (Motion & feel, Performance) is what to ask for: a screenshot of it after a few pulls of
the drawer. "My phone isn't fully compatible" was not looked into: what that commenter saw is not
known.
