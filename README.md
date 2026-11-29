# Lantern Leap: Rufi's Adventure — Developer Guide

An original 2D side-scrolling platformer for Android. Rufi the red panda runs, jumps and tail-twirls through
**10,000 generated levels** in **10 painted realms**. The game runs on a small custom **OpenGL ES 2** engine, and every
menu is **Jetpack Compose**. All art is drawn by code (the `tools/artforge` pipeline) and all audio is synthesised at
runtime, so the repo has no third-party art or sound files.

This file explains what the code contains, how the parts fit together, and how to change things safely.

| | |
|---|---|
| Package / applicationId | `com.ngstudio.lanternleap` |
| Language | Kotlin 2.2 (JVM 11), Gradle Kotlin DSL, AGP 9.4, version catalog in `gradle/libs.versions.toml` |
| SDK | minSdk 26, targetSdk / compileSdk 37 |
| UI | Jetpack Compose (Material3 BOM 2026.02) + `core-splashscreen` |
| Game rendering | Hand-written GLES 2.0 sprite batcher on a `GLSurfaceView` |
| Orientation | Landscape (`sensorLandscape`), immersive full screen |
| Size | Release APK ≈ 10.7 MB, cold start ≈ 0.6 s, 60 fps on a budget phone |
| Network / data collection | None. Everything is offline and stored on the device |

---

## 1. Quick start

```bash
./gradlew assembleDebug                 # debug APK -> app/build/outputs/apk/debug/
./gradlew installDebug                  # install on the connected device
./gradlew testDebugUnitTest             # all JVM unit tests (incl. generating + validating all 10,000 levels, ~1 min)
./gradlew assembleQa                    # release-optimised build that keeps the debug tools
./gradlew assembleRelease               # store build (signed with keystore.properties if present)
```

Release signing is optional. Create `keystore.properties` in the project root with `storeFile`, `storePassword`, `keyAlias` and
`keyPassword`. If the file is missing, release builds use the debug key, so they still install for testing.

### Build types

| Build | `ADS_UNLOCK_ENABLED` | `DEBUG_TOOLS` | Minified | Use |
|---|---|---|---|---|
| `debug` | true (simulated ad) | true | no | Day-to-day development |
| `qa` | true | true | yes (R8) | Release-speed testing, performance logs, store screenshots |
| `release` | false | false | yes (R8) | Play Store |

Both flags are `BuildConfig` fields set in `app/build.gradle.kts`.
- `ADS_UNLOCK_ENABLED` decides whether tapping a locked level offers "Watch ad to unlock".
- `DEBUG_TOOLS` enables the launch extras below, the debug buttons in Settings and the `LanternPerf` logs.

### Debug launch extras (debug and qa builds only)

```bash
adb shell am start -n com.ngstudio.lanternleap/.MainActivity --ei playLevel 351              # jump straight into level 351
adb shell am start -n com.ngstudio.lanternleap/.MainActivity --ei playLevel 2 --ez autopilot true   # let the DemoPilot bot play
adb shell am start -n com.ngstudio.lanternleap/.MainActivity --ei clearTo 137                # mark levels 1..137 as cleared
adb shell am start -n com.ngstudio.lanternleap/.MainActivity --es festival winter             # force a festival (lights, colours, eid, lunar, spooky, winter)
```

Useful level numbers:
- Level 50 is the first boss.
- Levels 101, 351 and 1001 show caves, volcano and a night remix.
- Levels 2551 and 1751 show the Winter and Storm remixes.

---

## 2. Project map

```
app/src/main/java/com/ngstudio/lanternleap/
├── LanternApp.kt          Application: loads the save, warms the level cache, starts audio, wires the sound/haptic hooks
├── MainActivity.kt        Single activity: splash, immersive mode, audio focus, key routing, debug launch extras
├── core/                  Pcg32 (deterministic RNG), MathX (easing, damping, hash noise)
├── physics/               Phys (all movement constants), PlayerSim (deterministic player controller)
├── level/                 Level data, tile ids, realms & remixes, difficulty script, generator, validator, cache
├── game/                  GameWorld (the simulation), entities, player, particles, DemoPilot bot, Sound/Haptics hooks
├── render/                GlCore (textures, atlases, batcher), GameView (GL thread + loop), WorldRenderer, RufiRig, Controls
├── audio/                 Runtime synthesiser: engine, AudioTrack output, SFX synth, songs, effects
├── data/                  Save (progress + settings), Catalog (shop items, missions, trophies), Animals, Ghosts
├── ads/                   RewardedAds interface + simulated debug ad (no real ad SDK yet)
└── ui/
    ├── AppRoot.kt         Screen stack (Nav), screen switcher, toasts, reward-flight layer, exit dialog
    ├── theme/             UiTheme + ThemeBook (58 app themes), fonts, AudioBus
    ├── components/        Shared Compose widgets (buttons, panels, dialogs, effects)
    └── screens/           Intro (splash/onboarding), Home, Levels, Shop, Profile (+Settings, Legal), Game (HUD), ControlsEditor

app/src/main/assets/
├── atlas/                 Sprite atlases: main, animals, realm_<realm> (.webp image + .txt region list)
├── bg/                    In-level painted parallax panoramas bg_<realm>.webp (2048×512, seamless)
├── legal/                 privacy.html, terms.html, style.css, fonts (shown in an in-app WebView)
└── licenses/              OFL licences for the two bundled fonts

app/src/main/res/
├── drawable-nodpi/        UI images made by artforge: ic_* icons, skin_*, animal_* (68), petui_*, scene_* menu panoramas, hint_*, rufi_* poses
├── font/                  fredoka.ttf (body), lilita_one.ttf (display)
├── mipmap-anydpi-v26/     Adaptive launcher icon (icon_bg / icon_fg / icon_mono)
└── xml/                   Backup + data-extraction rules (progress moves to a new phone)

app/src/test/java/...      Unit tests (physics, difficulty, all-levels generation, validator, audio)
tools/artforge/            Art pipeline (HTML/JS canvas painters rendered by headless Chrome, packed by Python)
docs/                      GAME_MASTER_PLAN.md (design + history), POLISH_ROUND3.md (latest polish + Google checklist), store/ (Play listing kit)
```

---

## 3. Architecture at a glance

```
            ┌──────────────── UI thread (Compose) ────────────────┐
MainActivity ─► AppRoot ─► Nav stack ─► Home / Levels / Shop / Profile / Settings / Legal
                                   └─► GameScreen ── HUD, pause, results (Compose overlays)
                                          │  hosts
                                          ▼
            ┌──────────────── GL thread ─────────────────────────┐
            GameView (GLSurfaceView) ─► GameRenderer.onDrawFrame
                 fixed 60 Hz steps:  GameWorld.step(input)   ◄── TouchControls / keys / DemoPilot
                 every frame:        WorldRenderer.render(alpha) ─► Batch ─► GLES 2
                 callbacks:          GameListener (HUD, events, complete, death) ─► posted to the UI thread

  Level n ─► LevelCache (background thread) ─► LevelGenerator ─► LevelValidator (uses the same PlayerSim)
  Sounds  ─► Sound.play / AudioBus ─► Audio ─► AudioEngine ─► AudioOutput (own audio thread, AudioTrack)
  State   ─► Save (Compose-observable fields, SharedPreferences + binary progress file)
```

### Threads
- **UI thread** runs Compose and the screen logic.
- **GL thread** runs both the simulation and the rendering. The simulation is not on its own thread, so there are no locks in game code.
- **Level generation** happens on a single background executor (`LevelCache`). `GameScreen` also asks for levels from `Dispatchers.Default`.
- **Audio** renders on its own `THREAD_PRIORITY_AUDIO` thread. Every engine command is lock-free and allocation-free.
- Results from the game reach the UI through `GameListener` callbacks, which `GameScreen` posts to the main looper. Input goes the other way through `TouchControls` (atomic bit fields) and `InputRouter`.

### Units and coordinates
- **1 world unit = 1 tile.** The y axis points **up**, and `(0,0)` is the bottom-left of the level.
- Art is drawn at **128 px per tile** (`PX = 1/128` in `GlCore.kt`). Region pivots in the atlas files are in pixels, measured from the top-left.
- Entity positions are the **bottom-centre** of their hitbox.

### Game loop (`render/GameView.kt`)
- The simulation steps at a fixed `Phys.DT` (1/60 s), with at most 6 catch-up steps per frame.
- Rendering interpolates between the previous and current state using `alpha = acc / DT`.
- Anything that moves must store `prevX/prevY` (and the camera `prevCamX/Y/prevZoom`) at the start of each step in **every** state, including win and death animations. Otherwise the picture jitters. The comment at the top of `GameWorld.step()` explains this.

---

## 4. Levels (`level/`)

### Level → world → realm → remix (`Realm.kt`)
- **50 levels per world, 200 worlds.** `world = (n-1)/50`.
- `realm = Realm.entries[world % 10]`. The ten realms are Meadow, Forest, Caves, Desert, Frost, Lagoon, Candy, Volcano, Grove and Clockwork.
- `cycle = world / 10` picks the **remix variant**: Dawn (the original look), Sunset, Night, Storm, Autumn, Winter, Ancient, Harvest, Eclipse and Crystal. After those ten, a second pass of "+" remixes follows.
- Every 50th level is a **boss** (`isBoss`). Every other 10th level is a **gate** level (`isGate`): slightly longer and with a guaranteed theme drop.
- `Mod` flags add modifiers per realm and remix: darkness, wind, rain, snow, ice floors, fast platforms, extra turrets, falling leaves and more.
- `LevelCatalog.UNLOCK_*` is the **mechanic schedule**: the level number where each enemy or mechanic first appears. For example, spikes arrive at 11, wall jump at 61, water at 251 and lava at 351.

### Difficulty (`Difficulty.kt`)
- `tier = (n-1)/5`. The game gets **strictly harder every 5 levels**, and `DifficultyTest` enforces this.
- `D(t) = ln(1 + t/4) / ln(1 + 2000/4)`, with a small ramp inside each tier.
- `Difficulty.Params(level)` turns `d ∈ [0,1]` into concrete numbers: length (220–600 tiles), maximum gap (2–4 tiles), enemy density, timer, checkpoints and more.

### Generator (`LevelGenerator.kt`)
- `LevelGenerator.generate(n)` is **deterministic**. The PCG32 seed comes from the level number and the attempt number, so a given level is identical on every phone.
- Inside, the `Gen` class builds the level:
  1. **Levels 1–10** are hand-designed tutorials (`buildHand`, lengths in `HAND_LENGTH`), each followed by random patterns.
  2. Other levels chain **29 weighted patterns** (`pats` table): flat, step, gap, islands, pillars, floating, crates, pyramid, gauntlet, spikes, spring, movers, turrets, crumble, bats, wall shaft, conveyor, saws, rocks, geyser, ice, water, bounce, lava, high road, valley and more. Each pattern has a minimum level and a weight that depends on difficulty. Newly unlocked patterns are boosted for 10 levels.
  3. Boss levels build an arena (`buildBoss`). Some levels get a hidden bonus room reached through a portal (`buildBonusRoom`).
  4. After validation, `finalizeWith` places coins, crates, checkpoints, the 3 Star Gems, portals and decor.
- If an attempt fails validation, the generator retries with the next attempt number. It falls back to a guaranteed-safe level only if it has to; the 10,000-level test proves this currently never happens.
- `generateFree(seed, salt)` builds Endless Dash and Daily Challenge runs.

### Validator (`LevelValidator.kt`)
- The validator proves a level can be finished **with the real physics**.
- `Trajectories` records jump, walk-off, launch and wall-jump paths once, using `PlayerSim` in empty space. These are swept from every standable cell, and a path counts only if it never touches walls, hazards, lava or the bottom of the world.
- Moving platforms are modelled as one-way "ghost bridges", springs and geysers as launchers, and water as freely swimmable.
- A BFS from the start must reach the goal.

> ⚠️ **Changing `Phys`, `PlayerSim`, the generator or the validator changes levels.** Always run
> `./gradlew testDebugUnitTest` afterwards. `LevelGenerationTest` generates and validates all 10,000 levels.
> Changes after release also alter levels that players have already cleared. That's harmless for saves, since progress is
> stored per level number, but keep it in mind.

### Cache (`LevelCache.kt`)
- A single background thread keeps an LRU of 4 levels and prefetches the next level, so PLAY and Next start instantly.
- `warmUp()` precomputes the validator trajectories while the app launches.

---

## 5. Gameplay (`game/`, `physics/`)

| File | What it holds |
|---|---|
| `physics/Phys.kt` | Every movement constant in one place: run speed 5.8 tiles/s, acceleration, friction, jump 18, gravity up/down, twirl, wall jump, swim, spring and bounce speeds, hitbox sizes |
| `physics/PlayerSim.kt` | Deterministic controller: coyote time, jump buffer, corner correction, variable jump height, twirl, wall slide/jump, swim, glide (leaf power), ground pound. It sets `events` bits (`EV_JUMP`, `EV_LAND`, …) that the world turns into sound and effects |
| `game/GameWorld.kt` | The whole simulation: states `PLAYING / DYING / WON / OVER`, collisions, enemies, boss, pickups, crates, checkpoints, gems, portals, bonus room, timer, score, camera (incl. victory zoom), shake, weather, ghost recording, HUD snapshots. `RunConfig` (inputs), `RunResult` (outputs) and `GameListener` live at the top of the file |
| `game/Entities.kt` | `Enemy` (10 kinds), `Boss` (10, one per realm), `Pickup`, `Projectile`, `Mover`, `Spring`, `Geyser`, `Saw`, `FallingRock`, `Checkpoint`, `Gem`, `Portal`, `Sign`, `FlyCoin`, `Pet` |
| `game/Player.kt` | Power state (small, Mighty, Spark), hearts, timers, animation state, squash and stretch, scarf physics |
| `game/Particles.kt` | Pooled particle system (dust, sparkle, ring, confetti, firework, debris, snow, rain, leaves) |
| `game/DemoPilot.kt` | Debug autopilot for device smoke tests and screenshots. It's a weak player: it clears only a few levels |
| `game/Sound.kt` | `Sound.play(Snd.X)` and `Haptics.pulse(ms)` hooks, wired up in `LanternApp` |

Modes are listed in `Mode`: `CAMPAIGN`, `DAILY` (one seeded level a day) and `ENDLESS` (stages of rising difficulty).

---

## 6. Rendering (`render/`)

- **`GlCore.kt`**
  - `Texture` loads WebP files from assets, with mipmaps.
  - `Atlas` / `Region` read the `.txt` format. Each line is `name x y w h pivotX pivotY`.
  - `Batch` is a single-shader triangle batcher in **premultiplied alpha**. `Col.pack()` gives a normal colour; `Col.add()` gives an additive glow (alpha 0). Helpers: `draw`, `rect`, `gradient`, `solid`, `strip` (hill silhouettes), `ribbon` (scarf, trails).
- **`GameView.kt`**
  - `GameRenderer` owns the GL resources: the `main` atlas always, the current `realm_*` atlas, the `bg_*` panorama and the `animals` atlas only when an animal skin is used.
  - It runs the loop and calls `WorldRenderer`.
- **`WorldRenderer.kt`** draws back to front:
  1. Sky gradient, stars and sun.
  2. Clouds and the **painted panorama** (`drawPanorama`: slow horizontal parallax, gentle vertical parallax, tinted per remix).
  3. One procedural near-hill strip.
  4. Back decor, then autotiled terrain (16-mask tiles plus lips).
  5. Movers, boss, special tiles, level objects, coins, enemies, pickups, Rufi, projectiles, particles, liquids.
  6. Front decor, then darkness (lantern light).
  7. Vignette.
- `Palette.of(realm, variant)` holds every colour, so one realm's art serves all 10 remixes.
- **`RufiRig.kt`** builds Rufi (and the 68 animals) from parts: body, head, ears, arms, legs and tail, posed procedurally. The pose comes from `poseFor()` (idle, run, jump, twirl, swim, glide, win, hurt and so on). Rig offsets mirror `tools/artforge/rig.js`, so **change both together**.
- **`Controls.kt`** contains `TouchControls`: on-screen buttons that are resizable, movable and adjustable in opacity, plus left-handed and one-thumb modes. It also maps keyboard and controller keys (D-pad / A / B / Start / Esc). `InputRouter` connects the activity's key events to the active game.

### 6b. 3D renderer: Godot 4.7.2 (`godot/` + `app/.../godot/`)

The default renderer is real-time 3D drawn by an embedded **Godot** engine. The Kotlin simulation above is unchanged; Godot only draws it. The renderer above stays as **Classic 2D** (Settings → Graphics) and as the automatic fallback if Godot can't start. Design and status: `docs/GODOT_3D_MASTER_SCRIPT.md`.

- **Embedding:**
  - `MainActivity` (a `FragmentActivity` and `GodotHost`) puts one `GodotFragment` under the Compose UI for the whole process. Godot can't be re-initialised in-process, so never remove or replace that fragment.
  - Menus are opaque. The game, Showroom and photo screens are transparent (`Godot3D.gameVisible`).
- **Bridge (`LanternBridge`, GDScript singleton `LanternBridge`):**
  - Kotlin sends commands as a signal: start or end a level, showroom, photo.
  - GDScript pulls a level blob (`LevelBlob`, written in Godot's binary Variant format by `VarWriter` and decoded by `bytes_to_var`).
  - Every frame GDScript pulls a snapshot (`GameSession.frame`). The layout constants live in `GameSession` **and** `godot/scripts/proto.gd`; keep them in sync.
- **Godot side (`godot/scripts`):**
  - `world.gd`: level build, camera, per-frame apply.
  - `creature.gd` and its parts (`char_spec`, `ears`, `limbs`, `tails`, `markings`, `accessories`, `emotes`): the 3D character rig for Rufi, skins and animals.
  - `enemies.gd`, `bosses.gd`, `items.gd`, `tile_art.gd`, `props.gd`, `prop_art.gd`, `backdrop.gd`: models and scenery, all built from code with `mesh_kit.gd`.
  - `species.gd` and `species_head.gd`: per-family anatomy (10 families plus per-species overrides), painted fur patterns and face masks, so each animal has its own skull, snout, eyes, ears and tail instead of one shared head.
  - `ambient.gd` with `ambient_wing` / `ambient_glow` shaders: butterflies, fireflies, embers, dust motes and bird flocks, each layer one GPU-animated MultiMesh.
  - `zappers.gd`: the toy weapons' held props, shots and zapped-foe looks (bubble, ice block).
  - `fx.gd`: particles from the Kotlin sim as MultiMesh buffers.
  - `overlay.gd`: vignette, darkness, letterbox, photo filters.
  - Shaders: unshaded toon lighting (`toon.gdshaderinc`), so the Mali GPU never runs per-light passes.
- **Terrain mesh** is built in Kotlin (`TerrainMesher`) and sent in the blob.
- **Build the 3D layer:** `tools/godot/build_pck.sh`. It runs the headless editor in `tools/godot/bin/` (not in git) and exports the project into `app/godot-assets/`, an extra APK assets root. The release engine reads `res://` from APK assets and refuses external packs. **Re-run it after every change in `godot/`.**
- **Desktop tools (Mac):**
  - `godot/tools/preview.tscn`: render real levels. Data comes from `./gradlew :app:testDebugUnitTest --tests '*GodotPreviewExport*' -Dpreview.levels=1,52`. Add `vista=<file>` for menu backgrounds.
  - `portraits.tscn`: all menu character PNGs, the zapper icons (`weapon_*.png`), the app icon and the splash icon. Pass `only=<prefix>` to render a subset.
  - Preview export extras: `-Dpreview.weapon=<0..6> -Dpreview.fire=<every N steps>` make the autopilot fire.
  - `gallery.tscn`: model sheets.
  - `prim_test.tscn`: mesh winding check.
  - `godot/tools/gen_animal_db.py`: regenerates `animal_db.gd` from `tools/artforge/animals.js`.
- **Zappers (FIRE button):** see `docs/ROUND4_VISUALS_WEAPONS_POLISH.md` §C.
  - `data/Weapons.kt` defines the 7 toy weapons and their stats.
  - `GameWorld.updateFire` / `fire` / `shotHits` run them.
  - Shots are `Projectile` types 10–16. Foes get `bubbled` and `frozen` timers.
  - Snapshot header slots `H_WEAPON` 31, `H_FIREANIM` 32 and `H_GLOW` 33. Enemy slot a4 packs bits: solid phase 1, frozen 2, bubbled 4.
  - Shooting never touches `PlayerSim`, so the level validator is unaffected.
- **Performance (realme RMX5313):** about 60 fps on High, about 51–65 draw calls, about 120k triangles, bridge plus apply about 2 ms per frame.
  - Shader warm-up (about 4.5 s) runs behind the menus at boot.
  - Balanced quality uses 0.8 render scale **without** MSAA. On 4.7.2 Mali, MSAA combined with a scale below 1 leaks memory.

---

## 7. App UI (`ui/`)

- **Navigation.**
  - `Nav` in `AppRoot.kt` is a simple stack of `Screen` objects: `Splash`, `Onboarding`, `Main` (tabs), `Settings`, `ControlsEditor`, `Legal(terms)` and `Game(GameRequest)`. Use `Nav.push / pop / replace / reset`.
  - `Main` has a 4-tab dock: Home, Levels, Store and Profile. Back on Home asks before quitting.
  - Back is handled with `BackHandler` everywhere. Inside a level, Back toggles the pause menu.
- **Themes.**
  - `ThemeBook` (`ui/theme/Themes.kt`) defines 58 palettes as `Spec`s. `build()` turns each one into a `UiTheme`: sky, hills, panel, primary, accent, text and a `dark` flag.
  - The current theme is provided through `LocalUi`. Read it with `ui.panel`, `ui.primary` and so on.
  - Themes are **found, not bought**: see `Save.rollThemeDrop`.
- **Shared components** (`ui/components/Components.kt`):
  - Text and buttons: `GameText` (outlined display text), `BodyText`, `GameButton`, `RoundIconButton`. Buttons include press animation, sound, haptic tick and TalkBack labels via `iconLabel()`.
  - Containers: `Panel`, `CurrencyPill`, `GameDialog` (pop-in, never taller than the screen, scrolls), `ProgressBar`.
  - Modifiers: `pulse`, `bob`, `spinForever`, `bumpOn` (pop when a value changes).
  - Effects: `softGloss`, `RewardFx` (coins and gems fly into the top-bar counters), `ConfettiBurst`, `GlowRays`, `CappedFontScale`.
- **Screens.**
  - `Intro.kt`: splash, and the onboarding, which intentionally has **no skip button**.
  - `Home.kt`: top bar, PLAY, feature buttons, and the Daily reward, Lucky Spin and Missions dialogs.
  - `Levels.kt`: world list, level-node map, level preview, locked-level dialog with the ad option.
  - `Shop.kt`: Skins, Animals, Pets, Trails, Boosters, Upgrades and the Themes collection, with "Try before you buy".
  - `Profile.kt`: stats, trophies, Settings (2-column layout) and the Legal WebView.
  - `Game.kt`: `GameScreen` hosts the GL view, HUD, intro card, banners, pause, help offer and results (including theme and animal drops).
  - `ControlsEditor.kt`: drag the on-screen buttons into place.
- **Sounds from UI code** go through `AudioBus.play("UI_TAP")`, `AudioBus.music?.invoke("MENU")` and so on. The names are the `Sfx` / `Song` enum names.

---

## 8. Data and economy (`data/`)

- **`Save.kt`** is the single source of truth.
  - Every field is a Compose state, so the UI updates on its own.
  - **Meta** (coins, gems, owned items, settings, missions, stats) lives in `SharedPreferences`.
  - **Level progress** (cleared, stars, gem mask × 10,000) lives in a compact binary `AtomicFile` in `files/save/`.
  - `runConfig()` builds the `RunConfig` for a level from upgrades, boosters, settings and skin.
  - `applyResult()`, `applyDaily()` and `applyEndless()` hand out rewards.
- **Unlocking.**
  - Only level 1 starts unlocked. Level *n* opens when *n−1* is cleared, or when it was unlocked with an ad (`adUnlocked`, debug and qa builds only).
- **Rewards.**
  - Coins come from the level plus a star and first-clear bonus.
  - Each new Star Gem gives 1 gem, and a boss's first clear gives +5 gems.
  - Each first clear can drop a **theme**: a 14 % chance, guaranteed on gate and boss levels. Boss first clears can also drop a **secret legendary animal**.
- **`Catalog.kt`** lists the 12 skins, 4 pets, 5 trails, 4 boosters, 3 upgrades, the 7-day login calendar, the spin wheel with its odds, the mission pool and the 30 trophies.
- **`Animals.kt`** is **generated** by `tools/artforge/gen_animals_kt.py`; don't edit it by hand. It lists 68 animals with rarity, price and a `secret` flag.
- **`Ghosts.kt`** stores your best run of each level (the 300 most recent levels) and replays it as a translucent ghost.
- **Backup:** `res/xml/data_extraction_rules.xml` includes shared preferences and `files/save/`, so Android backup moves progress to a new phone.

---

## 9. Audio (`audio/`)

Everything is synthesised; there are no audio files.
- `Synth`, `Patches` and `Effects` are instruments and effects.
- `SfxSynth` defines 43 sound effects, enum `Sfx`.
- `SongBook` and `SongFormat` hold 15 original songs (enum `Song`) written as note data. `SongPlayer` plays them, with crossfades, a tempo boost when time is low and a Comet-power layer.
- `AudioEngine` is pure Kotlin, so tests can render it offline. `AudioOutput` is the only Android part: one streaming `AudioTrack` on an audio-priority thread.
- **`Audio`** is the facade the app uses: `init`, `play`, `playMusic`, `playJingle`, volumes, `onPause/onResume`, `onFocusChange`.
- `MainActivity` requests **audio focus** on resume and gives it up on pause. Calls and videos pause the sound; short prompts and split screen duck the music.
- Game code uses `Snd` (in `game/Sound.kt`). It's mapped to `Sfx` **by name**, so keep the names identical.

---

## 10. Art pipeline (`tools/artforge/`)

All sprites, tiles, icons, the app icon, menu scenes and the store art are painted with Canvas2D in JavaScript.
`run.py` opens a page in headless Chrome, which must be installed at the default macOS path.
- `build.py` packs the output into WebP atlases.
- `bgs.html` makes the in-level panoramas, and `scenes.html` the menu panoramas.
- `store_feature.py` makes the Play feature graphic.

```bash
cd tools/artforge
python3 build.py                 # everything: main, ui, animals, animal_previews, bgs, realm:* (several minutes)
python3 build.py main            # one target: main | ui | animals | animal_previews | bgs | realm:meadow ...
python3 run.py scenes.html /tmp/scenes   # menu panoramas as PNG -> save as res/drawable-nodpi/scene_<realm>.webp
python3 gen_animals_kt.py        # regenerate data/Animals.kt from animals_catalog.txt
python3 store_feature.py         # docs/store/feature_graphic_1024x500.png
```

| Source | Draws |
|---|---|
| `lib.js` | Helpers: colour maths, gradients, shapes, `sprite` / `spriteSS` (2× supersampled), seeded RNG |
| `hero.js` + `rig.js` | Rufi's parts, eyes, mouths, hats and accessories, and the rig layout (mirrored in `RufiRig.kt`) |
| `animals.js` | 68 animal characters on the same rig |
| `enemies.js`, `bosses.js` | 10 enemies and 10 bosses with animation frames |
| `items.js` | Coins, gems, power-ups, level objects, pets, effects, touch-control buttons |
| `tiles.js` | Realm palettes, 16-mask autotiles, lips, blocks, decor, landmarks, clouds |
| `ui.js` | UI icons, skin previews, pet previews, Rufi poses, adaptive and Play icons, splash icon |
| `preview_*.html` | Contact sheets for reviewing art in a browser |

After editing any `.js` file, rebuild the affected target and check the result in game.
- Tiles are **edge-extruded** in the atlas so filtering never shows seams.
- Keep tile art aligned to 128 px per tile.

---

## 11. Tests (`app/src/test`)

| Test | Checks |
|---|---|
| `PhysicsTest` | Jump height/distance and timing stay in the designed range |
| `DifficultyTest` | Difficulty rises strictly every 5 levels; gap and length limits |
| `LevelGenerationTest` | **All 10,000 levels** generate, validate, and never fall back to the safe level (~60 s) |
| `ValidatorNegativeTest` | The validator accepts a 4-tile gap and rejects an impossible 9-tile gap |
| `PilotSmokeTest` | Runs the DemoPilot through early levels and reports (informational) |
| `DebugLevelTest` / `DebugDump` | Prints a level as ASCII for debugging |
| `audio/*` | Every SFX and song renders cleanly, music timing, real-time CPU budget with zero allocation, start-up cost |

```bash
./gradlew testDebugUnitTest -Dlevels.from=1 -Dlevels.to=500 --tests '*LevelGenerationTest*'   # a level range only
./gradlew testDebugUnitTest -Ddump.level=351 --tests '*DebugLevelTest*'                       # ASCII dump of level 351
```

There are no instrumented or UI tests. UI changes are checked on a device with the debug extras above.

---

## 12. Common changes (recipes)

**Add a skin**
1. Draw any new hat or accessory in `hero.js`, add its anchor to `HAT_POS` in `rig.js` **and** `RufiRig.kt`, and add the preview to the `SKINS` list in `ui.js`.
2. Run `python3 build.py main ui`.
3. Add a `Skin(...)` entry to `Catalog.skins`, and update the "Own every skin" trophy goal if needed.

**Add an app theme**
- Add a `Spec(...)` to `ThemeBook.specs`. Use natural colours (no neon), and set `dark = true` for dark palettes.
- It enters the random drop pool automatically.

**Add an animal**
1. Add it to `animals.js` and `animals_catalog.txt`.
2. Run `python3 build.py animals animal_previews && python3 gen_animals_kt.py`.

**Add an enemy**
1. Pick a new id in `E` (`Tiles.kt`).
2. Add its behaviour to `Enemy` (`Entities.kt`) and its interaction in `GameWorld.updateEntities`.
3. Add sprites in `enemies.js`, then map them in `WorldRenderer.enemyRegion`.
4. Add it to `enemyPool` in the generator, plus an `UNLOCK_*` level in `LevelCatalog`.
5. Run the full test suite.

**Add a level pattern**
1. Write `patXxx()` inside `Gen`.
2. Register it in the `pats` table with a minimum level and a weight.
3. Run `LevelGenerationTest`.

**Tune difficulty or movement**
- Edit `Difficulty.Params` or `Phys`, then run **all** tests. Physics changes affect what the validator accepts.

**Add a sound or song**
1. Add the enum entry in `AudioTypes.kt` and its patch in `SfxSynth` (or notes in `SongBook`).
2. For gameplay sounds, add the same name to `Snd`.
3. The audio tests cover new entries automatically.

**Add a screen**
1. Add a `Screen` subclass and a `when` branch in `AppRoot`.
2. Navigate to it with `Nav.push(...)`.
3. Use `Panel` / `GameDialog` / `GameButton` so it follows the theme.

**Add real rewarded ads**
1. Implement `RewardedAds` with a Families-certified SDK (child-directed settings).
2. Return it from `Ads.rewarded`.
3. Set `ADS_UNLOCK_ENABLED` to true for release, and update the privacy page and the Play Data safety form.

---

## 13. Platform behaviour (Google Play quality)

- `android:appCategory="game"`: on Android 17 tablets this keeps the landscape lock.
- Lifecycle: the game auto-pauses on Home, Recents or lock, and resumes into the pause menu.
- Audio focus is handled (see section 9).
- Controller: Start, Esc or P pauses the game. Gamepad support is declared as optional.
- Accessibility:
  - The system "Remove animations" setting turns on Reduce Motion.
  - Icon buttons have TalkBack labels.
  - Assist mode, one-thumb mode and movable/resizable controls are available.
  - The system font size is followed up to 115 %.
- Immersive mode with display-cutout insets, `keepScreenOn` during play, no wake locks, no permissions except `VIBRATE`.
- The full checklist, with what's done and what's left, is in `docs/POLISH_ROUND3.md` (section G). The Play listing text, store graphics and Console form answers are in `docs/store/`.

---

## 14. Gotchas

- **Determinism:** never use `kotlin.random` or the time of day inside the generator or validator; use the `Pcg32` you're given.
- **Interpolation:** anything new that moves needs `prev*` values updated at the start of each step, or it will jitter.
- **Premultiplied alpha:** pass colours through `Col.pack` or `Col.rgb`, never raw ARGB, or edges get dark halos.
- **One shader, one batch:** each texture switch flushes the batch. Group draws by atlas: realm art, then main art, then animals.
- **Dialogs are separate windows.** Effects that must appear above a dialog need to be drawn inside `GameDialog` (as `RewardFxLayer(inDialog = true)` is).
- **`Animals.kt` and the `assets/atlas/*` files are generated.** Edit the sources in `tools/artforge`, not the outputs.
- **3D layer:** after editing `godot/`, run `tools/godot/build_pck.sh` or the APK keeps the old export. New `class_name` scripts need a `--import` before `--check-only` can see them. Godot uses clockwise front faces: check new `MeshKit` primitives with `prim_test.tscn`.
- **Shared test phone:** if several projects share one device, take turns. Don't change global device settings (screen size, font scale) on a shared phone; use an emulator for that.

---

## 15. Other docs

- `docs/GODOT_3D_MASTER_SCRIPT.md`: the 3D/Godot upgrade script, market analysis, features F1–F10 and round status.
- `docs/GAME_MASTER_PLAN.md`: original design, Play policy research, milestone status and change history.
- `docs/POLISH_ROUND3.md`: the latest polish script and the Google Play quality checklist.
- `docs/store/LISTING.md`: store title and descriptions, graphics list, Console form answers.
- `app/src/main/assets/legal/`: in-game Privacy Policy and Terms.
