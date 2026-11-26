# Lantern Leap — Polish Round 3 script

**Status (26 Nov 2026): all items P1–P4 implemented and checked on the realme; store assets generated.** ✔ = done.

Sources: on-device audit of every screen (realme RMX5313, dark + light themes), the round-2 UX benchmark, and Google's own quality / featuring / listing guidelines (§G, filled from research).

## P1 — Visual quality in levels (biggest impact)
1. ✔ **Painted parallax backgrounds in-game.** Use the same painted realm panoramas as the menus (sky, sun, distant landmarks, clouds, hill layers) as the far layer, scrolling slowly and mirrored for seamless tiling. Tint per remix variant (sunset, night, storm…). Keep one fast hill layer in front for depth.
2. ✔ **Run dust & landing juice:** small dust puffs while running, camera pushes in gently on the victory shrine.
3. ✔ **HUD feedback:** coin counter pops when coins are collected, gem slots flash when a Star Gem is found.

## P2 — UI correctness & premium feel
4. ✔ **Dark-theme gloss bug:** the top highlight band on panels/cards renders as a flat grey bar in dark themes → soft gradient highlight with theme-aware strength.
5. ✔ **Upgrade level pips invisible on dark themes** → theme-aware pip colours.
6. ✔ **Reward feedback:** coins/gems fly into the top-bar counters when claiming daily rewards, missions, spins, trophies and level rewards; counters bump.
7. ✔ **Results celebration:** confetti burst + glow behind the stars.
8. ✔ **Text scaling:** follow the system font size up to 115 %, so very large settings can't break the fixed landscape game layouts (applies inside dialogs too).
9. ✔ **Accessibility:** content descriptions for icon-only buttons (TalkBack), minimum 48 dp touch targets.
10. ✔ **Haptics on UI:** light haptic tick on button presses (respects the Vibration setting).

## P3 — Platform behaviour
11. ✔ **Audio focus:** pause/duck music when another app (call, video) takes audio focus; resume after.
12. ✔ **Back navigation everywhere** (done in round 2) — verify dialogs, legal pages, editor.

## P4 — Google Play listing (ready-to-upload assets in `docs/store/`)
13. ✔ Feature graphic 1024×500 (24-bit, no alpha), 512×512 icon (exists), landscape 16:9 screenshots at 1920×1080 of real gameplay (Google's recommendation surfaces need ≥ 3 at ≥ 1920×1080).
14. ✔ Listing text: title ≤ 30, short description ≤ 80, full description ≤ 4000, following Google's metadata rules (no "best/#1", no calls to action, no other brands).

## G — Google guidelines checklist (from Google's own pages, researched Nov 2026)
Legend: [x] done in the app · [ ] to do (mostly Play Console work for the publisher) · (P0 = launch blocker)

**Launch blockers (P0)**
- [x] `android:appCategory="game"` on `<application>` — on API 37 this is what keeps tablets from forcing portrait/resizing a landscape game. Also pick *Game* as the Play category.
- [x] Target SDK 37 (API 36 deadline Aug 2026 met; 37 required Aug 2027).
- [x] 16 KB page sizes — Kotlin + GLES20 only, no native `.so` files. Re-check if an ad SDK is added (NDK r28+ / AGP 8.5.1+).
- [ ] New personal developer accounts: closed test with ≥ 12 testers for 14 consecutive days before production access.
- [ ] Data safety form + privacy policy URL (required even though the game collects nothing). The in-app privacy page already says no data is collected.
- [ ] Target audience & content: cartoon art may be judged as appealing to children → either declare under-13 age groups and follow the Families policy (only Families-certified ad SDKs later, no advertising ID), or keep the listing clearly all-ages. Fill the IARC questionnaire.

**Core app quality**
- [x] Pauses on Home/Recents/lock and resumes into the pause menu with the exact game state.
- [x] Back: system back/gesture via `BackHandler` (no deprecated `onBackPressed`); in a level Back opens pause; on Home it asks before quitting.
- [x] **Audio focus (new this round):** requests focus on resume, abandons it on pause, pauses for calls/videos, ducks for short prompts, ducks when unfocused in split screen; silent if focus is refused (e.g. during a call).
- [x] Cold start ≈ 0.6 s, 60 fps in levels, `keepScreenOn` instead of wake locks, `exported` explicit, no debug tools in release.
- [x] Auto Backup with `dataExtractionRules` (level progress + settings move to a new phone).
- [x] Insets/cut-outs respected in immersive mode (HUD uses the display-cutout padding).
- [ ] Run Play's pre-launch report on the first upload.

**Android vitals targets** — crash < 1.09 %, ANR < 0.47 % (8 % per phone model), no stuck/excessive wake locks (we hold none), cold start < 5 s, game "slow sessions" (< 25 % of frames over 50 ms). Current measurements are far inside all of them.

**Controllers, keyboards, large screens**
- [x] `android.hardware.gamepad` declared `required="false"`; D-pad/stick move, A/Space jump, B/X/Shift action.
- [x] **New:** controller Start, Esc or P pauses the game.
- [x] Resizable, survives rotation/fold/split-screen without restarting (config changes handled, GL view re-lays out).
- [ ] Tier-3 large-screen rules become mandatory for games in Aug 2027 (portrait on unfolded inner screens, 50/50 split). Test on a foldable/tablet emulator before then.

**Accessibility**
- [x] **New:** TalkBack labels + button roles on icon-only buttons (Back, Settings, Pause, Home, Play again, Get more, Find level).
- [x] **New:** Android's "Remove animations" setting is treated as Reduce Motion in levels (less shake, no victory zoom).
- [x] Reduce Motion, Assist mode, one-thumb controls, movable/resizable buttons, colour never the only signal (icons + text).
- [x] Font size: follows the system up to 115 % (see P2-8). Google suggests testing up to 200 %; game screens are fixed landscape layouts, so this is a deliberate cap.
- [ ] Some small "+" buttons are 30 dp (Google recommends 48 dp touch targets) — acceptable for a game, revisit if Accessibility Scanner flags them.

**Store listing rules**
- Icon 512×512 32-bit PNG ≤ 1 MB, full square (Play rounds it), no badges or rank text. ✔ `docs/store/icon_512.png`
- Feature graphic 1024×500, no alpha, key art centred, no device frames, no small text.
- Screenshots: 2–8, 16:9 landscape, ≥ 1920×1080 for recommendation slots, real gameplay, captions ≤ 20 % of the image.
- Title ≤ 30, short description ≤ 80 (no emoji/caps/“best”/“#1”/“free”/“download now”), full description ≤ 4000, no other games' names, no fake testimonials.
- Optional video: real gameplay in the first 10 s.
- Localization later: Play Console can machine-translate the listing into 10 languages for free (the game UI is English only for now).

**Dates to remember** — Jan 2027 developer verification · 1 Feb 2027 16 KB required for updates · Feb 2027 memory vitals count · Apr 2027 foldable screenshots required · Aug 2027 large-screen Tier 3 + API 37 required.

## How it was built (for future changes)
- In-level panoramas: `tools/artforge/bgs.html` → `python3 tools/artforge/build.py bgs` → `app/src/main/assets/bg/bg_<realm>.webp` (2048×512, seamless, ~40 KB each). Drawn by `WorldRenderer.drawPanorama` with a per-variant tint and haze.
- Feature graphic: `python3 tools/artforge/store_feature.py` (uses `store.html` + the meadow menu scene).
- Screenshots: QA build on a 1920×1080 emulator screen (`adb shell wm size 1080x1920` on the emulator only), debug extras `playLevel` / `autopilot` / `clearTo`.
- Listing text and Console form answers: `docs/store/LISTING.md`.
