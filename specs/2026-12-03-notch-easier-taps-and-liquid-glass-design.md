# The Zenith Notch: a drop to tap, a card for everything, and Liquid Glass

- Date: 2026-12-03
- Branch: `claude/project-thread-h2bdok`, off `claude/project-thread-iljzfi` (b48ccfd, 120 / 4.1.1
  with lean Connect, PR #36)
- Follows: the Notch of `2026-11-16-zenith-build-brief-design.md`, and Zenith's glass as
  `2026-11-15-apple-liquid-glass-design.md` and `2026-11-19-glass-themes-design.md` have it
- Status: built. Gabriel: "make the dynamic island thing much better and easier to click and add a
  liquid glass version". Then: "it feels like the camera is off" (asked which way; no answer yet).

## Why it was hard to tap

The Notch is a window over other apps (`TYPE_APPLICATION_OVERLAY`). Android puts the status bar's
window above every such window, and the status bar keeps every touch that lands inside it. On the
Galaxy A55 the camera is a hole 66 px (23.5 dp) across, centred at (540, 55) px, and the status bar
is 110 px (39 dp) tall, both read off his screenshots: the Notch, 26.5 dp tall round the camera,
sits wholly inside the status bar. A finger on it went to the status bar; only a strip just under
it (`SKIRT`) took a tap. A tap on the Notch itself cannot be had without an accessibility service,
whose windows sit above the status bar, and the README says why the Notch is not one: Play allows
them only for accessibility, and the tap-install copy leaves them out.

And at rest it took no tap at all: only music, calls and notifications opened into a card. The
tap-install copy he uses has no notification access, so for him nothing on the Notch ever opened.

## What changes

1. **A drop to tap** (`IslandGeometry.drop`, `NotchDrop`, `IslandDrop`). Where the status bar
   reaches below the Notch's middle (`reachable` false: most phones with a camera in the screen),
   while the Notch shows anything, at rest included, a drop runs out of its middle and hangs just
   under the status bar: 22 dp across, its middle 3 dp under the status bar's foot, joined to the
   Notch by a neck that curves into each (`NotchFigure`), with a small arrow in it. It takes a tap
   on it or within 10 dp of it (`NotchDrop.tapTop` to `tapFoot`, `tapWidth`), and gives a little
   under the finger; nothing else takes a touch from the app under it. It follows the Notch when it
   is nudged sideways, not up or down. Settings → Zenith Notch → **Drop to tap** turns it off
   (`IslandSettings.drop`, saved as `drop` only when off); it is offered only where there is one.
2. **Every Notch opens** (`IslandKind.card`). Music, clocks and notifications open their own cards
   as before; the pill at rest, the charger and the ringer open a new status card: the battery (how
   full, charging and how long to full, battery saver), the flashlight, and the ringer. So a tap
   always does something, notification access or not. A tap on the bubble beside the Notch opens
   what is in the bubble.
3. **Liquid Glass** (`NotchStyle.GLASS`, Settings → Zenith Notch → Style). Black stays the default:
   it is the camera's own black, and the camera disappears into it. Glass is dark glass: see below.
4. **The camera's own hole** (`CameraHole`, `cameraHole`). The cutout's box can be looser than the
   hole: on some phones it reaches up to the screen's edge or down to the status bar's foot, so its
   middle is not the hole's. From Android 12 the cutout's own outline (`DisplayCutout.cutoutPath`)
   is the hole itself, and wins whenever it is round and where the box is; the window's place is
   rounded, not cut, to the pixel. *(Checked)* On his A55 the box looks to be the hole already: in
   his screenshot of 19 November, Zenith drew the Notch at rest, camera-sized, at exactly (507, 22)
   to (573, 88) px. If the camera still looks off there, Size and position nudges it; which way it
   is off decides any further fix.
5. **Smoother**: the Notch's window keeps one size while the pill moves, growing at once and
   shrinking only once it has settled (`frame` in `IslandCompact`); before, a window as big as its
   content was laid out again on every frame of every spring. The card grows out of the drop (or the
   pill, where there is no drop) and folds back into it, and takes over the frame it is first drawn
   (`onReady` → `NotchMotion.covered`), so the two are never seen at once, which glass, see-through,
   would show as a darker patch with two rims.

## Two windows, one shape

A window is a rectangle, and the Notch's has to take touches: Android draws a window over other
apps that takes none at most 80% solid (a window that lets touches through to another app is capped
at the "maximum obscuring opacity"), which would show the app through the black. So the Notch is
drawn in two windows that meet at the split line (`splitPx`: the status bar's foot, or the pill's,
if lower):

- the Notch's own, from the pill's top to the split line, inside the status bar, which keeps every
  touch there anyway, so it takes nothing from the app; 8 dp wider either side for the glass's
  shadow, still inside the status bar;
- the drop's, from the split line to 10 dp under the drop, 10 dp either side of it: touchable while
  the drop hangs or is still drawn, and the only place the Notch takes a touch from an app.

Both draw the same `NotchFigure` from what they share in `NotchMotion` (the pill's width and height
now, how far the drop has run out, the press), in a space whose x is the camera's middle and y the
screen's top, each moved to where its window is and clipped to it, so the two halves are one shape
and nothing is drawn twice. Their widths are even numbers of pixels and both are centred with the
same shift, so they share a middle line to the pixel. The card's window draws the whole shape while
it is up. Settings' preview places the same pieces at the same places in one screen.

*(My call)* **A drop, not a taller pill.** I built the pill growing down below the status bar first
and drew it at the A55's sizes: the camera sat in its top third and looked off-centre, and to be
tapped it needed bands of window under it that took touches from the app (26 dp under the status
bar, 20 dp at rest). The drop keeps the camera in the middle of the pill and takes touches only
where it is drawn.

*(My call)* **The drop hangs at rest too.** Otherwise, on the tap-install copy, which has no music,
calls or notifications, there would be nothing to tap but a few seconds of charger or ringer. With
**Battery and status at rest** off, at rest there is no pill and no drop; **Drop to tap** off,
none at all. Not in full screen (there is no status bar over the Notch) or when it is hidden.

## The glass

Over other apps there is nothing for the Notch to bend: it cannot see the app under it, and
Android's window blur is off on many phones (and not one Zenith asks for in Lite). So the glass is
made from what it can know, as glass lying in glass is (`drawNotchGlass`):

- **A dark, flat face**: black at 76% on the pill, 88% on a card, whose words sit over an app. The
  app shows through, faintly. No sheen, no shading of a slab.
- **The theme's light at the edge**: the same hairline and soft light just inside it as every pane
  (`drawRim`), brightest at the corner up and to the left and at the one opposite, in the theme's
  colours (white in Liquid Glass, green into violet in Aurora, ice in Frost), lit across the pill and
  its drop as one pane (`NotchFigure.lit`, which reaches down as the drop runs out, so the light
  never jumps). The card's runs round the whole shape, neck and all.
- **A dark well round the camera** (`LENS_WELL`, 1.35 times its radius), feathered, so the lens
  sinks into the glass instead of showing as a black dot in grey.
- **A soft shadow**, small (5 dp, 1.5 dp down), so the pill's fades out inside the status bar
  where its window ends; a card's is deeper.

*(My call)* **Black is still the default.** The point of a notch is that the camera vanishes into
it; glass shows where the lens is. It is one tap away on the Notch's page, where each style is drawn
as itself over a light app, where they differ most.

*(My call)* **No window blur.** It would be real frost, but it is a whole-screen GPU cost through
the compositor, it is switched off on many phones and in battery saver, and it cannot be tried in
the cloud. If it is wanted, the place is a Dialog-type window with `setBackgroundBlurRadius`.

## The status card

| | |
| --- | --- |
| Battery | Its level, large; "Charging · full in 1 h 5 min" (`BatteryManager.computeChargeTimeRemaining`), "Charging", "Charged", "Battery saver on", "Low battery" or "On battery" (`IslandRules.batteryWords`; the service's `charging` is the charger being in, so "Not charging" would only ever have meant "on battery"). A tap opens Android's battery page. |
| Flashlight | On and off (`Torch`), lit white while on. |
| Ringer | Ring to vibrate and back (`IslandRules.nextRinger`). Into or out of silent Android allows only with Do Not Disturb access, which Zenith does not ask for, so from silent it opens Android's volume panel. |

*(My call)* **Two buttons, not a control centre.** The flashlight and the ringer are the two a
launcher can work without asking for anything more; Do Not Disturb would need its own permission
page, and the Quick Toggles widget already opens Android's.

## Saved

`IslandSettings.style`, under `look` ("glass"), only when it is not black. An early island had a
`style` key of its own ("glow"), which is never read as this. `IslandSettings.drop`, under `drop`,
only when off. Looks and Connect carry both with the rest of the Notch's settings; an unknown look
is black.

## Seen

In a JVM rig at the A55's size (`w384dp-h832dp-450dpi`, its hole and status bar), over his own
screenshots with the status bar's icons laid back over the Notch as Android draws them: at rest,
music, charger, a call and a message, black and glass, over a dark app, his home screen and a light
app; glass in Aurora and Frost; the status, music and message cards; the status card opening out of
the drop frame by frame; and Settings → Zenith Notch with the A55's cutout and status bar put into
the window's insets. Shots in project files, `zenith-notch/`.

## Not done

- Never tried on a phone: the drop's window, its touches under One UI's status bar, and the glass
  over real apps were all seen in the rig only.
- On a crowded status bar (his has the network speed, Do Not Disturb, bedtime and mute) the
  wider pills reach under the status icons, which Android draws over them. That was so before; the
  Notch has to stay centred on the camera, and nothing says where the icons start.
- At rest the pill shows the battery the status bar shows beside it. Also as before (Battery and
  status at rest).
