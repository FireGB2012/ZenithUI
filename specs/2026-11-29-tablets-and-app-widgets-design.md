# Tablets, and other apps' widgets

Asked 2026-11-29, from comments: "does it support tablets" and "it's ALMOST perfect, it just
doesn't have app widget, can you please add app widget".

## What was found

- **Other apps' widgets were already in Zenith** (Widgets > From your apps, since the hosted widgets
  work: bind, set-up screen, pin requests, stacks, resize). They were at the very foot of the
  gallery, about three screens down on an A55, under all of Zenith's own, so people did not find them.
- **Some apps' widgets were hidden.** Android 11+ lists widgets only from packages the asking app
  can see (`AppWidgetServiceImpl.getInstalledProvidersForProfile` filters with `filterAppAccess`,
  checked in Android 16's code). Zenith's `<queries>` only saw apps with a drawer icon.
- **Tablets work**: the grid comes from the screen (`GridDensity`), 8 x 7 upright and 12 x 4 on its
  side on an 11-inch tablet, 8 x 5 on an unfolded Fold. Zenith asks to stay upright, which Android 16
  ignores on screens 600 dp and wider for apps targeting 36+ (Zenith targets 37).
- **But turning one reshuffled the home screen.** Each change of grid ran `LayoutBuilder.settle`
  into the new grid and saved it. Settled into fewer rows things move, and settled back they do not
  find their way home: with a full first page, 35 of 48 things were out of place after one turn on
  its side and back, and 8 had gone to page 2. Opening and closing a Fold did the same.

## What was done

1. **The App widgets card.** Near the top of the gallery, under Make your own, a card says how many
   widgets the phone's apps offer ("34 widgets from 12 of your apps", `WidgetApps.line`), with the
   icons of the four apps that offer the most (`WidgetApps.faces`). A tap scrolls down to the list
   (straight there with motion reduced). It is gone only when no app has a widget. The apps are
   looked for each time the gallery opens, outside the gallery/showcase switch, so coming back
   from a showcase does not count them again; the list no longer says "No app on this phone offers
   a widget" while it is still looking.
2. **More apps' widgets.** `<queries>` now has `android.appwidget.action.APPWIDGET_UPDATE`, which
   lets Zenith see every app whose widget receiver is exported. A receiver an app keeps unexported,
   in an app with no drawer icon, is still hidden: `QUERY_ALL_PACKAGES` would show it, but it needs a
   declaration to Play, so it was left for Gabriel to decide.
3. **Turning keeps the home screen** (`GridTurns`). On a change of grid the home screen is settled
   into the new grid as before, and the turn is kept: the grid it came from, the home screen before,
   and the home screen as the turn left it. Coming back to that grid, everything that still stands
   where the turn left it goes back where it was, put down first so nothing can take its place
   (`settle(first = ...)`). Only its place goes back: a folder given another app or a widget given a
   colour in between keeps that. Anything moved, resized or added in between stays as it is and is
   settled in around the rest. The turn is kept in its own preferences file (`zenith_grid_turn`), so it holds
   across Zenith being closed. `resolveGrid` writes the new grid and layout together.

## Checked

- `GridTurnsTest`: back and forth again and again changes nothing; a move, an add and a removal
  made on its side are kept; a folder or widget changed but not moved goes home as it is now; a turn from another grid is not used; a Fold folded and unfolded; the
  kept turn read back from text.
- `WidgetAppsTest`: the card's words and whose icons it shows.
- The tablet rig (Robolectric, project files `tools/tablet-rig/`), a real turn through Zenith with
  the window resized: 0 of 48 things out of place after sideways and back (35 before the change).

## Not done

- On a wide tablet the dock still spreads four apps across the whole width, and Settings and the
  gallery stretch to the full width.
- Tablets on Android 15 and older still stay upright, as Zenith asks.
- Nothing here has been on a real tablet or Fold yet.
