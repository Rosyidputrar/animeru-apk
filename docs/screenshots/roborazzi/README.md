# Compose-rendered player screenshots

Dihasilkan oleh `./gradlew :app:recordRoborazziDebug` (Roborazzi + Robolectric native graphics)
dari test `PlayerComposeScreenshotTest`. Ini render Compose asli, bukan mockup gambar.

Surface video tampak hitam karena test memakai `PlayerViewModel`/`ExoPlayer` mock dan tidak
mendekode video. Semua kontrol, tipografi, token tema, dan layout berasal dari `PlayerScreen`.

Skenario:
- `player-portrait.png` — 411 dp, font 100%
- `player-portrait-360.png` — 360 dp, font 100%
- `player-portrait-360-font200.png` — 360 dp, font 200%
- `player-fullscreen.png` — 891×411, font 100%
- `player-fullscreen-font200.png` — 891×411, font 200%
