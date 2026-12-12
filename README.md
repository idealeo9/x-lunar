# X-Lunar: Anime, Movies & Series (Android app)

Watch anime, movies and series in one clean app, with a built-in ad shield.

## ⬇️ Download

**[Download the APK (direct link, starts immediately)](https://github.com/idealeo9/x-lunar/releases/latest/download/X-Lunar-32.apk)**

`https://github.com/idealeo9/x-lunar/releases/latest/download/X-Lunar-32.apk`

This link always points to the newest build.

### Install
1. Tap the link above on your Android phone.
2. Open the downloaded file and allow "Install unknown apps" for your browser when asked.
3. If Play Protect warns about an unrecognised app, tap **More details → Install anyway**. It shows for any app that isn't from the Play Store.

Updates: install the newest APK over the old one. If Android refuses, uninstall first. To get updates automatically, add this repo to [Obtainium](https://github.com/ImranR98/Obtainium).

## Features
- Anime, movies and series with trending slideshows and Top 10 rows
- Ad shield: blocks ad, tracker and popup domains at network level without breaking video players
- Native fullscreen video, installable PWA, themes and accent colours

## Ad shield (android/app/src/main/java/com/xlunar/app)
- `AdBlocker.java`: filters every request, including those made inside embed iframes. Block-list `assets/adblock-hosts.txt`, allow-list `assets/adblock-allow.txt` (allow always wins).
- No iframe `sandbox` attribute is used, since many embed players refuse to run under it.
- Popups need a real tap and may only open trusted sites in your browser; `window.open` is disabled inside embeds.

## Build it yourself
`./build-apk.sh` (JDK 21+, Android SDK, Node 18+). Or push to GitHub: Actions builds and publishes the APK under Releases.

Keywords: anime app, anime streaming android, movies app, series app, watch anime free, android apk, pwa, capacitor, adblock, no ads, ad blocker, tv shows.
