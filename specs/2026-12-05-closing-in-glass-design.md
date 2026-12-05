# Closing an app in glass

- Date: 2026-12-05
- Branch: `claude/project-thread-uaygph`, off `claude/project-thread-h2bdok` (PR #37, 122 / 4.2)
- Follows: `2026-11-17-closing-on-one-ui-design.md`, `2026-11-16-liquid-coming-home-design.md`
- Status: built. Gabriel asked for the close to be Zenith's own, made of Zenith's own pieces: its
  Liquid Glass, the jelly its icons have under a finger, and its coming-home arrival.

## What it replaces

The close from 17 November: a solid card in the icon's colour filled the screen with the app's
icon blown up faintly on it, sat for a beat and went into the icon faster and faster over the
*Shrinking time*, landed flattened (*Squash as it lands*, 1.3 times as wide and 0.7 times as tall)
and gave way to the icon in 90 ms, with no landing and no ripple. The home screen was shown whole
and sunk back behind it, and came forward about the middle of its foot with no arrival of its own.

## What it does now

1. **A pane of glass in the app's colour.** The card an app goes home on is Zenith's Liquid Glass
   (`AppExpansion.inGlass`), tinted with the icon's colour, the wallpaper bending through it and
   its rim catching the light, with the app's logo on it at the size the app opens on. Its coat of
   colour is 86% while it fills the screen, so it reads as the app, and thins to 55% at the icon
   (`CloseRules.coatAt`), so the app turns back into glass on its way. No icon blown up on it. A
   picture of the app, where there is one, lies over the glass and gives way as it shrinks.
2. **On a spring of its own.** Its size and its middle go home together on the *Shrinking* spring
   (stiffness 300, damping 0.86), setting off at once and slowing as it gets there, a hair past the
   icon's size. No beat, and no speeding up into the icon (`shrinkCard` in `HomeScreen`).
3. **The icon takes it.** As the card all but fills the icon (2% of the way, `CloseRules.GULP_AT`)
   the icon is shown under it and takes it back with the jelly it answers a finger with
   (`AppLanding.gulp`, read by `jellyIcon`). It is sent off at speed from its own size, never made
   smaller and let go, so it squishes in by *Jelly as it lands* (12%) and springs back on the
   landing's spring (380, 0.5), a little past its size, coming to rest within half a pixel. It
   lights up from its middle as far as it is pressed in, as under a finger
   (`CloseRules.gulpLight`), and not as it bounces back. Only the icon squishes: its name stays.
4. **The card melts into it** over 110 ms (`CloseRules.MELT_MS`), still shrinking, so an icon
   drawn its own way (glass, 3D, a shape of its own) takes over with no jump.
5. **A ripple.** The icons round it are knocked back by *Ripple round the icon* (12 dp) and swing
   home on the landing's spring, a little slacker, so they trail the jelly. The icon itself stays
   where it is (`LaunchMotion.pushFrom`): its tile's middle is under the icon's, for its name, and
   it used to be knocked down by its own ripple. Not in the drawer or a folder.
6. **The home screen comes home.** After Android's own close it arrives the way Coming home says,
   liquid by default, its wave starting at the icon the app goes into, and it comes forward about
   that icon on the Return spring: as it does after an unlock.
7. **Zenith's own apps** (Connect) close the same way, the home screen arriving round the icon
   too, unless they close over the drawer or a folder, where it only comes forward.

## Kept

- On One UI with gestures the card goes up at once, full size, and waits until One UI's still
  picture is past (`AndroidClose.Plan.cardFirst`, 600 to 900 ms), and a Galaxy is not answered:
  see `2026-11-17-closing-on-one-ui-design.md`.
- The card fills the screen at the start (`CloseRules.CARD_START`), solid from its first frame.
- The icon's name stays on show while its icon waits for the card.
- Off the screen towards where the app lives (`CloseAway`), or into the middle with nowhere to go:
  on the same spring, straight, gone as it gets there, with no jelly.
- Closing Plain, the Pixel handshake and its swell, and how long Zenith waits for Android.

## Settings

Advanced animation settings, Closing an app:

- *Shrinking time* and *Squash as it lands* are gone, for *Shrinking stiffness* (40 to 1200),
  *Shrinking damping* (0.30 to 1.20) and *Jelly as it lands* (0 to 30%). A value saved for the
  old ones is kept as it was saved, and does nothing.
- *Landing stiffness* and *damping* run the jelly's spring back, as well as an icon landing with
  no card.
- The presets: Fluid 220, 0.96 and 5%; Bouncy 320, 0.72 and 20%; Dynamic 0.96 and 7%; Sweet 0.80
  and 16%; Classic 300, 0.80 and no jelly; with movement reduced 520, 1.00 and no jelly.
- The preview at the top of the page plays it: the glass card goes into the icon, which squishes
  in and lights up, while the home screen comes forward about it.

## Limits

- Not seen on a phone yet: only in the JVM rig set up as Gabriel's A55.
- Before Android 13 there is no lens to bend the wallpaper with: on Android 12 the wallpaper is
  softened under the coat instead, and over a live wallpaper, or before Android 12, the card is a
  frosted pane in the icon's colour, lit from the top, as every tinted pane of glass is there.
- A folder the app goes into only knocks: it has no jelly of its own to take the app with.
- Swiping to another page while the card goes home leaves it behind for a moment.

## Checked

- `CloseRulesTest`: the glass's coat from 86% to 55%; the icon taking the card at 2% and the 110 ms
  melt; the light as far as the icon is pressed in, and none as it bounces back; the card going up
  at once on One UI with gestures, for a card or a picture.
- `LaunchMotionTest`: no squash; the icon not knocked about by its own knock; `knockVelocity` both
  ways.
- `AnimationTuningTest`: the new numbers in their place, every preset's, and the old ones kept as
  saved but doing nothing.
- Frames from the JVM rig, `closingMailOnOneUi`, as on Gabriel's A55, before and after.
