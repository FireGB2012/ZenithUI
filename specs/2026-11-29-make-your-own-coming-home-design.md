# Make your own coming home: the unlock animation maker

- Date: 2026-11-29
- Branch: `claude/project-thread-e2qhtg`, off `claude/project-thread-bnu4hy` (PR #30, the new icon, on
  118 / 4.0.2)
- Asked (a comment Gabriel passed on): "my 1 dollar is yours if you add a feature to make custom unlock
  animations ourself"
- Follows: `2026-11-16-liquid-coming-home-design.md`, `2026-11-18-widget-maker-design.md`

Coming home (Motion & feel) has four ways the home screen arrives after an unlock: Liquid, Middle,
Below and Cascade. Advanced animation settings can tune Liquid's numbers, but nobody can make one of
their own. This is the way to: a maker, like the widget maker, with your real home screen at the top
playing whatever you set, and the animations you make kept beside the four.

## Where it is

- **Settings → Motion & feel → Coming home.** The four ways are chips now, not a segmented bar, so
  your own fit in the same row (*my call*: a bar of four had no room for more, and could not show
  that none of the four is in use). After them come your own, by name, and **Make your own**.
  - A tap on one of yours uses it. With one of yours in use, **Edit "its name"** under the row opens
    it in the maker.
  - The search finds it by "custom", "own", "make", "maker" and "animation" too.
- At most 12 of your own (*my call*: as many as there is any use for in one row of chips).

## The maker

A page of its own over Settings (`FullPage`), titled with the animation's name, in three parts:

1. **Your home screen**, small: page one with your wallpaper, icons, widgets and dock, drawn by the
   same code as the mini phone on the Theme page (`PhonePreview`), arriving on the animation as it
   stands. It plays once as the page opens, again a moment after any change, and whenever it is
   tapped. The light of the wave runs over it as a soft band (the glass in a picture this small is
   frosted, so it cannot catch the ring itself). It does not play over and over by itself
   (*my call*: nothing on the page moves unless you have just changed something, which is kinder to
   a slow phone and to the battery). With movement reduced it does not play by itself at all; a tap
   still plays it, and a line under it says the home screen comes home without any of it.
2. **The panel**, which scrolls.
   - **Start from**: Liquid, Pop, Rise, Rain, Spin, Flip, Zoom and Scatter. Each sets every number
     below at once; Liquid is Zenith's own Liquid as it comes, so starting there and changing one
     thing is changing one thing.
   - **Name**.
   - **Order.** *Comes in first*: the Middle (or the app you closed, coming back from one), the
     Edges, the Top, the Bottom, the Left, the Right, Shuffled (another order every time) or All at
     once; and **Across the screen**, from the first thing setting off to the last (0 to 1.5 s),
     which All at once has no use for and does not show.
   - **Each thing.** *Comes from*: its own place, the middle, outside, below, above, the left or the
     right, and **How far** (to 240 dp; not shown for its own place). **Starts at** a size (0% to 160%: from nothing, or from
     bigger), **Spin** (a turn either way, to a whole one), **Turns over** (no, sideways like a door,
     or forwards like a card), and **Fades in**.
   - **Feel.** **Bounce**: how far past its place each thing goes before it settles, said as just
     that ("16% past"). **Speed**: how quick each thing is to rise. **Light**: the wave of light the
     glass catches as it comes home, as Liquid has, from none to a tap's.
   - **Delete animation**, for one that is kept, asking first in the panel (an alert would open
     under the page). Deleting the one in use goes back to Liquid.
3. **Use it**, at the foot. It keeps the animation, makes it what Coming home is, puts the maker and
   Settings away and plays it on the real home screen there and then, so the first thing seen is
   what an unlock will now look like.

Closing the maker any other way (the cross, back, pulling it away, the home button) keeps what was
made under your own without using it, as the widget maker does (*my call*: nothing made is lost to a
slip). A new one closed without anything changed is not kept.

## How it plays

A made animation is a `LiquidWave` with a `MadeShape` in it: everything the home screen already does
for Liquid is unchanged, and the same one clock, one wave and one `LiquidSpot` per thing work out a
made one too (`LiquidArrival.kt`).

- **When each thing sets off.** From the middle, exactly as Liquid: as the light reaches it, on the
  light's own curve, a moment before. From the edges, the farther from the middle the sooner. From
  an edge, straight across from it at an even pace. Shuffled, at a time that comes from where it is
  and a number that changes every arrival. All at once, together.
- **Where from, how big, how turned.** As it sets off it is the set distance away (towards or away
  from the middle growing with how far out it is, as Liquid's pull does; below, above, left and right
  the whole distance), at the set size, spun and turned over by the set amount, and clear if it fades
  in. It rises into its place on a spring, the closed-form Compose spring Liquid uses, so with
  bounce it goes a little past and back, turning a little past facing you too.
- **The light** runs on the home screen's one `GlassRing`, from where the animation starts (the
  middle, the app's icon, or the middle of the edge it comes from), lighting each pane of glass and
  each icon as Liquid's does.
- The Speed slider in Advanced animation settings runs a made one as it runs Liquid: the times divide
  by it, the springs stiffen by its square.
- Coming back from an app it plays as the four do: in full after waiting for Android's own close, as
  a settle (a fifth of it) where Android's own window springs into the icon, and not at all when a
  card going into its icon brings the home screen back with it.
- With movement reduced nothing arrives at all, as before.

## Light on the phone

Nothing new is composed per frame, and nothing is drawn that Liquid does not draw: the clock and the
wave are read in `graphicsLayer`, and a made one only sets more of the layer (a turn about its
middle, a turn over with the camera as far back as the page turns have it). No blur, no
`RenderEffect`, no new layers on the home screen, so Lite is as light as with Liquid; turn the Light
down to none and the glass is not lit again at all. The maker's preview is the Theme page's mini
phone, moved by its layers in the same way.

## Kept

- `ZenithSettings.madeArrivals` (JSON `madeArrivals`, the newest first), and `arrival` is
  `made:<id>` while one is in use. Every number is bounded as it is read (see the 4.0 security
  rules): a damaged save, or a NaN, comes back as something Zenith can draw. An order, move or turn
  this Zenith does not know is read as Liquid's own. An `arrival` naming one that is not there is
  Liquid.
- Backups carry them. Looks do not: a Look keeps `arrival`, so one of yours put on again on this
  phone comes back while it is kept, and a Look shared to anyone else says Liquid in its place,
  since their phone has none of yours (`Looks.forSharing`).
