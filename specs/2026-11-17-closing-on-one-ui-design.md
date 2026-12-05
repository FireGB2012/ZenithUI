# Closing an app on One UI

- Date: 2026-11-17
- Branch: `claude/project-thread-uabqs6`, off `claude/project-thread-063v1v` (after #13)
- Follows: `2026-11-16-waiting-for-androids-close-design.md`
- Status: built. Gabriel tried the close on his Galaxy A55 with gestures ("it doesnt rlly work") and
  sent a screen recording of Zenith: on his phone it never got as far as the card. This is what One
  UI does with a launcher that is not its own, and how Zenith's close fits round it.
- Since `2026-12-05-closing-in-glass-design.md` the card is a pane of Zenith's glass that goes
  home on a spring of its own and is taken by its icon with a jelly squish. The close first built
  alongside this (a solid card that went into the icon faster and faster and landed flattened,
  with the home screen coming forward about its foot) is gone. What is below still holds.

## On Gabriel's phone

Read off his recording of Zenith closing Gmail and Messages, frame by frame.

- **No card at all.** Nothing filled the screen and nothing went into the icon: the home screen
  came forward about the icon, as it does after the handshake, and about 0.9 s later the icon
  swelled a little (Gmail's from 181 to 197 px across, Messages' from 181 to 198). That swell is
  the icon taking Android's window (`receiveWindow`), which only happens on the handshake route.
- **Why.** One UI does ask where the icon is: the home intent carries `GestureNavContract`'s
  question, which the 11-16 design had down as never happening on a Galaxy. Zenith answered it,
  so the close took the handshake route: no card, no wait for Android's close, and the window left
  to Android to spring into the icon. One UI then closed the app into the middle of the screen
  whatever it was told and never said the window had got anywhere, so after `HANDSHAKE_WAIT_MS`
  the icon took a window that never came.
- **How One UI shows Zenith.** Zenith is resumed as the finger lets go, and kept out of sight
  while One UI shrinks the app into the middle of the screen (about 0.15 s). The wallpaper shows
  alone for about 0.13 s. Then a still picture of Zenith, of what it is drawing then, fades in over
  about 0.22 s, and Zenith's own frames take over only 0.52 to 0.62 s after it resumed. So
  whatever Zenith draws in the frames it resumes in is what the still picture shows.

## What changes

1. **A Galaxy is not answered** (`AndroidClose.followsHandshake`). It is told there is no icon,
   so that it does its own close, and the app goes into its icon Zenith's way after it.
2. **The card goes up at once** on One UI with gestures (`AndroidClose.Plan.cardFirst`,
   `CloseRules.cardFirst`): full size, in the frame Zenith resumes in, and it waits there until
   Android's close has been waited out. One UI's still picture is then the app back on the screen,
   and the card is seen leaving it for its icon.
3. **No sooner than 0.6 s.** One UI with gestures is waited out for 600 to 900 ms (it was 450 to
   1000), counted to Zenith's own frames being on show rather than to the app being gone, or the
   card would shrink unseen behind the still picture.
4. Covered again while the card waits (another app, the screen off), the card is put away with the
   close it was waiting for, and the home screen let go of at rest.
5. **The card fills the screen at the start**, on every phone. `CloseRules.CARD_START` is 1 (it
   was 72%), and a picture of the app starts at 100% too, so the still picture is the whole app
   back. A card that fills the screen is solid from its first frame (`CloseRules.closingAlpha`):
   after Android's close there is nothing under it but the wallpaper.
6. **The name stays.** While a closing card is on its way, only the icon waits out of sight; its
   name under it stays (`AppLanding.alphaFor(iconOnly)`, `AppLanding.iconAlphaFor`). A super icon
   or a dock icon waits whole, as before.

Checked in the JVM rig (`ComingHomeShotsTest.closingMailOnOneUi`), set up as Gabriel's phone: One
UI's question comes with the home intent, and the frames are composed as the A55 shows them (One
UI's close, the wallpaper, the still picture fading in from 280 ms, Zenith's own frames from 560 ms,
with Android saying its close is over then). One UI was answered once, with no icon. Zenith draws
the card full size from its first frame; the still picture is that card; it leaves for the icon at
about 600 ms. On the commit before (`beb87f7`) the same rig shows no card and the icon swelling,
as on the phone.

## Not changed

- Closing Plain: Android's own close, then the icon landing, as before.
- The Pixel handshake: Android's own window goes into the icon, and the home screen arrives as
  it did. Nothing waits there. Every make but Samsung is still answered.
- One UI with buttons: the home screen waits, empty, for Android's close, and the card goes up
  after it, as before.
- Unlocking: the home screen arrives the way Coming home says, liquid by default.
- How long Zenith waits for Android's own close (`AndroidClose`), but for One UI with gestures.

## Limits

- The card up at once has not been seen on a phone yet, only in the JVM rig modelled on
  Gabriel's recording.
- When One UI takes its still picture, and when it says its close is over
  (`onEnterAnimationComplete`), are not known. The card is up from the first frame and waits at
  least 600 ms, so the still picture is the card either way; if the word never comes, it leaves at
  900 ms.
- Only Samsung has been seen asking and then closing its own way. Another make doing the same
  would show the old fault (no card, and the icon swelling late).
- Swiping to another page while the card goes home leaves it behind for a moment.

## Checked

- `AndroidCloseTest`: a Galaxy is not answered; on One UI with gestures the card goes up at once,
  whatever the wait is set to; One UI's 600 to 900 ms.
- `CloseRulesTest`: the card from the whole screen, solid from its first frame; it goes up at once
  only on One UI with gestures, for a card or a picture.
- The rig's `closingMailOnOneUi`, before and after.
