# X-Lunar Android (Capacitor wrapper of x-lunar-pwa v32)

Build: `./build-apk.sh` (needs JDK 17+, Android SDK with platform 35 + build-tools, Node 18+).
No SDK locally? Push this folder to a GitHub repo; the included Actions workflow builds and uploads X-Lunar-32.apk.

## Ad shield (android/app/src/main/java/com/xlunar/app)
- AdBlocker.java: network-level filter on EVERY request, including requests made inside embed iframes.
  Block-list (assets/adblock-hosts.txt) + path/subdomain heuristics; allow-list (assets/adblock-allow.txt) always wins.
  Unknown hosts pass, so players/CDNs keep working.
- No iframe `sandbox` attribute is used (embeds detect it and refuse to play).
- Popups: onCreateWindow denies everything without a user tap; a tap may only open a site in assets/adblock-external.txt, in the browser.
- window.open is stubbed inside embed frames (document-start script); scripted top-level redirects are consumed.
- Native fullscreen for video (landscape, Back exits).
Add a host to adblock-hosts.txt to block it; add to adblock-allow.txt if a player breaks.
