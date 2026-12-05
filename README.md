# Zenith UI

A launcher for Android that looks like an iPhone on iOS 26, Liquid Glass and all, with twists of
its own, on top of Android's customisability — built entirely in Jetpack Compose.

Every screen is being rebuilt that way, one at a time
([`specs/2026-11-09-ios26-home-screen-design.md`](specs/2026-11-09-ios26-home-screen-design.md)).
The home screen is done. Folders, the menus you get when you hold something and edit mode come
next, then the app drawer, search's results, the widget gallery, Settings, setup, and last Zenith
Plus, Aura and the island; until its turn each looks as it did on 4 November 2026. Zenith has one
look, light or dark, with iOS blue for actions: the six colour themes are gone
([`specs/2026-11-10-no-colour-themes-design.md`](specs/2026-11-10-no-colour-themes-design.md)).

## First run

Setup is Liquid Glass from end to end: frosted cards over soft light that drifts across the theme's
page (and leans with the phone, in Liquid Glass), one glass button at the bottom that never moves,
spring transitions, entrances a beat apart, a tick under each tap and glass dots for where you are.

1. **Hello** — "hello", large, fading and scaling in with a soft glow behind it, cycling through
   other languages; then **Get started**.
2. **Your name**, used across the launcher. Stop typing and setup answers back: "Nice to meet you,
   Gabriel." pops up under the field. It can be skipped.
3. **Pick a theme** — the four themes as small cards, each drawn in itself, and Auto, Light or Dark
   under them. A tap turns the whole of setup into that theme there and then, the phone included.
4. **What goes on it?** — the widgets for page one (Clock, Toggles, Battery, Calendar, Note) and the
   grid: iPhone, which it starts on, Compact, Balanced or Roomy. A live phone shows each choice.
5. **Putting it together** — not a fake wait: while it runs, the launcher reads every launchable
   activity, picks a dock from your dialer/messenger/browser/camera, groups apps into folders by
   their declared category and places the widgets you chose, and the phone on screen is put back
   together a piece at a time, with a tick for each. The home screen it builds is on the new look:
   the grid you picked, the iPhone's icon shape, colour widgets, the glass dock and your theme.
6. **Optimizing Zenith** — real work, in this order (`OptimizeJob`): every app and its name read
   again; every icon drawn at the drawer's size and kept in memory, so the drawer never draws one
   as it moves; each icon's colour, for the drawer's By colour; the wallpaper's softened copies the
   glass shows; the glass's shader and the blur behind a sheet drawn once, out of sight
   (`GraphicsWarmUp`), so the phone has them ready; and what setup chose written to disk. A glass
   bar fills as it goes, with the job in words ("Caching app icons… 42 of 118"), the percentage and
   the time left, both worked out from the work done (`Optimizing`), never a clock. After three
   seconds **Finish in the background** lets you move on; the work carries on.
7. **Zenith Plus**, where it is on offer: what it adds, the prices in full, and a "Not now" as easy
   to hit as the yes.
8. **Three quick moves** — swipe up, hold an icon, hold an empty spot — and **Take me home**: a ring
   of light from the button, the phone lights up, and it grows into your home screen as setup's
   glass dissolves around it.

## Home screen

From the top: Android's status bar; the page, with its widgets and icons; the page dots; the dock,
with the Search key at its end. Nothing else is drawn: no greeting, no search bar across the page.
(Those settings are still kept, for old backups and Looks.)

- **The iPhone grid** (Settings → Home screen → Grid → **iPhone**, `GridDensity.Four`) — four across,
  with rows spaced like an iPhone's: a row is never more than 1.09 times as tall as a column is wide
  (`HomeGeometry.IPHONE_ROW_RATIO`). On a tall phone the grid stands at the top, and what it does not
  need is left under its last row, above Search, as an iPhone leaves it. From 600 dp across, a tablet
  or an unfolded phone, it is Balanced. Compact, Balanced, Roomy and Custom are still there, with the
  numbers they always had.
- **Tablets and folding phones** — the grid is worked out from the screen, so a tablet gets more
  cells, not bigger ones: an 11-inch tablet is eight by seven upright and twelve by four on its side,
  and an unfolded Fold eight by five. Android 16 turns every app on a tablet whatever it asks for, and
  each turn changes the grid. The home screen is settled into the new grid, and the one from before
  the turn is kept (`GridTurns`, in its own preferences, `zenith_grid_turn`): turning back puts
  everything still standing where the turn left it back where it was, and only what was moved,
  resized or added in the meantime stays as it is. Opening and closing a Fold works the same way.
- **Icons** are cut to an iPhone's rounded square, its corners continuous (the **iPhone** shape),
  72% of a cell's width (56 to 78 dp), a little bigger than an iPhone's, and 80% with **Larger
  icons, with no names** (Customise), which take the room their names had. Each app's logo stands
  off its tile as on iOS 26 (`LogoLift`): a soft shadow straight down under it, its face lit from
  above, and a hairline of light on its edge. Their names are white with a soft shadow on the home
  screen, in light and in dark, as on an iPhone, and in an open folder; the drawer keeps its own ink. See
  `specs/2026-11-16-3d-logos-and-bigger-icons-design.md`.
- **Widgets** are square: Small (2×2), Medium (4×2) and Large (4×4), with one corner radius, each with
  its name under it like an icon's (another app's widget shows its app's name). On the iPhone grid a
  widget reaches a few dp past its icons at the sides (`HomeGeometry.widgetReach`), so a 2×2 is
  exactly square. Any other size still works, from the smallest a widget allows to the whole page.
- **Search** is a round key of clear Liquid Glass with a magnifier on it, at the end of the dock after
  its apps, a little smaller than they are so it reads as a key and not as one more app (`SearchKey`).
  With the dock hidden it stands at the end of the band above where the dock would be, under the
  page's last column. The page dots stand on their own in that band, between the page and the dock,
  and only once there is a second page (`PageDots`). See
  `specs/2026-12-05-search-key-in-the-dock-design.md`.
- **The dock** is a floating slab of Liquid Glass, inset from the screen's edges, with an app for each
  column (four on the iPhone grid) and no names, its corners as round as an iPhone's. **Glass** and **Floating** are both that slab
  (Floating closes up round fewer than four apps); **Icons only** is the icons on the wallpaper.
- **Widget look** (Customise, and Settings → Home screen): **Colour**, solid like iOS's own widgets,
  each kind in colours of its own — the Weather a sky, blue by day, deep blue at night and grey under
  cloud, the Calendar a white page with a red weekday — and darker in dark mode; or **Glass**,
  Zenith's Liquid Glass tinted by the wallpaper, with white words in light and dark (`WidgetLooks`,
  `WidgetColours`). Other apps' widgets draw themselves either way.
- **A phone that already had Zenith** is asked once, the first time this version opens: "Zenith has
  a new look", with **Switch to the new look** (the iPhone grid, the iPhone icon shape, colour
  widgets and the glass dock; apps and widgets keep their order, though some may move to another
  page) or **Keep my home screen**, which changes nothing (`NewLook`, `NewLookSheet`). It needs one
  of the two answers and is not shown again; a backup from before it asks again. Until a home screen
  is on the new look, Customise offers **Use the new look**. A new install starts on it.

### The five twists

Zenith's own, on top of the iPhone's layout:

1. **Light that moves with you.** Tilt the phone and the glass catches the light on its rim and face,
   and icons, widgets and the dock float a hair above the wallpaper, moving a few dp against the tilt
   (the dock half as far), so the wallpaper reads as deeper. The way you hold the phone is the rest
   pose, not upright: it slowly follows how the phone is held, and a still phone stops redrawing
   (`rememberTilt`, `TiltRest`). **Tilt shine** turns the light and the floating off together.
2. **Glass made from your wallpaper.** The dock, Search and the glass widgets take on a tint of the
   wallpaper's own colour where each one sits, with a soft glow of that colour under it
   (`GlassTint`). Change the wallpaper and the glass follows.
3. **Liquid Search.** Tap the Search key and its glass pours out of the dock into a wide search
   field that rides up on the keyboard: its leading edge runs ahead and the rest follows, drawn out
   like a drop pulled from the key, a ring of light leaving the key as it goes, and it lands with a
   small squash, the page dimming and softening behind it (`SearchField`, `keyToField`). Typing shows the apps that
   match, found the same way the drawer finds them (`AppSearch`), and the drawer's answers: a sum, a
   conversion, Android's settings, "Search the web for …". The field's words show only inside the
   glass, coming into view as it sweeps over them. Tap outside or press back and the field is drawn
   back into the key foot first, stands up in it for a moment like a drop swallowed, and a ring of
   light splashes out from the key across the home screen.
4. **A drop on the glass.** Tap an empty bit of wallpaper, or double tap, and a ring of light runs out
   from the finger across the screen: every pane of glass lights up, rim and face, as the ring passes
   over it, and the icons and colour widgets catch a faint gleam (`GlassRing`).
5. **Jelly icons.** Press an app, a folder or a dock icon and it squishes and lights up from under the
   finger, then springs back with one small bounce (`JellyIcon`). On the home screen icons always do this;
   the Pressing setting applies everywhere else.

With movement reduced nothing floats, there is no ring, the search field fades in rather than
stretching, and a press is a small one with no wobble.

### Arranging it, and the rest

- **Free placement** — every page is a `columns × rows` grid; long-press any icon, folder or widget
  and drag it to any free cell. A drop hint shows where it will land.
- **Everything lines up** — icons and widgets keep to whole rows. A widget's frame runs from the top
  of its first row's icons to the bottom of its last row's icons, with its name under it in the strip
  the icons' names share, so the space under a widget is the space under any icon; across, it runs
  from the left edge of the icon in its first column to the right edge of the icon in its last, and
  on the iPhone grid a few dp past them. A dock of three apps and the Search key stands on the
  same columns as the page. One
  class, `HomeGeometry`, works out every position in whole pixels. (Zenith Plus free placement still
  puts things anywhere.)
- **Folders** — drop one app onto another to create a folder; drop onto a folder to add to it.
  Tap a folder and it pours out of its tile as a pane of liquid glass, as iOS 26's folders look:
  its name big and bold above it (tap it to rename), its apps three by three with their names and
  badges, nine to a page with page dots; long-press an app inside to take it out. See
  `specs/2026-11-17-liquid-glass-folders-design.md`.
- **Remove** — drag to the "Remove" target at the top.
- **Resize** — in edit mode every widget has a corner to pull: a short arc of white round its
  bottom-right corner. Pull it and it follows your finger, while the widget snaps to whole cells
  and rows as you pass them, a thin outline shows the size asked for and a capsule of glass says it
  ("4 × 2"); it can be any size up to the whole page (a widget stops at the smallest its design
  allows). A size with no room turns the outline red rather than pushing anything aside. A whole
  pull is one change for Undo. An app gets the same corner from **Resize** in its menu, which starts
  edit mode; bigger than 1×1 it becomes a super icon, its icon stretched to fill the space. One of
  Zenith's widgets also has its named sizes in its menu (Small, Medium, Wide, Tall, Large), each
  taken where it stands or at the closest opening on its page (`Reshape.resized`).
- **App drawer** — a sheet that tracks your finger: drag up anywhere on the page and it follows,
  release and a fling (or the halfway point) decides whether it opens or falls back. Close it by
  dragging down anywhere — the handle, the header, the search row, or the app grid once it is
  scrolled to the top (nested scroll hands the gesture over) — or with back, or the X. The home
  screen blurs and scales behind it in step with the drag. The single-line search field sits at the
  *bottom*, next to your thumb; it searches installed apps and falls through to Google: enter opens
  the first match or, when nothing matches, the web search.
- **The drawer, your way** (Settings → Apps): A to Z, Most used (counted on the phone as apps are
  opened), Newest, or By colour (each icon's main colour, round the wheel, greys last:
  `DrawerSort`, `IconColour`); as many columns as the home screen or three to six. Along the top,
  tabs you make — **+** for a new one, a name and the apps ticked into it, a hold to change it —
  and **Work** on a phone with a work profile, whose apps open there. A to Z, a long list gets an
  index down its right edge: drag along it and a lens of glass beside the thumb shows the letter,
  the letters near it swell out like a Mac's dock, the list jumps with a tick at each.
- **Search that answers** — above the apps it finds: a sum (`2+2*3`, `15% of 80`, `80 + 15%`:
  `Calculator`), a conversion (`5 km in miles`, `30 c to f`, `2 cups in ml`: `Units`), each a pane
  that turns over as you type and copies at a tap; Android's settings by name ("blue" finds
  Bluetooth: `SettingsLinks`); and any app's shortcuts by their names. A search spans the work
  apps too. The Search key's field gives the same answers.
- **Every menu is a bottom sheet** — item menus, Customise, wallpapers. Nothing needs a second
  hand. Settings and the widget gallery are pages of their own, the full height of the screen, on
  one shell (`ui/common/FullPage.kt`): a bar with a way back and a way out, pulled down to close.
- **Dock** — the slab of glass described above, with the Search key after its apps. It takes one
  app for each column of the page, and never fewer than four. While there is a column for each app
  and the key they stand under the page's columns, or spread across the slab when there are fewer
  (`HomeGeometry.dockIconLeft`); a full dock closes them up along the whole slab, the same gap
  between any two, the key's glass included, and at its ends, its icons a little smaller than the
  page's (`HomeGeometry.dockIconX`). Pin from any app's long-press menu.
- **Edit an app** — long-press it on a page, in the dock or in the drawer → **Edit**: a name of
  your own, an icon from any installed icon pack (a grid of the pack's pictures, the one it draws
  this app with first, with a box to find one by name) or one of your photos (Android's own
  picker, no permission), and **Hide name** for that one icon. It is kept per app (`AppEdit`), so
  the drawer, the dock, folders and search all agree, and a renamed app is found under its new
  name. A photo stays in Zenith's files; a backup taken to another phone gives that app its own
  icon back.
- **App shortcuts** — the top of an app's long-press menu lists what it offers from its icon (a
  route home, one chat), as Android's own launcher does. A tap runs one; the button beside it puts
  it on the page as an icon of its own (`ShortcutCell`), the shortcut's picture with the app's
  small in its corner, pinned for as long as it is there. Another app's "Add to home screen" —
  Chrome's, say — comes up as a card of glass over that app (`PinItemActivity`), and lands on the
  first free spot.
- **Notification dots** — a red dot, as on an iPhone, at an icon's top corner while its app has
  something to read, on the page, in the dock and in the drawer; a folder's is the sum of its apps'.
  Off, Dot or Count, under Settings → Home screen, which also asks Android for notification access
  the first time. `NotificationDots` only counts: nothing ongoing (music, a download), nothing an
  app asked not to badge, and nothing of what they say is kept or sent. A dot springs in with the
  first notification and shrinks away with the last.
- **Icon style** — **Original**, **Tinted** (each app's one-colour symbol in the words' colour on a
  plain dark or white tile, as Android 13 does) or **Glass** (the symbol on a tile of clear glass, the
  way iOS draws clear icons). In the drawer, an open folder and a folder's tiny icons, where it
  already lies in glass, a Glass tile is glass lying in glass (`glassOnGlass`): a light frost, the
  same hairline of light on its edge as every pane, moving with the tilt, a soft shadow straight
  down, and in Light a soft grey band round its rim. The symbol is the adaptive icon's monochrome
  layer where the app has one, its foreground where that is a logo on its own, and otherwise what
  stands out of the icon from its own tile (`IconLoader.loadGlyph`). An icon you chose yourself
  stays as you chose it.
- **Shapes and names** — nine icon shapes (iPhone, Squircle, Circle, Rounded, Square, Pebble,
  Teardrop, Hexagon, Clover), one path each in `IconShapes` for the pictures and the tiles alike;
  names in three sizes inside the same strip, so nothing on the page moves, and **Name shadow**, a
  darker shadow under the names and Search for a pale or busy wallpaper.

## Gestures

Settings → **Gestures** has a row for each gesture on the home screen and what it does now; a
row opens the list of what it could do instead (`GestureActionSheet`): nothing, the notifications,
the quick settings, lock the phone, all apps, search, the torch, the bedside clock, Customise,
Settings, Widgets, the first page, the page overview, or any app — and under an app, its shortcuts.

| Gesture | Unless changed |
| --- | --- |
| Swipe down | Notifications |
| Two-finger swipe down | Quick settings |
| Two-finger swipe up | Nothing |
| Double tap | Nothing |
| Pinch in | Customise |
| Pinch out | Page overview |
| Home button, when already home | First page |

Only what is changed is kept (`Gestures.with`), so a gesture nobody touched follows Zenith's own
choice. Swipe up is always the apps and holding an empty spot always Customise, so Settings can
always be reached. A swipe down pulls the page after the finger on a band that gives less the
further it goes, while a pill comes down from the status bar saying what letting go will do and
lights up, with a tick, once it will; a tap on the wallpaper, or a double tap, sends a ring of light
across the screen (the fourth twist). The
home button counts as the gesture only when Zenith was already in front with nothing open on it,
as Android's own launcher tells the two apart; on the way back from an app it folds everything
back, and goes back to page one unless the app is closing into an icon on the page on show, which
it stays on so the app can be seen going into it.

Locking needs the **lock helper** (`LockService`), an accessibility service that does nothing else:
it asks for no events and cannot see the screen. A sheet says so before Android's page opens. The
Play build has no lock helper until Play's Accessibility API declaration is made
(`app/src/release/AndroidManifest.xml`, see RELEASING.md): there Lock the phone and the Lock
helper row are not offered (`LockService.available`), and a gesture set to lock does its default. The
shade and quick settings are pulled down the way Android's own launchers do it
(`SystemPanels`), with the helper as the way round a phone that refuses. The torch is one `Torch`
for the gesture and the Quick Toggles widget alike, which now knows when the torch was turned on
anywhere else.

## Built-in widgets

| Widget | Size | What it does |
| --- | --- | --- |
| Zenith Clock | 2×2 | A real clock face, paper by day and dark by night, with an orange second hand; the bigger sizes add the time in figures, the date, a greeting that uses your name and your next alarm |
| Power | 2×2 | The charge as a ring from `ACTION_BATTERY_CHANGED`: green, yellow in battery saver, red when low, a light running round it while it charges; the bigger sizes add how long to full, where the power comes from, the temperature, the health and the voltage |
| Calendar | 2×2 | The iPhone's: the weekday in red over the date, large, and today's events from the next one on, each a card with a bar in its calendar's colour and when it is ("5:30 PM · In 18 min", red while it is under way); Wide adds the week, Tall and Large the month. Until Zenith may read the calendar, "Show your events" stands where they would be and asks. The date turns over at midnight |
| Quick Note | 2×2 | A note written on the widget itself, its first line set as its title, persisted with your settings |
| Quick Toggles | 2×2 | Set out as Control Center is: big round buttons, tiles with names and On / Off where there is room, and a +N button for the rest. Each lights up in its own colour while it is on, read live from Android (`ToggleStates`); the torch works (Camera2), the rest open their panel |
| Now playing | 4×2 | The album's picture on a soft shadow of its own colour, the song, three bars moving while it plays, how far in and how long is left, and back / play / next, from Android's media sessions (`NowPlaying`, through the dots' notification access); the picture crosses over as the song changes |
| World clock | 2×2 | Up to four cities, chosen from every time zone, each a clock face, paper where it is day there and dark where it is night, with its time and how far it is from yours ("+9 h, tomorrow") |
| Countdown | 2×2 | The days to a date you name, in rolling digits, and the whole wait as a field of dots, those gone lit: a dot a day, a week or a month, as many as the room holds; "today" on the day, and the days since after |
| Photo frame | 2×2 | Up to twelve of your photos, picked with Android's own picker and kept small in Zenith's files, edge to edge; a different one each time you come home, crossing over, and the next at a tap |
| To-do | 2×2 | A short list in blue: what is left first and how many, a tick that fills and draws itself, the ticked ones sliding below the rest, a line to add one |
| Aura | 2×2 | Your streak under a drawn flame, this week ticked off day by day, and your aura; the flame, ticks and dots in the colour you wear, from the flames your level has reached |
| Weather | 2×2 | The iPhone's: the place, a big temperature, a drawn sky and its words, and today's low to high on a bar coloured by the temperature; Wide and Large chart the next hours, Tall lists them, and Large adds the days ahead. For a place you choose (`WeatherRepository`, Open-Meteo) |

They are one family, drawn from scratch to one design (`ui/home/widgets/WidgetKit.kt`: one grid,
one type scale, one hue each, symbols drawn rather than borrowed; the why is in
`specs/2026-11-16-widgets-redesign-design.md`). Each of them comes in both widget looks, Colour and
Glass, has a No glass version and a design for every shape of space, fitted down to a smaller cell
rather than cut, and says in the gallery what each size shows. What they need is set from their own menu: cities,
a date, photos, a place. **Weather is the one thing in Zenith that sends anything without an
account:** nothing until a place is searched for; then what was typed, to Open-Meteo's place
search, and from then on the chosen place's latitude and longitude, to its forecast, at most every
half hour while the home screen is shown (the next days come in the same answer). Nothing else goes
with it, and the sheet says so before anything is sent. **The Calendar widget** reads today's events
from the phone's own calendar, once you allow it from its "Show your events"; they are drawn on the
widget, and nothing of them is kept or sent (`CalendarRepository`).

**Search** is not a widget: it is the round key at the end of the dock, on every home screen (the
third twist).
Setup no longer offers a Search widget, and the setting for the old bar across the page is kept but
not drawn.

**The gallery** — long-press an empty spot → **Customise** → **Widgets**
(`ui/home/WidgetGallery.kt`). Every widget is drawn by the code that draws it on the home screen,
at the size it is there, on a window onto your wallpaper, so what you see is what lands on the
page. Tap one and it grows into a showcase: its sizes in a row, all to one scale — Small, Medium,
Wide, Tall and Large, each fitted to the widget and to your grid (`WidgetSizes`), and each a
different design — with a switch between Glass and No glass and one button that adds the size in
the middle. Under the row the sizes are named, each over the room it takes on the page: a little
grid as wide as your page, its cells filled in (`SizeShape`), so Wide is plainly the width of the
page and Tall a row more. A tap on a name brings that size to the middle, and under it a line says
what that size shows ("A clock face with its hours round it, and the day on it"). The lines come from
`WidgetLayouts`, which reads the same rules the widgets lay themselves out by (`WidgetForm`, and
`ToggleGrid` for the toggles), so they cannot say a size shows what it does not. The row of sizes
in a widget's menu shows the same little grid on each of them.

The switch between Glass and No glass carries a symbol on each side, a pane and a pane struck
through, and what the side chosen means is said right under it. It is about the No glass versions
below; Colour or Glass for every widget at once is the widget look. The gallery itself is still the
4 November one, until the widget picker's turn in the rebuild.

**No glass** — the other side of that switch: the same widgets with no pane round
them, like the clock on an iPhone's Lock Screen: the same layouts, with the big numbers, rings,
dials and symbols made of glass themselves, straight on the wallpaper. Their words are white with a
soft shadow. They are
stored as `bare_<type>` (`bare_clock`, …) and otherwise behave exactly like the widget they are a
version of.

**Words that can be read.** A widget is read at a glance, over a wallpaper, so its second line (the
date, "On battery", "25 days left") is set stronger than the muted grey a page uses, nothing in a
widget is smaller than 11sp at its ordinary size, and on the wallpaper (through glass or in "No
glass") small coloured words are in the ink, as an iPhone's clear widgets have them, the colour
staying in the marks beside them (`wordHue`): the picture behind can be any colour, and only the ink
reads on all of them. The Quick Toggles carry names only on their tiles,
beside the symbol, as Control Center does; a name too long for its tile takes its short form
("Focus" for Do Not Disturb), and if even that will not fit, every name in the widget shrinks
together, never under 12sp (`ToggleNames.fit`). A round button carries its symbol alone. Everywhere
else, second lines and small print (the subtitles in Settings, the words
under a choice) are 74% of the ink, which stands six to one or better against the page
backdrops, light and dark (`PaletteToneTest`).

## Other apps' widgets

The gallery's **From your apps** lists every app on the phone that has widgets, A to Z; an app
opens out to its widgets in a row, each its picture, its name and the cells it takes on this grid
(`HostedWidgetPicker`). It is at the foot of the gallery, under Zenith's own, so near the top, under
Make your own, the **App widgets** card says how many there are ("34 widgets from 12 of your apps",
`WidgetApps`), with the icons of the apps that have the most, and a tap on it scrolls down to them.
Android lists widgets only from the apps Zenith may see: besides every app with a drawer icon,
Zenith asks to see any app with a widget open to other apps (`APPWIDGET_UPDATE` in `<queries>`). A
widget an app keeps closed, from an app with no drawer icon, is still hidden; only "all apps"
visibility would show it, and that needs Play's leave. A tap puts it on the first page with room, at the size it asks for —
Android 12's own cells where it gives them, otherwise its size in dp turned into cells and whole
rows (`HostedSizes`). Android asks once whether Zenith may show widgets, and a widget with a set-up
screen opens it; backing out of either puts nothing on the page. An app's own "add this widget"
comes up as a card of glass over that app, the same one shortcuts use.

On the page it is the app's own view in Zenith's frame, with its app's name under it (`HostedWidgetCell`, through one
`AppWidgetHost`, kept up to date while the home screen is on show), told its size in dp, with an
optional pane of glass behind it from its menu, off unless asked for since most widgets bring a
background of their own. It keeps its taps and scrolls: a hold that does not move is watched from
above without taking anything (`holdToCarry`), and only then is it picked up, carried, resized
with the same corner and bar, and taken away like any widget, giving its number back to Android.
Only one view may draw a widget at a time, so the grey copy under a finger and the small home
screen in Settings show its picture. A backup brings widgets onto another phone as a pane saying
"Tap to put Spotify back", which does, in the same place and size.

**Stacks** — any widget's menu has **Stack another widget here**, which opens the gallery to choose
one, Zenith's or another app's, to go on top at the same size (`StackCell`, `StackRules`). A swipe
up or down on a stack brings the next, the one leaving shrinking back under it; small dots at its
edge come up while it is swiped and fade after. Its menu takes any widget out onto a spot of its
own, and one left alone stands as a widget again. Eight at most.

## Your own widgets

The gallery starts with **Make your own**: **New widget** opens the widget maker
(`ui/home/WidgetMaker.kt`) on an empty widget, and the ones made already stand in a row under it,
each live, a tap opening it again. A made widget's hold menu has **Edit Widget** in place of Colour.
The maker is a page of its own: the widget on a window onto your wallpaper, drawn by the home
screen's own code and as much as twice its size; Undo, Redo and the gallery's five sizes; a panel
that adds pieces (the time, the date, words, the battery, a clock face, the weather, a symbol, a
shape, a photo, a greeting, the next alarm) or changes the one picked; and **Add to Home Screen**.
A piece is picked with a tap, moved with a finger, lining up with the middle, the margins and the
other pieces as it goes (`MakerSnap`), and made bigger by its corner or a pinch. What it stands on
is glass, a colour or nothing; any piece can be made of glass itself. On the page it is a widget
like the others, `made:<id>` (`MadeWidgetView`), and it moves, resizes and stacks as they do; a
change shows on every copy. They are kept in the settings (`madeWidgets`, so a backup carries them,
though not their photos), at most 24. See `specs/2026-11-18-widget-maker-design.md`.

## Customisation

Long-press an empty spot → **Customise** → **Settings**. Settings is a page of its own, the full
height of the screen (`ui/settings/`): a search box and ten groups, each saying how it is set
now — Wallpaper & appearance, Home screen, Motion & feel, Gestures, Apps, Zenith Plus, Looks, Aura,
Backup & reset, About & help — and an eleventh, Account, in a build that has a server. They stand in three blocks, each
headed with what it holds (Look and feel; Plus and Aura, or Plus, Aura and account; Backup and
help) and set further from
the next than its rows are from each other. A group pushes in from the side; back, the arrow or a swipe from the left edge pops it.
Search finds any option by its name or by other words for it ("dark", "vibrate", "battery"), opens
its page and pulses the row. The Wallpaper & appearance and Home screen pages start with a small
live copy of your own home screen, drawn by the same code as the real one, so a change is seen as it
is made. Wallpaper & appearance holds the theme (see Themes, below), light or dark (Auto, Light or
Dark: pages and words change, and the home screen's glass stays the same), the font, the wallpaper,
and with Liquid Glass the glass and Tilt shine; there is no colour to choose on its own.

**Aura** is one of those pages (`ui/settings/AuraPage.kt`). Aura is two numbers: what you have to
spend, and all you have ever earned, which spending never touches
([`specs/2026-11-17-aura-levels-and-plus-design.md`](specs/2026-11-17-aura-levels-and-plus-design.md)).
At the top, your level over the aura in hand, and round them a ring for the way to the next level
and what it brings; then the streak as a ladder of seven days, each with what it pays. **Levels**
come from what was earned, so one is never lost: level `n` at `25 n (n - 1)`, each asking a day more
at the top of the streak than the last. Levels 2 to 12 bring, by turns, a colour for the Aura
widget's flame and one of the five Aura colour sets for the wallpapers (the sets were themes once,
and one bought with aura before levels is kept); every level after that brings a day of Plus. The
page shows them as a road of tiles, then the flames to wear. **Spend your aura** sells a day of Plus
for 250 (everything Plus has, 24 hours from now, or added to a day still running) and any of Plus's
nine wallpapers for 1,000, for good; each asks twice, the price and then Buy. A day is not sold
while Plus is yours, nor a wallpaper once it is yours for good. Last, your code to copy or share,
and the box for somebody else's. The rules are plain functions with tests (`AuraLevels`,
`AuraShop`, `Aura.ladder`). A level reached in the morning check-in is said on the strip that
slides down: "Level 5 · Tide colours".

Every option is listed once in `SettingsCatalog`, which is what the search reads. Any Nova- or
ADW-compatible icon pack installed on the device is detected and its `appfilter.xml` is parsed.
The grid is **iPhone** (four across, as above), Compact, Balanced or Roomy — the last three a cell
size, from which the columns and rows are worked out for the screen — or **Custom**: columns and rows of your own, three to six across and three to
eight down on a phone and more on a bigger screen (`GridDensity.resolve`). Changing the grid
re-flows the existing layout instead of dropping items, and **Tidy up** puts anything out of line
back in its place.

Every choice says what it does: the four tiles of Customise each carry a line, and under each
control in Settings a line of small print describes the option that is selected. The Wallpaper
tile shows the wallpaper you have, and says which of Zenith's designs it is. Under the tiles are the
**Widget look** switch and, while the home screen is not on the new look, **Use the new look**; the
rows under them sit in a group of their own, a line between each.

## Wallpapers

Zenith paints its own wallpapers on the phone (`WallpaperArt`, `WallDesigns`, `WallDepth`,
`WallDepthMore`, `LiveScenes`, `LiveScenesDrift`, `LiveScenesUnlock`): sixty-four designs on six shelves — Live, Depth, Soft, Lines, Shapes
and Scenes — eleven of them for Zenith Plus, each of which aura can also buy for good, from its preview or the Aura page. Every design comes in a choice of colour sets (thirteen free ones round the colour wheel, six
of them once Zenith's themes, the Aura sets your level has reached or that you bought with aura,
colours of your own made before the themes went,
and colours taken from your wallpaper) and has a light picture and a dark one, each made so labels
and the status bar stay readable over it.

**Live**, the first shelf, is fifteen designs that move, set as Android's live wallpaper
(`live/LiveWallpaper`, "Zenith Live"). Hover, Tide, Cosmos, Borealis, Petals, Kaleido, Flow, Jelly
and Clouds drift on their own while they can be seen; Lotus, Daybreak, Planet, Aperture, Gyro and
Ink hold still on the lock screen and open once as you unlock into the home screen. They hear the
unlock three ways (`LiveLock`), as One UI's word that the phone was unlocked comes from System UI,
which a receiver that is not exported never hears. Each paints its layers once and then only moves them, on its own thread with the hardware
canvas: 60 frames a second in Full, 30 in Lite, still with Battery saver on or movement reduced, and
nothing at all while it cannot be seen (the rules are in `LiveWall`, with `LiveWallTest`). Android
asks you to confirm a live wallpaper once, in its own screen; Zenith opens it, and puts the old
design back if you back out. Where the lock screen does not show the live wallpaper itself and "Home
and lock" was chosen, Zenith puts a still of it there, an unlock design in its lock pose, and the
glass bends a still of it at its home pose. In the picker they carry a LIVE badge and their preview
moves. See `specs/2026-11-18-live-and-more-depth-wallpapers-design.md` and
`specs/2026-11-20-unlock-fix-and-ten-more-live-wallpapers-design.md`.

**Depth** is sixteen designs with a body to them, as the wallpapers that come with an iPhone or a
Galaxy have: Iris, Layers, Satin, Marbles, Liquid, Twist, Fluted, Orb, Arcs, Pond, Dew and Fan,
and for Plus, Loop, Eclipse, Stack and Gem. They are lit as things in the world are, light added as light, their colours run between
the set's two accents round the colour wheel the short way in OKLab (`DepthKit`), so a gradient stays
vivid where the same two colours mixed as RGB go grey. They are worked out a pixel at a time on all
the phone's cores; the ribbon in Twist is drawn as a mesh. See
`specs/2026-11-16-depth-wallpapers-design.md`. Tap one and both pictures are shown side by side, each with
your own home screen on it, drawn by the code that draws the real one in the ink it takes in that
light. Its glass is frosted there, as over any wallpaper Zenith cannot see: the real glass will
bend the new wallpaper, which is not behind it yet.

A design, once set, **follows light and dark** (the switch is on the wallpaper sheet and under
Settings → Wallpaper & appearance). Go from light to dark, by hand or with the phone on Auto, and
`WallpaperDirector` paints the same design again in its colour set's other light, fades it in over
the old wallpaper, moves the glass onto it half way, and then hands it to Android — which cannot
fade between wallpapers itself. Only where a run of changes stops is painted. A design keeps the
colour set it was set in (`wallpaperPalette`). One that followed the theme before the themes went was
pinned, the first time this version ran, to the colours the phone had then, so no wallpaper changed
colour or was painted again on the update.

Zenith only ever repaints a wallpaper it set and that is still on screen. A photo, or anything
chosen in another app, is never replaced, and choosing one ends the following.

## Looks

A **Look** is the whole home screen saved under a name (`data/Looks.kt`, Settings → Looks): light or
dark, the glass, the wallpaper design and its colours, the icon shape, pack and style, names and
badges, the grid, the dock, the widget look, the layout, the motion and the gestures. It no longer
changes Zenith's own colours, since there is one look: a Look saved with a theme puts on everything
else, and its theme is kept, unused. Nothing of yours goes in
one: not your name, your note or lists, the countdown, your hidden apps, Aura or Plus. A Look is
kept as the very JSON the settings and layout are saved as, so one made today still puts on when
settings have grown; one from a newer Zenith puts on all this one knows. Putting one on cannot
change anything a Look does not keep (`Looks.KEYS`), so a Look written by hand cannot give anybody
Plus or Aura.

Tap a Look and Settings goes, the first page comes round, and the home screen flies in wearing it,
the way it arrives after an unlock; its wallpaper design is painted again in its colours. A Look
row shows whether it is light or dark as three dots, and which one is on now; its menu puts it on, saves the home
screen over it, renames, shares or deletes it. Twelve are kept, and they go in backups (an older
Zenith reads past them); restoring adds the backup's Looks to the phone's.

**The schedule** puts a Look on by itself: a Look, from when until when, on which days. A slot that
ends before it starts runs past midnight and belongs to the day it began. A Look comes on as its
slot begins — waiting, if you are using the home screen, until nothing has been touched for a
moment — or as you come home during it, and only once a slot: one you choose by hand in the middle
of a slot is left alone until the next (`LookSchedule`).

**Sharing** needs an account: a Look goes to the server without anything that only works on this
phone — other apps' widgets, shortcuts, photos chosen as icons — and without the names you gave
apps, and comes back as a code, `LOOK-` and six letters, to copy or send. Anybody can open a code,
with no account and no Plus; a Look from another phone leaves out the apps this one has not got.
A shared Look keeps its code, which gives it as it was when shared; **Stop sharing** takes the
code back, and deleting the Look or the account does too. The few Looks under **Featured** are
the ones the server's keeper chose (`zenith_server.py --feature CODE`): nothing anybody shares is
shown to anybody else unless somebody chose it. The list, like a code, is asked for only when you
tap: with no account, nothing goes to the server unless you ask.

Saving, switching, scheduling and sharing are Zenith Plus; opening a code, renaming, stopping a
share and deleting are not. Photos chosen as icons are kept while the home screen or any saved
Look shows them, and let go of when nothing does.

## Zenith Connect

**Connect** is an app that comes inside Zenith (`data/BuiltInApps.kt`, `ui/connect/`,
`data/connect/`; `specs/2026-11-19-zenith-connect-built-in-app-design.md` for the app itself,
`specs/2026-11-19-zenith-connect-for-real-design.md` for what is in it). To Zenith it is an app
like any other, `zenith.builtin/connect`: on the home screen once, in the drawer, the library and
Search, opened out of its icon on the same card and closed back into it. It is drawn by Zenith
itself, so Android never sees it: it is in no app list but Zenith's, and there is nothing to
uninstall.

Everything in it is real. A setup is a Look: Zenith's own picks (`ConnectPicks`), the Looks
featured on Zenith's server, any Look by its code, and your own. Each is shown as your own page one
wearing it, drawn by the code that draws the home screen. **Apply** puts it on Zenith, in the parts
you choose (wallpaper, theme, icons, widgets, home screen, motion), and **Undo** puts the home
screen back exactly as it was. Discover, Share (an account on Zenith's server and codes to send),
the Vault (your Looks and the account backup) and Updates sit under a tab bar of glass, all of it
the launcher's own Liquid Glass over your wallpaper, in Lite too.

## Fonts and the Glass studio

**Font** (Wallpaper & appearance): Theme (the theme's own: the phone's sans in Liquid Glass), Inter,
Condensed, Serif, Mono, Typewriter, Casual, Hand or Small caps, for everything; **Numbers** sets the clocks, the battery, the countdown and the weather
in the same font, in Thin, or in any other (`ui/theme/Fonts.kt`). Inter and JetBrains Mono are
carried in the app, unchanged, under the SIL Open Font Licence (About & help → Fonts shows it in
full); the rest are the phone's own fonts asked for by name, and a phone without one shows its
usual font. Every style Zenith sets text in takes the font — the app's own type styles, and the
ones built by hand for names, fields and widgets — so nothing is left in a font that was not chosen.

**Glass studio** (Plus, `GlassTuning`): bend, frost, rim light, rainbow edge, and where the light
comes from — Zenith's own, up and to the left, or anywhere on a dial — and whether it swings as the
phone tips. Every change shows at once on the sheet's three
panes, on the sheet and on the home screen behind it; Reset puts Zenith's glass back. The defaults
change nothing (`GlassTuningTest`), and without Plus the glass is Zenith's own again, the tuning
kept.

**Each Zenith widget** can have a colour of its own (its menu → Colour): twelve, or None. In the
Colour look it is the card's fill, its words in whichever ink stands on it; in the Glass look it
tints the glass in place of the wallpaper's colour. With None, a colour widget keeps its kind's own
colours and a glass one takes the wallpaper's. The widget eases into a colour and back out of it.

## Motion

Everything that moves is a spring, and anything that can be worked out without a screen is a plain
function with a test: `MotionLevel` (how much moves), `PageEffects` (where a page is drawn part way
through a swipe), `FlyIn` (when each item arrives), `LiquidArrival` (the wave the home screen comes
home on, and how far each thing on it has risen), `LaunchMotion` (where an opening app's card is),
`SheetPull` (where a sheet sits under a finger, and whether letting go puts it away), `FolderPour`
(the drop of glass a folder opens as, and how far out of it each app is) and `AnimationTuning` (the
numbers it all runs on).

- **Opening an app.** The icon grows into a card that fills the screen, and the app appears over
  it. The card's middle travels across and down on springs of their own while a third grows it, so
  it takes a slight curve rather than a straight line, with a soft shadow under it on the way.
  Behind it the home screen sinks back about the icon that was tapped, dims and goes out of focus,
  and the icons nearest make way. Tap the card, or press home, and it turns round where it is.
- **Closing an app.** The app goes back into its icon whichever way the phone allows
  (`CloseRules.route`; the design is `specs/2026-11-16-app-open-close-animations-design.md`, and
  `specs/2026-11-16-closing-on-every-phone-design.md` for phones like a Galaxy). With gesture
  navigation on a Pixel-type phone, Android asks the home app where the icon is
  (`GestureHandshake`, Launcher3's `GestureNavContract`) and springs the app's own window into it;
  the icon swells a little as it arrives. Elsewhere, with **App pictures** on, a card holding a
  picture of the app shrinks into the icon once Android's own close is done, the picture giving way
  to the icon's colour and icon as it gets small. With neither (One UI, buttons, or the copy of
  Zenith that installs by tapping it), a card in the app's colour does it. Without the handshake
  Android plays its own close of the app first, over Zenith, so the home screen waits for it, empty,
  until Android says it is over (`AndroidClose`, `specs/2026-11-16-waiting-for-androids-close-design.md`;
  before Android 14 the usual length for that make of phone). Advanced animation settings → *Wait
  for Android's close* sets it by hand. Then the app goes home in glass
  (`specs/2026-12-05-closing-in-glass-design.md`): the card fills the whole screen as a pane of
  Zenith's Liquid Glass in the app's own colour, its logo on it, the coat of colour thick while it
  fills the screen and thinning as it shrinks (`CloseRules.coatAt`), so the app turns back into
  glass on its way. It goes on a spring of its own, its size and its middle together (*Shrinking
  stiffness* and *damping*), setting off at once and slowing as it gets there. As it all but fills
  the icon (`CloseRules.GULP_AT`) the icon takes it: shown under it, it squishes in with the jelly
  every icon has under a finger, lights up from its middle and springs back on the landing's spring
  (*Jelly as it lands*, `AppLanding.gulp`), while the card melts into it in 110 ms and the icons
  round it are knocked back and swing home. The icon's name stays on show throughout, and the icon
  is not knocked about by its own knock. The home screen comes home round it the way Coming home
  says, liquid by default, its wave starting at the icon, and comes forward about that icon.
  One UI asks where the icon is too, and then closes the app into the middle of the screen whatever
  it is told, so a Galaxy is not answered (`AndroidClose.followsHandshake`,
  `specs/2026-11-17-closing-on-one-ui-design.md`). It keeps Zenith out of
  sight through its own close and shows a still picture of it before Zenith's own frames, about
  0.55 s after it is back, so there the card goes up at once, full size, and waits, the still
  picture being the app back on the screen, and it sets off no sooner than 0.6 s
  (`AndroidClose.Plan.cardFirst`). With the handshake the close starts once Zenith can be seen (its window's
  focus, or 450 ms after it resumed): the home screen comes forward on a spring that carries it a
  little too far, the icon swells as the window arrives, and the icons round it are knocked back
  and swing home. The icon is the one it was opened from, or that app's icon on the page on show
  or in the dock, or the folder holding it (`IconPlaces`, which keeps where each sits at rest). With
  none on show it goes off the screen towards where the app lives (`CloseAway`,
  `specs/2026-11-18-closing-off-to-where-it-lives-design.md`): off the side towards the page its icon
  is on, down into the drawer, or off the side into the App Library, keeping to that edge all the way
  and gone as it gets there; coming home stays on the page on show for the first of those. With no
  place known for it on the page on show, it shrinks into the middle and fades. Settings → Motion & feel →
  **Closing apps** has *Into its icon* and *Plain*: Android's own close, then the icon landing with
  a bounce, which is how it was.
- **App pictures** (`PictureService`, Android 11 and later, off until switched on in Accessibility;
  only in a copy of Zenith that has it, so not the one that installs by tapping it, since Play
  Protect refuses a sideloaded app with an accessibility service, nor the Play build until Play's
  Accessibility API declaration is made). An accessibility service that
  does nothing else: 0.7 s after an app's screen comes to the front,
  and every 3 s after while it stays there, it takes a screenshot, shrinks it to at most 1280 px
  and keeps it in memory (`AppPictures`) for the last four apps, five minutes at most. A picture
  only counts once the app has stayed in front 2 s after it, since a swipe home moves the app before
  Android says so. It asks for one kind of event and cannot read the screen; never Zenith, System
  UI, the lock screen or a black picture from an app that hides itself; all are dropped when the
  screen goes off. Opening an app with a picture from the last five minutes, the picture fades in
  over the card as it grows, so the app comes out of its icon as itself.
- **Advanced animation settings** (Settings → Motion & feel). Every one of those numbers can be
  changed: stiffness and damping for each spring, the arc of the path, how far the card has grown
  when the app starts, corners, logo and shadow, the home screen's zoom, dimming, blur and how far
  icons are pushed, the return, the landing and the ripple, and coming home like liquid: how long
  its wave takes to cross the screen, the spring each thing rises on, how small it rises from, how
  far it is drawn in, and how bright the wave's light is. Each has a slider and a minus and a
  plus that move it one step, a dp or a hundredth at a time. Six styles to start from — Zenith,
  Fluid, Bouncy, Dynamic, Sweet and Classic, the last being how it was before any of this — one
  slider for the speed of everything, and a small screen at the top of the page that plays whatever
  is set. Only what is changed is saved (`AnimationTuning`), and with animations reduced none of it
  swings, bounces, curves or zooms.

- **Arriving, like liquid** (`LiquidArrival`, `specs/2026-11-16-liquid-coming-home-design.md`). On
  a cold start, after an unlock and coming back from an app, a wave runs out across the screen from
  the icon the app went back into, or from the middle, and everything rises as it reaches it: from
  a little small, faint and nearer where the wave started, up into its place on a spring that
  carries it a hair past and settles it. A ring of light runs with the wave on the screen's one
  `GlassRing`, softer on the wallpaper than a tap's, so every pane of glass lights up rim and face,
  and every icon gleams, as it rises. It is one wave on the one arrival clock: each thing works out
  once when it is reached and asks the clock how far it has risen while drawing, so nothing is
  composed as it plays. At Zenith's own numbers the whole screen is home in about 0.6 s, and still
  in about 1 s. With Coming home set to Middle it is the fly-in it always was: everything out from
  the middle and in to its place, the middle of the page first, inside 600 ms. Coming back from an
  app with Android's window going into the icon itself, either is a fifth as deep, a settle.
- **Pages.** Four ways to turn one — Depth, Slide, Cube, Stack — and the page dots between the page
  and the dock, the current one long. While a page turns it flows into the next like a drop: the two
  are joined by a neck that is thickest half way and thins and lets go as the turn ends
  (`PageEffects.dotNeck`).
- **Carrying.** The copy under the finger lifts and casts a shadow; everything else on the page
  rocks, each item out of step; a tick as the landing spot changes; a ring where it lands. Put
  down, the thing itself comes back to its own size from the size it was carried at. Held over
  another icon, a plate spreads out under that one: the folder the two will make. Let go into the
  bin, a folder or the dock, the copy shrinks away into it, and anything taken off the page,
  however it was taken, is seen to go. The bin comes down from the top edge, tips and reddens when
  it is ready, and goes back up.
- **The dock.** Its icons never jump: the others close up round a gap or make room, and the one in
  your hand settles from where it was let go, each starting from wherever it was last seen.
- **Folders** pour out of their tile as a drop of liquid glass, wide first and then tall, sloshing
  once and settling, the tile's tiny icons zooming up into the apps nearest the finger first; closed,
  the drop is drawn back into the tile, which gulps it down. The tile is away while it is open.
- **Widgets** animate their own changes: rolling digits, a ring that springs to its value and
  glints while charging, every other gauge filling the same way as it appears, today's dot drawing
  itself in, toggles that fill with their own colour from the middle as they come on.
- **The drawer and sheets.** The drawer is put together just after the home screen arrives, out of
  sight, so the first swipe up is as smooth as the tenth. Every app's icon is drawn at the drawer's
  size once, on a background thread, as soon as the app list is known, and kept in memory
  (`IconLoader.warm`); only an app installed, updated or removed is drawn again, when Android says
  so. A frame of the swipe composes nothing: the drawer's progress is read only where it is placed
  and drawn, the rows rise in each time it opens on one clock (`DrawerRise`), and behind it the home
  screen frosts over by a copy of it blurred once and faded in (`DrawerFrost`), its light held still
  while the drawer moves. Its title and count turn over as you search, and a wallpaper's preview
  grows out of the thumbnail that was tapped. A sheet comes up from the edge on a spring and follows a finger: down as far as
  it is pulled, up only a little. Let go and it settles, or, past a third of its height or with a
  flick, goes. One sheet opened from another is seen going down as the new one comes up.
- **Settings and the gallery.** Settings arrives in order — its title, the search box, then each
  group in turn — and a row answers a press. The pill of a row of options stretches towards the
  one that was tapped and draws itself up there; a switch's knob spreads under a finger; a number
  rolls up or down a step; the small print under a control changes where it stands. The gallery's
  cards come in one after another, and a widget's showcase grows out of the card that was tapped
  and goes back into it. In the showcase the pill under the names of the sizes goes with the row
  of sizes as it is pulled, stretching towards the next on the way and drawing itself up there
  (`PageEffects.pillSpan`); that size's little grid lights up in the accent, and its name below
  slides in the way the row went.

Movement goes through `graphicsLayer` or draw-time state rather than layout, except where glass
has to be told where it is: a sheet, and the bars that come in from an edge, are moved by being
placed. Anything that runs for a while runs on one clock per page, so nothing is left running once
it has settled (the one exception is the charging glint, while there is a charger).
**Animations: Reduced** in Settings, or the phone's own *Remove animations*, turns all of it down
to quick fades: no fly-in, no rocking, no tilt; sheets and full-screen pages fade in where they
stand, a sheet still follows a finger but settles without a spring, and home pages simply slide.
Haptics go through one `Haptics` helper — a tick, a pick-up, a confirmation — and are silent when
the switch is off.

## More motion

- **Page swipe** has eight turns (`PageEffects`): Depth, Slide, Cube and Stack, and Carousel (pages
  on a turntable), Wheel (round a great wheel under the screen), Flip (a card turned over where it
  stands) and Fold (folding in at the crease). Each is a tile in Motion & feel with two little
  pages caught part way through it, drawn by the same transform, and plays through once when tapped.
- **Coming home**: Liquid (the default, see Arriving above), from the middle (as it was before),
  from below, or in a cascade a column at a time (`FlyIn.start`). Phones that had from the middle
  before there was liquid have liquid now; from the middle chosen since is kept (it is written
  `centre`, and the old `middle` is read as liquid). **Make your own** (`MadeArrivals`, the maker in
  `ui/settings/ArrivalMaker.kt`, `specs/2026-11-29-make-your-own-coming-home-design.md`) opens a
  maker over Settings, your home screen small at the top playing what you set: what comes in first
  (the middle, the edges, an edge, shuffled or all at once) and across how long, where each thing
  comes from and how far, how big, spun and turned over it starts, whether it fades, its bounce,
  speed and light, or a start from Liquid, Pop, Rise, Rain, Spin, Flip, Zoom or Scatter. Up to 12
  are kept beside the four, by name; **Use it** plays it on the home screen there and then. A made
  one is a liquid wave with a shape of its own (`MadeShape`), so it costs what Liquid costs, Lite
  included. Backups carry them; a Look shared to another phone says Liquid in its place.
  **Opening the drawer**: Rise, Grow, or Glass, clearing where it is.
  **Pressing**: Bounce, Squish (soft, and it wobbles back), or Ripple, a ring of light from the
  finger that falls only on what was pressed; on the home screen icons are jelly whatever it is set
  to. All of it gives way to plain fades with movement reduced.
- **Glass under a finger** (`GlassPress`). Glass buttons move like glass, each its own way, and
  not by the Pressing setting: glass buttons, plain and in the accent's tinted glass, swell and
  light up from the fingertip, as iOS's do (Flex); clear glass over the wallpaper or the dark (the
  round search button, the bedside clock's button) and the Quick Toggles swell and lean towards the
  finger (Lean). Every press springs back as Apple's glass does, one small bounce past its rest and
  still, never a wobble. The pill of a
  row of options can be picked up: it turns into a lens of clear glass that swells, follows the
  finger along the row, stretching the faster it goes, ticks as each option comes under it, and
  settles on the nearest, which is then the one picked. Only how they are drawn changes, and the
  wallpaper behind stays where it is on screen. With movement reduced a press is only a small
  change of size, and a lens does not stretch.
- **Page overview** (pinch out, or any gesture set to it): every page small on a tray. Tap one to
  go there; hold and slide one to move it, the others stepping aside; flick one up to take it away
  (an empty one goes at once, one with things on it asks); the last tile adds a page (`PageOrder`).
- **Carry many**: holding one icon, tap others with another finger; each flies into a stack under
  your finger with a count on it, and they are put down round where you let go, side by side
  (`LayoutBuilder.landBeside`). Into the bin, they all go.
- **Undo**: anything taken off the home screen leaves a pill of glass for five seconds, a ring
  running down round Undo. Undo puts it back where it was, or in the first opening, springing out
  of its spot; until then other apps' widgets keep their numbers and shortcuts their pins
  (`LayoutBuilder.putBack`).

## Home screen details

- **Dock**: the glass slab, **Floating** (the same slab, closing up round its apps and the Search key
  when they are fewer than four), or **Icons only**; and a switch that hides it, keeping its apps for
  when it is back (the Search key then stands in the band above where it was).
- **Folders**: Grid (nine tiny icons, three by three, as iOS's), Stack (the first three fanned) or
  Cover (the first app large), and a colour of its own from a folder's menu.
- **Lock layout**: a hold only opens an item's menu, the dock's icons stay put, and every menu
  offers to unlock. **Hide the status bar**: it comes in for a moment from the very top.

## The Zenith Notch

**Zenith Notch** (Zenith Plus, Settings → Zenith Notch; the island in the code, `island/`) is the
camera, stretched: round the camera hole, drawn over every app, in the camera's own black or in
dark glass (**Style**, below). At rest it is a small pill
round the camera with the battery, its percentage in it as an iPhone draws it (green on the
charger, red at 20% and under), and a status icon or two on the other side: a moon for Do Not
Disturb, a struck-through bell for silent, vibrate (`IslandRules.status`). With **The pill at
rest** off, at rest it is exactly the camera and nothing more. When something happens it grows out of the
camera on a spring, with what it shows in its two rounded ends, either side of the lens, and
nothing over it:

- **Music**: the cover, and bars in the cover's own colour. Tap for the song, how far through it
  is, and back, play and next.
- **Calls and timers**: any app's ongoing notification with a running clock, a call's time in
  green and a timer's or stopwatch's in orange. Tap to open the app.
- **Notifications**: the app's icon and who it is from, for five seconds. Tap to read the message
  in a card; tap the card to open it. Only what Android itself would alert you to: not silent or
  minimised notifications, not what Do Not Disturb is holding back, not "running" notices,
  downloads or updates that do not alert again. For a chat, the newest message and its sender.
- **Charger** and **ring or silent**: for a moment, as they change.

A moment outranks a running clock, which outranks music (`IslandRules`); what else is going on
splits off into a small bubble beside it. An opened card drops below the status bar, joined to the
island by a short neck so the two read as one shape, and folds back into the camera at a tap
anywhere else.

**Everything it shows opens** (`IslandKind.card`): music, a running clock and a notification into
their own cards; the pill at rest, the charger and the ringer into the **status card**: the battery,
large, with what it is doing ("Charging · full in 1 h 5 min", "Charged", "Battery saver on", "Low
battery", "On battery": `IslandRules.batteryWords`, the time from
`BatteryManager.computeChargeTimeRemaining`), the flashlight on and off, and the ringer from ring to
vibrate and back (`IslandRules.nextRinger`; into or out of silent Android allows only with Do Not
Disturb access, which Zenith does not ask for, so from silent it opens Android's volume panel). A
tap on the battery opens Android's battery page; a tap on the bubble opens what is in the bubble.
So a tap always does something, with notification access or without.

**The drop.** Android's status bar sits above every app's window and keeps every touch inside it.
On most phones with a camera in the screen it covers all of the island (on the Galaxy A55 its foot
is 6 dp under the island's), so a finger on the island reaches the status bar and never the island.
There (`IslandGeometry.reachable` false), while the island shows anything, a small drop runs out of
its middle and hangs just under the status bar (`IslandGeometry.drop`: 22 dp across, its middle 3 dp
under the status bar's foot), joined to it by a neck that curves into each, the way water hangs
from a tap, with a small arrow in it. A tap on the drop, or within 10 dp of it, opens the island,
and it gives a little under the finger; nothing else takes a touch from the app under it. The camera
stays in the middle of the island; an opened card grows out of the drop and folds back into it.
**Drop to tap** turns it off. It is offered only on a phone whose status bar keeps those taps, and
where the island can be reached, it never hangs.

**Style** (`NotchStyle`, saved as `look`): **Black**, the default, is the camera's own black, which
the camera disappears into. **Liquid Glass** is dark glass, made as Zenith's panes are from what a
window over other apps can know (it cannot see the app under it, and Android's blur behind a window
is off on many phones): a flat face of black at 76% (88% on a card, over more words) that the app
shows faintly through, the theme's light on its edge (white in Liquid Glass, green into violet in
Aurora, ice in Frost), a dark well round the lens so the lens sinks into the glass, and a small soft
shadow (`drawNotchGlass`). The island, its drop and an open card are lit as one piece.

All of it is measured from the phone: the camera's size and place from the display cutout (from
Android 12 the cutout's own outline, which is the hole itself, where the box Android also gives can
be looser: `CameraHole`), and the status bar's height from the window insets (`IslandGeometry`). Its height is the camera's and a
hair, the icons sit in the middle of its rounded ends, and it grows to at most 46% of the screen's
width, which keeps it clear of the clock and the status icons. Its words are in the phone's own
sans, like the status bar beside it, whatever font the home screen is in.

**Size and position** makes it fit a camera it does not sit quite right on: 80% to 140% of its
width and 85% to 135% of its height, and nudged up to 12 dp left or right and 6 dp up or 8 dp down
(`NotchFit`; about 30 pixels on most phones). It is never dragged about and never leaves the top
of the screen. While a slider moves, the preview shows the pill even if it is off at rest, and the
Notch over every app moves with it; **Reset to default** is there while anything has changed.

Its page has a live preview, the top of this very phone at its own size with the same island on
it, in the style picked and with its drop, and buttons to try music, a call, a notification,
silent, the charger and Do Not Disturb; then its style (each drawn as itself, over a light app) and
the drop, what it shows, the pill at rest, its size and position, and keeping out of the way in
full screen and sideways. It needs
Android's "Display over other apps", and notification access for music, calls and notifications.
Each is explained in a sheet before Android's page opens (`NotchAccessSheet`): what it is for, what
Zenith does not do with it, and the steps on Android's page, which only names the permission.

It runs as an overlay (`TYPE_APPLICATION_OVERLAY`) rather than as an accessibility service: Play
allows accessibility services only for accessibility, Android 13 and later hide them behind
"restricted settings" for apps not from Play, and some phones switch them off by themselves; a
window over other apps is what Android offers for exactly this, and keeps running reliably.

`IslandService` keeps one small window round the camera while the island is on, Plus is active and
Android allows it, which also keeps it running; the drop's own small window under the status bar,
where it has one; and another while a card is open. Three things Android decides: a window over
other apps that takes no touches is drawn at most 80% solid, so the island's windows take touches
whenever they are drawn (the island's own sits inside the status bar, which keeps those touches,
and the drop's is only as big as the drop and a finger round it); the status bar keeps the touches
inside it, hence the drop; and Android's own Settings hides every app's window over it.

The island's window keeps one size while the pill moves, growing at once and shrinking once it has
settled, so it is not laid out again on every frame of a spring. Its windows share how it moves
(`NotchMotion`), so what is drawn half in one and half in another is one shape, and a card's window
takes the island over in the frame it is first drawn (`covered`), so glass, which shows what is
under it, is never drawn twice. It reads only what the phone's notifications and music already
show, keeps nothing and sends nothing.

## Themes

Zenith is drawn in one of four themes, each a whole design and not only colours (`data/Themes.kt`).
Three are the same Liquid Glass, each with its own colours; one is flat:

- **Liquid Glass**, everybody's to start with: clear glass over the wallpaper, lit at the rim (see How
  the glass works). Apple's: a grey veil with no colour in it, and white light on the edge.
- **Aurora**: glass that catches the northern lights. A night of deep teal and violet, the glass's
  edge lit green at the corner facing the light and violet at the far one, a whisper of teal in its
  veil, a mint accent. Always dark.
- **Frost**: ice-cold glass, crisp and clear. Pale frost in Light and deep polar blue in Dark, the
  edge lit ice-white and blue, a cool veil, an ice-blue accent.
- **Clean**: flat and light. White cards with a hairline edge and a short soft shadow, one blue, Inter;
  graphite in Dark. Nothing blurs.

Neon and Retro were themes up to 3.8 (108). A phone that was in Neon is in Aurora, which is what Neon was
reaching for, in glass; one in Retro is in Liquid Glass (`Themes.successor`). Backups and Looks saved
in them read the same way.

Settings → Wallpaper & appearance → **Theme** shows the four as cards, each drawn in its own theme. A
tap tries one at once, the whole screen cross-fading into it (`ThemeCrossfade`); the **star** makes it
yours, the theme Zenith starts in. One only being tried lasts until Zenith next starts. The font's first
choice, **Theme**, is the theme's own font; a font chosen by name wins in any theme.

A theme is plain data: its material (glass or flat), whether it follows Light and Dark, its colours
for each, its glass (`ThemeGlass`: the veil glass on the wallpaper wears and the two colours of light
on its edge), its corners, edge, shadow, blur and font, and it is written to JSON and read back whole
(`Theme.toJson`, `Theme.fromJson`), so themes can be shared later. Everything reads it: `ZenithTheme`
provides it (`LocalTheme`) with a palette made from it (`Theme.palette`), and every pane is asked for
as `Modifier.glass`, which draws the theme's material: the glass engine for the glass themes, in
their colours (`Theme.glassColours`), and `themedPanel` for Clean. Corners go through `corners(r)` and `Theme.shape`; words on a pane over the
wallpaper through `wallPaneInk`; Settings' groups, tiles and pages through `themeSurface`,
`themeTile` and `themePage`. Adding a theme is adding a `Theme` to `Themes.all`; `ThemesTest` holds
each one to its contrast in Light and Dark.

## How the glass works

`Modifier.glass()` is Zenith's Liquid Glass, modelled on Apple's own description of it and on the
pictures Apple published of it, in two finishes: **Clear** for the dock, folders and small
controls, which only mists the wallpaper and bends it most, and **Regular** for widgets, search and
sheets, which frosts it so text on top stays readable. A third, **Tinted** (`glass(tinted = true)`),
is the accent's own glass, for the one button that moves you on: clear glass's bend under about
three fifths of the accent, and with nothing readable behind it a body of the accent rather than a
white one. A pressed pane bends the light a little more as the finger's light comes up. On Android
13+ an AGSL shader (`LiquidGlassShader`), one lens shared by every pane over the same copy of the
wallpaper, draws each pane, and does these things to the wallpaper round it:

- **It bends it.** The flat middle shows the wallpaper exactly where it is; a band round the rim
  bends and magnifies it inward like the edge of a thick convex lens, gently where the band starts
  and hardest at the outline, where it turns over, with a faint colour split on clear glass. A
  bigger pane is thicker glass, with a wider band, and bends more.
- **It softens it**, with a true blur. `GlassLevels` keeps the wallpaper four times over — as it
  is, misted, frosted, and with little left but its colours, each made from the one before at half
  its size when the wallpaper changes — and a pane shows a blend of the two either side of how soft
  it is (`GlassLook.frost`), so any softness costs two lookups and nothing is blurred while
  drawing. What is dark behind the glass comes through a little brighter, in its own colour.
- **It catches the light on its edge, and nowhere else.** A hairline of light hugs the outline,
  brightest on the corner facing the light (up and to the left, as on iOS) and again on the corner
  opposite, faint between, with a little sheen just inside it; the bent band is a touch brighter
  than the face, as glass seen edge-on is. The face itself is flat: no shading, no glints, no glow
  round the edge. The light is a little of the wallpaper's colour round the pane
  (`GlassLook.glow`), and it moves as the phone tilts.
- **It makes colour richer, not greyer** (`GlassLook.vibrance`): what is seen through the glass is a
  little more saturated, as Apple's vibrancy makes it.
- **It takes the wallpaper's colour.** On the home screen each pane's veil is tinted with the
  wallpaper's own colour where the pane sits, read from the copy the lens already samples, with a
  soft glow of that colour just outside it (`GlassTint`, the second twist). The fallbacks take one
  colour from the pane's middle, or the wallpaper's saved colours.
- **A ring runs through it.** The ring of light from a tap on the wallpaper (`GlassRing`) is one
  state for the whole screen, where it started and when, read by every pane as it draws: a band of
  light in the lens, a brighter rim in the fallbacks.

A pane standing on the wallpaper — everything on the home page, the dock, the Search key, the card
an app opens from — is the same clear glass in light and in dark, with white words and the soft
shadow the names have (`LocalOnWallpaper`). A pane on a page or a sheet keeps a body that follows
light and dark, as iOS's sheets do: the glass cannot show a page under itself, so its body stands in
for the page.

A readable veil thickens only over parts of the wallpaper that would fight the text. That is
**Glass panels: Clear** in Settings → Wallpaper & appearance, the glass with nothing added and what
everybody has unless they ask for more. **Frosted** is for a wallpaper as dark as the pane itself,
or in the light as pale, where clear glass is mostly its rim: a little frost lifts the pane a step
away, there and nowhere else (`glassLift`). **Solid** adds a fuller veil on
top of that (`GlassBody`). Every pane casts a soft shadow straight down, as Apple's glass does: a
wide faint one that says how far off the wallpaper it floats and a hairline one under its edge,
deeper for thicker glass (`shadowPaints`). Panes you press
(`interactive = true`: the dock, folders, widgets, search) light up from within, the glow starting
under your finger.

A material can only be judged by looking at it, so `GlassSheetTest` paints a home screen's worth of
panes over several wallpapers with the launcher's own drawing code and leaves the pictures in the
app's external cache (`glass-*.png`), for Clear, Frosted and Solid and for both fallbacks.

`Modifier.glassInk()` makes whatever a composable draws out of glass, for the "No glass" widgets:
its own outline becomes the rim, so the wallpaper bends at the edges of each numeral and icon,
which throw back what is beside them, and the highlight runs along them in the wallpaper's colour.
Each stroke is a flat bar of glass with a hairline of light on its edge, lit by the same light as
the panes.
What is drawn white is clear glass; a colour becomes tinted glass.
With Glass panels on Frosted or Solid the glass also gathers more light over a dark wallpaper, so
a glass clock stands out from it.

Android 13+ does not let a launcher read the wallpaper, so `GlassWallpaper` keeps its own copy of
any wallpaper Zenith sets (its own designs, or a photo picked under Wallpapers → Your photos) and
checks it is still current by the number Android gives every wallpaper (`WallpaperManager.getWallpaperId`,
noted when the copy is made; see `WallpaperTrust`). The wallpaper's colours are only the fallback:
Samsung phones never announce them to the app that set the wallpaper. Android 14+ shows a
still wallpaper zoomed by a tenth to leave room for parallax, and the shader matches that. With no
usable copy (another app's live wallpaper, or one set in another app) panes fall back to frosted
glass with a rim of the same kind, rather than showing a picture that is not really behind them.
Zenith's own live wallpaper is the exception: the glass bends a still of its design at its home
pose, painted from the settings (`LiveWallpapers.glassStill`). Android 12
uses the frosted copy, and "No glass" widgets draw their numbers and icons plain white below
Android 13. Nothing is captured or blurred per frame.

## Zenith Plus

Zenith works in full without it. Plus (`data/Plus.kt`, through Google Play Billing) adds hidden apps
behind a PIN, backup and restore, the island, free placement, the Glass studio, saving, switching,
scheduling and sharing Looks, nine of the wallpapers and backups to an account. It is free for
seven days, then one of three plans, the shortest first on its sheet. Aura buys a day of it at a
time, and a level past twelve brings one (see Aura, under Customisation): Plus is on until the day
runs out, which its sheet and Settings say, and then Zenith is as it is when the free week ends.

| Plan | Price | In Play |
| --- | --- | --- |
| 1 month | $4.00 a month | the subscription `zenith_plus_monthly`'s monthly base plan (P1M), which carries the free trial |
| 3 months | $8.00 every 3 months | its base plan `three-months` (P3M) |
| Forever | $10.00 once, marked best value | the one-time product `zenith_plus` |

The two subscription plans are told apart by how often they bill, never by their place in Play's
list (`SubscriptionPlan`). The prices shown are Play's, in the phone's currency; the three above are
only stand-ins until Play answers, and a plan Play does not carry yet is not shown. The pass says
plainly how it compares, worked out from those prices: "Pay once: less than three months of the
monthly plan". What to set up in Play Console, and when, is in [RELEASING.md](RELEASING.md).

## Accounts and the server

Zenith works with no account, and then nothing leaves the phone. `server.properties` says where
Zenith's server is; while its two lines are empty the app has no server, shows nothing of accounts
and sends nothing. With an address:

- **Settings → Account** (`ui/settings/AccountPage.kt`): create an account or sign in with a
  username and a password, or Continue with Google (Credential Manager, `GoogleSignIn.kt`) when a
  client ID is set; then who you are, your code, how many friends used it, when the backup was
  saved, sign out, and delete — which asks twice and, for a password account, for the password.
- **Backup & reset** gains "Back up to your account" and "Restore from your account" for Zenith
  Plus. The copy sent leaves out the hidden-apps PIN and the purchase; restoring keeps the phone's.
- **Aura**: a code is checked by the server. One nobody has, or your own, is refused; a real one
  pays you 150 and its owner 150, for the owner's first ten friends. The owner's phone is paid the
  next time it asks how the account stands: on the Account or Backup page, and at most every ten
  minutes on the way back to the home screen.
- **Looks** (see [Looks](#looks)): a Look is shared from the account under a code, which anybody
  can open; an account keeps its twenty newest, and they go when it does.

`data/server/` is the app's side: `ZenithServer` (every route, over `HttpURLConnection` and
`org.json`; it answers yes, a no the app can act on, or "out of reach", and never throws),
`AccountStore` (the sign-in, in a preferences file that Android's backups leave out) and
`AccountRules` (what an account changes on the phone, as plain functions with tests). The view
model sees each request through even if the page that asked is closed, one at a time.

`server/` is the other side: `zenith_server.py`, one file of standard-library Python with SQLite,
and `PROMPT-FOR-SERVER-AI.md`, the message that has it installed. `ZenithServerTest` starts that
program and runs the app's own client against it, so the two cannot drift apart (it needs Python on
the PC, and is skipped without it). What the two say to each other, and what was decided, is in
[`specs/2026-10-04-zenith-server-design.md`](specs/2026-10-04-zenith-server-design.md); turning it
on is in [RELEASING.md](RELEASING.md).

## Where it is all kept

Everything that makes Zenith yours is one config, `ZenithConfig` (`data/ZenithConfig.kt`): your
settings (the theme you chose, light or dark and the font among them), the layout, the Looks you
saved and themes of your own (none can be made yet; that is where one will be kept). It is plain
JSON, and the same JSON as a backup, so a backup is a config written down, one from before reads as
one, and the server, which keeps a backup as it is sent, already keeps a config.

Nothing saves or loads it except through `ConfigRepository` (`data/ConfigRepository.kt`): the
settings, layout, Looks and themes as flows, a change seen at once and kept afterwards, a whole
config put in at once (`replace`), `reset`, and `save`, which waits until everything is kept. The
one in use is `LocalConfigRepository`: each part in Zenith's preferences under the name it has
always had (`settings`, `layout`, `looks`, and now `themes`), written only when it changes, and a
part that cannot be read starts again on its own. `ConfigRepository.get` is the one place that
chooses it, so a version kept on your own server can be put there later without anything else
changing. There is no networking in it yet.

## Building

```bash
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Compose BOM 2024.12.01, minSdk 29, application ID `com.gabriel.zenith_Launcher`, no third-party libraries:
only Google's own (Play Billing, and Credential Manager with `googleid` for Continue with Google).
Everything Zenith remembers is one config, kept on the phone: see [Where it is all kept](#where-it-is-all-kept).

For signed release builds and the Play Store checklist see [RELEASING.md](RELEASING.md); store
copy, graphics and the privacy policy live in [`play/`](play/).

## Working on another PC

Everything the app needs is in the repository, including where its server is (`server.properties`),
so a fresh copy builds the same app, talking to the same server:

```bash
git clone https://github.com/FireGB2012/ZenithUI.git
cd ZenithUI
./gradlew :app:assembleDebug
```

Opening the folder in Android Studio writes `local.properties` (where the Android SDK is); from a
bare terminal set `ANDROID_HOME` instead. The unit tests that start the server program need Python
and are skipped without it.

Three things are left out of the repository on purpose, and travel by hand when they are needed:

- **The debug key**, `.android/debug.keystore` in your user folder. Every PC makes its own, and
  Android will not install a build signed with one key over a build signed with another. To install
  from a second PC onto a phone that already has Zenith from the first, copy that one file across to
  the same place. Do not uninstall instead: that clears the home screen. Continue with Google is
  tied to the same key.
- **The upload key**, `zenith-upload.jks` with `keystore.properties`, for builds that go to Play:
  see RELEASING.md.
- **`.superpowers/`**: working notes, and the copies of the phone's settings taken before each
  install.

Finish a piece of work by committing and pushing it. Work left on one PC has been lost to the other
before.

## Known limits

- Closing an app has only been filmed on a Galaxy A55 with gestures, and the way it closes there
  now (the card up at once) not yet. The gesture handshake is only followed with gesture
  navigation on phones whose recents are AOSP's (One UI asks and then closes the app its own way;
  nobody asks with buttons); App pictures needs Android 11 and a Zenith from Play or put on with a
  computer. Without the handshake Android's own close still plays before Zenith's, with the home
  screen empty until it is over: how long is Android's word from Android 14 on, and a guess for
  the make of phone before that. An app that had to start again shows its splash screen after the
  picture for a moment. Without App pictures
  the card is the app's colour and logo, not the app, and Zenith only knows which app is closing
  from having opened it.

- Reading the wallpaper for the glass backdrop requires Zenith to be the default home app. Entering
  the launcher raises the system "Set Zenith UI as your default home app?" dialog (`RoleManager`,
  `ROLE_HOME`, falling back to the home settings screen); it is asked at most three times, and a
  one-tap hint stays above the dock until it is granted. App shortcuts need the same: Android only
  hands them to the home app.
