# The Search key in the dock

- Date: 2026-12-05
- Branch: `claude/project-thread-uaygph`, off `claude/project-thread-h2bdok` (PR #37, 122 / 4.2)
- Follows: `2026-11-09-ios26-home-screen-design.md`, which put Search in a pill between the page and
  the dock
- Status: built. Gabriel sent a picture of his home screen and asked for the pill over the dock to
  change, so that Zenith's home screen is laid out its own way. Of three ways (a key in the dock,
  Search under the dock, keep it as it is) he picked the key in the dock. The same evening he asked
  for more animation on it and liquid glass moves: those are under "Liquid moves" below.

## What it replaces

A small pill of glass, a magnifier and the word "Search", in the middle of the band between the page
and the dock. While a page turned its word gave way to page dots, and came back about a second
after the page settled. Tapped, its glass stretched into the search field.

## What it does now

1. **A round key at the end of the dock.** After the dock's apps, the same clear glass as the slab
   it stands on, with the magnifier on it in white and the names' shadow under it (`SearchKey`).
   It is 0.8 of the dock's icons across (`HomeGeometry.SEARCH_KEY_SHARE`), so it reads as a key
   and not as one more app. It leans to the finger as the other clear glass does, and stands still
   while the home screen is edited, when a tap on it opens nothing.
2. **The page dots on their own.** The band between the page and the dock holds the page dots,
   white with the names' shadow, the current one long and sharing its length with the next while a
   page turns (`PageDots`). A single page has nothing to tell apart and shows none; a second page
   brings the row in with its dot (`PageEffects.dotsShown`). Undo and the edit bar still stand in
   the band in the dots' place.
3. **Where the dock's places go** (`HomeGeometry.dockIconX`). The key is a place of its own after
   the apps, so a dock has its apps plus one.
   - While there is a column for each place (three apps and the key on the iPhone grid) they stand
     under the page's columns, the key under the last; with fewer they share the grid's width out
     between them, as the dock always has (`dockIconLeft`).
   - With more places than columns (a full dock: four apps and the key) they close up along the
     whole slab with the same gap between any two and at either end, measured from the key's glass
     and not its place, so the gap before the key is the gap between two apps. The icons are as big
     as that leaves room for, with a gap a fifth of an icon (`DOCK_GAP_SHARE`), and never bigger
     than the page's (`dockIcon`). On Gabriel's Galaxy A55 they are 170 px against the page's 182,
     about 12 dp apart.
   - Floating closes up round its apps and the key while they are fewer than four (`dockHugs`), its
     ends as far from them as its top and bottom are, the key's glass included (`dockSlabWidth`).
   - An empty dock keeps its whole slab: the key under the page's last column, and the words asking
     for an app centred in the room before it (`EmptyDockArrangement`).
   - With no dock, the key stands at the end of the band, under the page's last column, 36 dp across
     (`SEARCH_BAND_KEY_DP`, `bandKeyX`), beside the page dots.
4. **Search stretches out of the key.** Its glass goes from the key to the field on the same spring
   as before (`keyToField`), pouring rather than sliding (see "Liquid moves"), past the field a
   little and back into the key with a small wobble.
   The key's magnifier fades over the first 30% (`KEY_GLYPH_GONE`). The key stands at the end of
   the dock, so the glass sweeps across the field from there: the field's words show only inside the
   glass (`wordsWindow`), coming into view as it covers them rather than ahead of it on the page.
5. **Setup's preview** has the key in its dock, after the apps, the same way, and with no dock in
   the band.

## Liquid moves

Asked for after the key was built ("more animation on it, and crazy liquid glass"). Everything stays
inside Zenith's glass rules: flat clear glass, light only at the edge, one small bounce. The springs
are the ones Search already had (`STRETCH`, `SHRINK`); what changed is where the glass is drawn on
them, and two rings of light.

1. **It pours.** On its way out, the edges going the way the glass goes set off first and the ones
   behind follow (`keyToField`): ahead of the even pace by a sine bump, nothing at either end and
   `POUR_LEAD` (0.22) of the way half way, under a third (1/π) so that every edge only ever moves
   one way. The glass is drawn out long across the dock, like a drop pulled out of it, and closes up
   as it reaches the field. Up and down it leads less, so that with the field high on the keyboard
   the glass is never more than `POUR_TALLER` (0.6) of a key taller than it would be. Going back the
   same edges hang back, so the field is drawn into the key foot first.
2. **It lands like a drop.** Carried past the field by the spring it is wider than the field and
   squashes, `SQUASH` (2.5) times shorter for each part wider; carried on into the key it is
   narrower and stands up taller, as a drop does being swallowed. Neither by more than a quarter
   (`SQUASH_MOST`), and never squeezed to under four fifths of the key (`SQUEEZE_MOST`): the field is
   far wider than the key, so a little of its way back is a lot of the key's.
3. **Rings of light.** As the glass pours out, a ring leaves the key (`RingStyle.POUR`): a tap's,
   quicker (820 ms) and fainter, as the wallpaper dims behind the field. As it lands back in the key
   (2% open, `LANDS_AT`, before the spring settles it), a tap's whole ring splashes out from the key
   across the home screen (`SearchField`'s `onLanded`). With reduced motion there is neither.
4. **The page dots flow.** While a page turns, the long dot flows into the next: the two are joined
   by a neck across the gap (`PageEffects.dotNeck`, 4 x one's share x the other's: none at rest,
   whole half way), as tall as `NECK_THICK` (0.82) of a dot x the root of how joined they are, so
   it thins to a thread before it lets go. The two dots and the neck are drawn as one shape, its ink
   going from one dot's strength to the other's, so nothing is drawn twice where they meet; under
   `NECK_LEAST` (0.02) they are drawn apart.

## Kept

- The band's height (44 dp) and the dock's (102 dp), so the page keeps the room it had.
- How many apps a dock takes (`LayoutBuilder.dockLimit`: one for each column, never fewer than four).
- The search field itself: its answers, its keyboard, Back and a tap outside closing it.
- Glass, Floating and Icons only, and the switch that hides the dock.

## Checked

`HomeGeometryTest` (the places, the even gaps round the key, the floating hug, the empty dock, the
band key), `SearchKeyTest` (the pour, every edge going one way, the squash and the stand-up and
their limits, and the words' window) and `PageEffectTest` (no dots for one page, the neck). Pictures
from the JVM screenshot rig at the A55's size and insets: Dark, Light, Floating with two apps, an
empty dock, no dock, Icons only, edit mode, Search pouring out and back every 16 ms with both rings,
and a page turned a frame at a time for the dots.

## Not checked

On the phone itself: the key's lean and press, the field riding up on a real keyboard (the rig has
none, so its field stays low and the glass rises only a little, and the pour's rise is untried),
how the rings and the dots' neck run on the A55 in Lite, and TalkBack reading "Search".
