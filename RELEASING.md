# Releasing Zenith UI

## Identity

| | |
| --- | --- |
| Application ID | `com.gabriel.zenith_Launcher` (the Kotlin package and `namespace` stay `com.gabriel.zenithui`) |
| Debug builds install as | `com.gabriel.zenith_Launcher.debug` (so a debug and a release build can coexist) |
| minSdk / targetSdk | 29 (Android 10) / 37 |
| Version | `versionCode` and `versionName` in `app/build.gradle.kts` (122 / 4.2 as of 2026-12-04: the Zenith Notch easier to tap (a drop under the status bar), a card for everything it shows and a Liquid Glass style; 121 / 4.1.2 of 2026-12-04: Zenith Connect on far less data (one shelf ask kept on the phone, gzip both ways) on top of 4.1.1; 120 / 4.1.1 of 2026-12-02: no crash when choosing a font, and two rarer crashes fixed; 119 / 4.1 of 2026-11-29: the new icon, other apps' widgets easier to find, tablets that turn without a reshuffle, the coming home maker and a smoother drawer in Lite; 118 / 4.0.2 was 117 under a new number because Play had already taken 117; 116 / 4.0.1 is the release for Play after Zenith went live; a new upload always takes a higher `versionCode`) |

The application ID is permanent once the first build is uploaded to Play. Change it **before**
uploading if you want a different one — edit `applicationId` and `namespace` in
`app/build.gradle.kts` and the `package` lines in the Kotlin sources.

## Signing

The upload key lives in `zenith-upload.jks` with its passwords in `keystore.properties`. Both are
git-ignored. `keystore.properties.example` shows the format.

**Back up `zenith-upload.jks` and the password somewhere safe (password manager, offline copy).**
With Play App Signing you can ask Google to reset a lost upload key, but losing it still costs you
days. Never commit either file.

Key details: RSA 4096, alias `zenith-upload`, valid ~27 years, `CN=Zenith UI`.

## Build

```bash
# Android App Bundle — this is what you upload to Play
./gradlew :app:bundleRelease
# app/build/outputs/bundle/release/app-release.aab

# Signed APK — for sideloading and testing the release build directly
./gradlew :app:assembleRelease
# app/build/outputs/apk/release/app-release.apk
```

Both are signed automatically when `keystore.properties` is present, minified and shrunk with R8
(`optimization { enable = true }` plus `app/proguard-rules.pro`). Current sizes: **AAB 3.5 MB,
APK 2.5 MB** — the debug build is ~57 MB, so always test performance on the release build.

Verify a build before uploading:

```bash
"$ANDROID_HOME/build-tools/36.0.0/apksigner" verify --print-certs app/build/outputs/apk/release/app-release.apk
```

## Before each upload

1. Bump `versionCode` (must increase every upload) and `versionName`.
2. Install the release APK on a real device and walk the first-run flow — R8 shrinking is only
   exercised in release builds.
3. Update "What's new" in `play/listing.md`.
4. If the purchase path changed, test it with a licence tester on a build installed from a Play
   track. Play Billing does nothing in a sideloaded build, and nothing at all on an emulator with
   no Play Store — the buy button says so rather than failing quietly, which is the expected
   result there, not a bug.

## Play Console checklist

- [ ] Create the app (Personalisation category, free).
- [ ] Upload `app-release.aab` to Internal testing first; install from the test link before going to production.
- [ ] Store listing: copy from `play/listing.md`.
- [ ] Graphics: `play/icon-512.png`, `play/feature-graphic-1024x500.png`, `play/screenshots/`.
- [ ] Privacy policy: paste `https://firegb2012.github.io/zenith-privacy/`. It is served from `docs/index.html`
      by GitHub Pages (Settings -> Pages -> Source: `main`, folder `/docs`).
- [ ] Data safety: full answers in `play/listing.md`. "No data collected" only for a build with no
      server address; a build with one collects what is listed there.
- [ ] Content rating questionnaire: no user-generated content, no ads, no data sharing.
- [ ] Target audience: 13+ or Everyone; no ads declaration.
- [ ] App access: tick "All functionality is available without special access". An account is
      optional and anyone can make one in the app; see `play/listing.md`.
- [ ] Monetisation → In-app products: create `zenith_plus` (the lifetime pass, "Forever" in the
      app) at $10 exactly as specified in `play/listing.md` and **activate** it. If it already
      exists at the old $14.99, change its price to $10.
- [ ] Monetisation → Subscriptions: `zenith_plus_monthly` carries two auto-renewing base plans, and
      **both** must be **active**: the monthly one at $4 a month, keeping its 7 day free trial
      offer, and a new base plan `three-months`, billed every 3 months, at $8. The steps are in
      `play/listing.md`. On a new Play account, make the products before the first release reaches
      testers, or the app will correctly report that the purchase is unavailable.
- [ ] Timing, for products that already exist: change the prices and add `three-months` only once
      the first build with three plans is on the track testers install from. An older build sells
      whichever plan Play lists first as its Monthly, which could be the 3 months one at "$8.00 a
      month", and says the pass costs about eight months of the monthly. The new build shows what
      Play has, so it is right before the change and after it.
- [ ] Setup → License testing: add your own Gmail address so you can test the buy flow for free.
- [ ] Note: the moment the monthly base plan has its free-trial offer, Play runs the seven days
      instead of the app. No new build needed — see `play/listing.md`.
- [ ] Declare in-app purchases on the store listing (the Ads answer stays "No").
- [ ] No hardware feature may be required unless Zenith cannot work without it: Play's pre-review
  check stops a release that rules devices out ("Erklæringer om påkrævede hardwarefunktioner").
  MainActivity's portrait lock makes Android imply `android.hardware.screen.portrait`, so the
  manifest marks it `required="false"` (since 108). A new `uses-feature` gets `required="false"` too.
- [ ] App content → **Accessibility API**: release builds leave both accessibility helpers out
  (`app/src/release/AndroidManifest.xml`), so no declaration is needed for now. 106 had them and
  Play would not save its release without the declaration; 107 is the same app without them, and
  in it Lock the phone, the Lock helper row and App pictures are not offered. Debug builds keep
  both. To put them back: make the declaration below, delete that file, build again.
  Since the lock helper (`data/LockService.kt`), Play asks
  for a declaration. Zenith is *not* an accessibility tool; the use is "lock the screen with a
  gesture the user chose". The in-app disclosure is the "Lock with a gesture" sheet, shown before
  Android's page opens. Play also wants a short video of that flow: set Double tap to Lock the
  phone, double tap, read the sheet, turn the helper on, double tap again.
  The app picture helper (`data/PictureService.kt`) is a second use on the same declaration:
  "pictures of the app on screen, taken so it can be seen going back into its icon when closed and
  out of it when opened; kept in memory for at most five minutes, never saved or sent; it cannot
  read the screen". Its disclosure is the "App pictures" sheet (Settings → Motion & feel → App
  pictures); the video shows that row, the sheet, the helper turned on, then an app closed into its
  icon. Installed from outside Play (an APK from a browser or file manager), Android greys the
  switch out until *Allow restricted settings* is chosen from the menu in Zenith's App info; the
  sheet says so.
- [ ] Permissions note for the reviewer: notification access (`NotificationDots`) only counts
  what each app has showing, for dots; nothing in a notification is read, kept or sent.
- [ ] Keep Play App Signing enabled (default) so Google holds the release key.

## Turning the server on

The app has no server until `server.properties` says where it is. With both lines empty, nothing of
accounts is shown and the app sends nothing. To turn it on:

1. Send `server/PROMPT-FOR-SERVER-AI.md` to whoever runs the server. It installs
   `server/zenith_server.py` unchanged and answers with a ZENITH SERVER REPORT.
2. In Google Cloud (APIs & Services → Credentials) make one **Web application** OAuth client and an
   **Android** client for each key the app is ever signed with: this PC's debug key
   (`com.gabriel.zenith_Launcher.debug`), the upload key and — after the first upload — Play's
   **App signing** key, whose SHA-1 is in Play Console → Setup → App signing
   (`com.gabriel.zenith_Launcher` for both). Without the App signing one, Continue with Google
   works in a build installed by hand and fails in the one installed from Play.
3. Put the server's `https://` address and the Web client ID in `server.properties`, and give the
   same Web client ID to the server (`ZENITH_GOOGLE_CLIENT_ID`, as the prompt's "Later" says).
4. Build, and walk it on a real phone: create an account, sign out, sign in, Continue with Google,
   back up to the account and restore, use a code from a second account, delete the account.
5. Before that build reaches anybody: copy `docs/index.html` to the `zenith-privacy` repo (the
   policy now describes accounts), fill in Data safety and the Delete account URL from
   `play/listing.md`, and paste the new listing text.

To try it without any of that: `python server/zenith_server.py` on this PC, then
`./gradlew :app:assembleDebug -PzenithServerUrl=http://10.0.2.2:8787` and install on an emulator.
A debug build may talk plain HTTP to the PC it runs beside, and to nothing else.

## Notes for the reviewer

Zenith UI replaces the home screen, so on first run it asks to become the default home app via the
standard `RoleManager` dialog. It needs no sensitive permissions: app discovery uses `LauncherApps`
with a `<queries>` element rather than `QUERY_ALL_PACKAGES`.
