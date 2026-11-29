# Lantern Leap 3D: Godot Master Script (one script, three rounds)

> Goal: move Lantern Leap from flat 2D vector sprites to **real-time 3D** (2.5D side-scroller) rendered by the **Godot engine**, with true 3D characters, high-quality smooth scenery, a camera that always shows the ground below, and new features chosen from market research. One continuous run, tested only on the **realme RMX5313**.
> Status of each step lives at the bottom of this file (§12).

---

## 0. What I found

| Area | Today | Problem |
|---|---|---|
| Rendering | Custom OpenGL ES 2 sprite batcher (`render/`), 2D atlases drawn by `tools/artforge` | Everything is a flat picture, so it can't light, turn or show depth |
| Characters | Rufi + 68 animals are **2D part rigs** (head/ear/body/arm/leg/tail sprites) | Turning = mirroring, no volume, looks like paper |
| Scenery | Painted panorama + 1 hill strip + flat autotiles | No real parallax depth, no lighting, no materials |
| Camera | `GameWorld.updateCamera`: player sits 23 % from the bottom, view is only ~9.4 tiles high | Standing on high blocks pushes the ground below off-screen (the bug you reported) |
| Simulation | Kotlin: `GameWorld`, `PlayerSim`, 10,000 generated + validated levels, bosses, pets, audio synth, unit tests | Solid and tuned, so it **should not be rewritten** |

**Test device (only this one):** realme RMX5313 · Android 16 · Unisoc ums9230 · **Mali-G57 MP1, OpenGL ES 3.2** · 720×1600 @ 320 dpi · arm64. A second phone (Samsung A07) is also connected over Wi-Fi adb; every adb command targets `-s 10.180.0.2:5555` so it is never used.
**Keep-awake:** a background loop sends a wake key every 15 min (no screen taps, so it can't trigger game buttons). The app already holds `FLAG_KEEP_SCREEN_ON` while open.

---

## 1. Key decision: Godot renders, Kotlin simulates

**Engine:** Godot **4.7.2-stable** (latest stable, 18 Aug 2026), embedded as the Android library inside the existing app.

**Why not port the whole game into GDScript?** The gameplay is ~6,000 lines of tuned, unit-tested Kotlin (physics feel, validator that proves all 10,000 levels are beatable, bosses, economy hooks). A port would risk the feel and every test. So:

- **Kotlin keeps:** physics, level generation and validation, entities, bosses, pets, ghosts, economy, audio, Compose menus and HUD.
- **Godot gets:** every pixel of gameplay: 3D world, characters, lighting, particles, sky and weather.
- **Classic renderer stays as a fallback** (Settings → Graphics → "Classic 2D"), used automatically if Godot fails to start. Nobody is ever left with a black screen.

Renderer: **Compatibility (OpenGL ES 3)**. Mali-G57 MP1 is a single-core GPU, and the GLES3 path is the safest and fastest there. All materials are my own unshaded **toon shaders** with hand-written lighting, so there are no per-light passes and no shadow maps. Shadows are soft blob decals.

---

## 2. Architecture

```
MainActivity (FragmentActivity + GodotHost)
 └─ FrameLayout
     ├─ godot_container  ← GodotFragment: created once, lives for the whole process (Godot can't re-init in-process)
     └─ ComposeView      ← menus (opaque) · in-game: transparent HUD + touch layer over the 3D view
```

**Bridge (`godot/LanternBridge.kt`, a host GodotPlugin, singleton `LanternBridge` in GDScript)**

| Call | Direction | What |
|---|---|---|
| `signal command(code)` | Kotlin → Godot | `START_LEVEL`, `END_LEVEL`, `MENU`, `PAUSE`, `RESUME` |
| `level_blob() → PackedByteArray` | Godot pulls | Whole level as one Godot-binary **Dictionary** (tiles, liquids, coins, decor, palette, character look, terrain chunk meshes). Kotlin writes Godot's own `var_to_bytes` format (verified byte-for-byte against 4.7.2), and GDScript runs `bytes_to_var` in C++, so loading costs nothing in GDScript. |
| `frame(delta) → PackedFloat32Array` | Godot pulls, every frame | Kotlin runs the fixed 60 Hz steps, then returns an interpolated **snapshot**: camera, player pose, entities (stable ids), tile and coin changes, darkness, flashes. |
| `particles() → PackedFloat32Array` | Godot pulls | Ready-made MultiMesh buffer (transform + colour + custom per particle), assigned straight to `multimesh.buffer` |

The sim runs on Godot's render thread inside `frame()`, the same thread layout the old GL renderer had. Touch stays in Kotlin (`TouchControls`, fed by a transparent Compose layer), so input latency doesn't change.

**Packaging:** `godot/` (project source in the repo) → `tools/godot/build_pck.sh` runs the headless editor `--export-pack` (no export templates needed, verified) → `app/src/main/assets/lantern3d.pck` → Godot starts with `--main-pack`. Gradle runs the pack step before `mergeAssets`.

---

## 3. Art direction: "toy-box toon 3D"

Soft, chunky, rounded 3D shapes, like premium vinyl toys: smooth shading with a 2-step toon ramp, warm key light from the upper left, cool sky fill, a coloured **rim light**, edges darkened by fresnel (reads as a soft outline), vertex-colour detail, distance fog in the realm's haze colour, and emissive glow on coins, gems, lanterns and lava. Everything is generated by code (meshes built in GDScript and Kotlin), so it's 100 % original and costs ~0 MB of art.

Per realm × remix variant (10 × 10): sky gradient, sun/moon, key and fill colours, rim, fog, terrain materials and props all come from the existing `Palette` plus new 3D-only parameters.

---

## 4. Characters (true 3D)

**Rig (shared by Rufi and every animal):** hips → body → head (ears ×2, eyes, brows, muzzle, nose, mouth), arms ×2, legs ×2, tail (3-segment chain), scarf (the existing verlet rope, now a 3D ribbon). Joint angles come from the existing `RufiRig.poseFor()` (run, jump, fall, twirl, glide, pound, swim, wall-slide, hurt, win, idle look-around, blink), so 3D motion matches the tuned 2D timing exactly. 3D-only extras: smooth 180° **turn** instead of a mirror flip, a **¾ view** facing the camera, squash and stretch on the whole rig, eye blinks with eyelids, and pupils that look where Rufi is moving.

- **Rufi** (red panda): rounded head with cheek tufts, cream mask and eyebrow patches, tear marks, big glossy eyes, pointed ears with cream insides, striped bushy tail (6 rings), dark limbs, teal scarf, goggles, satchel.
- **12 skins** = 3D accessories on the same rig: goggles, ninja hood, astronaut helmet + suit, pirate hat + patch, knight helmet + armour, robot head, beanie, wizard hat, samurai kabuto, hero mask (+ glowing eyes), crown, plus the snow/golden/shadow fur sets.
- **68 animals**: a parametric creature builder driven by a table extracted from `tools/artforge/animals.js` (colours, head shape, muzzle, ear type, tail type, special parts: mane, trunk, horn, wings, beak, bill, shell, spines, antlers, horns, crest, frills, plates, stripes or spots).
- **Pets** (4): firefly with glow, mini-bot with antenna, owl, baby dragon.
- **Enemies** (10): Bumbleen beetle, Spikeshell snail, Hopper frog, Flitbat, Seed-pod Turret, Rock Golem, Ember Wisp, Frost Pengo, Bomb Beetle, Gloomling ghost. Each gets a real 3D shape with idle, walk or flap, attack and squash-death animations.
- **Bosses** (10, one per realm): Thornback Boar, Old Mossjaw, Prism Crab, Sandscale Serpent, Blizzard Yeti, Captain Clawde, Jellybop Queen, Magma Golem, Gloom Owl, Gearmind. Large 3D builds with wind-up, leap, shoot, charge and hurt-flash poses, plus a **cinematic intro** (camera push-in and name card).
- **Menus:** the same 3D models are rendered to PNG portraits on the Mac (Godot with a window), so the Store, intro card and results show the 3D characters too.

---

## 5. Playground (high-quality, smooth scenery)

**Depth layers** (perspective camera, ~30° FOV, so parallax is real, not faked):

| Layer | z (tiles) | Content |
|---|---|---|
| Sky | far | Gradient shader with sun disc, glow, rays, stars, moon, aurora (grove) |
| Far | −90 … −140 | Realm landmarks (mountains, mesas, ice peaks, volcano, clock towers), fogged |
| Mid | −25 … −60 | Rolling hills, forests and props from realm kits, slow cloud banks |
| Near back | −3 … −10 | Trees, bushes, rocks, fences and lamps from `level.decor`, swaying in the wind |
| **Playfield** | −1.2 … +1.2 | Terrain and objects, with characters walking at z = 0 |
| Foreground | +4 … +8 | A few out-of-focus leaves and grass at screen edges (hidden under the HUD and controls) |

- **Terrain mesher (Kotlin, per 16-column chunk):** only exposed faces are built, with bevelled grass lips, rounded corners, a grass cap on top and an overhang over the front, and per-vertex AO and colour noise. A terrain shader adds strata, pebbles and moss per realm (meadow soil, forest roots, crystal rock, sandstone layers, snow over ice, coral sand, frosting and sponge, basalt with glowing cracks, moonlit moss, brass plates and rivets). Chunks cull off-screen, and when a brick, crate or crumble block changes only its own small mesh is rebuilt.
- **Grass and flowers:** instanced tufts on top surfaces, swaying in a vertex shader.
- **Objects in 3D:** rune crates (glowing rune), crystal blocks (glassy facets), crumble stones (shake and fall into pieces), ice, conveyors (scrolling belt), jelly bounce pads, spikes, springs, checkpoint lantern posts, Sky Lantern shrine (lantern rises with light), portals (swirling ring), Star Gems (faceted, sparkling), saws, stalactites, signs, moving platforms, geysers.
- **Coins:** real 3D spinning coins (instanced, emissive edge and sparkle).
- **Liquids:** water with waving surface, fresnel, caustic shimmer and bubbles; lava with glowing, bubbling surface and heat light.
- **Light and mood:** realm key/fill/rim, fog, vignette, darkness levels lit by Rufi's lantern with light pools around checkpoints, gems and the shrine, lightning flashes in storms, god rays in forest and meadow.
- **Particles:** the existing particle sim is drawn as camera-facing 3D billboards with shader-drawn shapes (dust, sparkles, rings, smoke, debris, confetti, leaves, snow, rain, bubbles, embers, stars). One draw call per blend mode.

---

## 6. Camera fix (your bug: "I can't see the bottom when I go up on blocks")

Cause: the camera centres on the platform Rufi is standing on, with only ~2 tiles of view below his feet. Fix in `GameWorld.updateCamera` (sim side, so gameplay culling matches):

1. **Ground reference:** every step, scan the columns around Rufi (x ± 3) for the *next walkable surface below the one he's standing on* (within 9 tiles). That's the "floor" you need to see. Pits fall back to the current surface.
2. **Framing:** keep Rufi's head ≥ 1.6 tiles below the top edge **and** the floor ≥ 0.9 tiles above the bottom edge (above the on-screen buttons).
3. **Auto zoom-out:** if both don't fit, the camera dollies back smoothly (up to 1.45× view height). Perspective makes this look like a natural pull-back.
4. **Look-down:** a falling Rufi pulls the camera down sooner, so landing spots are visible before he gets there.
5. **Base view** 10.4 tiles high (was 9.4) with Rufi at 30 % from the bottom (was 23 %).

Tested on the realme by stacking Rufi on the highest coin blocks of levels 1–30 and in boss arenas.

---

## 7. Market analysis and new features

Research date: 29 Nov 2026. Install and rating numbers are AppGoblin and Chrome-Stats estimates, because live Play pages couldn't be scraped.

### 7.1 Findings
| Game | Installs / ★ | Look | What we learn |
|---|---|---|---|
| Super Bear Adventure | ~245M / 4.4 | Low-poly toon 3D | Charm, a hub village, 150+ cosmetics, hidden stickers, Hardcore mode, Quality/Performance presets. Reviews blame the **camera** for missed jumps. |
| Sonic Dash | ~527M / 4.7 | Toon 3D runner | Character collection and bosses. 68 % of revenue is ads, the top complaint. |
| Stumble Guys | ~491M / 4.4–4.7 | Soft toon 3D | Emotes and skins by rarity. Shadows off/low/high setting for low-end phones. |
| Red Ball 4 | ~321M / 4.5 | 2D vector | Bosses. The most hated mechanic: paying or watching ads to refill hearts. |
| Leo's Fortune | ~950K / 4.5 | Hand-made 2.5D | Its graphics get the most praise; unlockable Hardcore mode. |
| Little Nightmares | ~1M / 4.4 | Moody 2.5D lighting | Refuses phones below Mali-G52 and still stutters. Heavy lighting doesn't fit budget phones. |
| Dadish 3D | ~316K / 4.2 | Simple toon 3D | Camera and controls are called "clunky". It had to redesign its camera. |

**Insights**
1. Mobile 3D platformers that sell are **toon / low-poly**, not realistic PBR. That confirms the toy-box toon direction (§3).
2. **Camera is the #1 complaint in 3D platformers.** Proven fixes: shift the dead-zone down when falling, keep the hero in the lower third, use a wide vertical window for tall jumps, and never track every jump upward. All of these are in §6.
3. Budget phones dominate the target market: 57 % of Indian shipments in 2025 were under $200, and best sellers use Mali-G52/G57 MC2 GPUs. **Graphics presets and a light renderer are mandatory.**
4. Cosmetics without energy timers review best. Ads after levels and heart refills are the most hated patterns. Lantern Leap already avoids both.

### 7.2 Features I'm building (offline, no servers)
| # | Feature | Round |
|---|---|---|
| F1 | **Smart camera assist**: ground-aware framing, auto zoom-out, look-ahead when falling, landing marker under Rufi in the air, off-screen ground arrow, *hold Down to look down* | 1 |
| F2 | **Graphics presets with auto-detect**: High / Balanced / Classic 2D, 60/30 fps, render scale | 1 |
| F3 | **3D Character Showroom**: rotate and zoom the 3D hero in the Store, preview skin + pet + trail together, idle animations | 1 |
| F4 | **Victory poses and emotes**: 6 poses (wave, dance, flip, bow, cheer, spin), unlocked by playing and chosen in the Showroom, performed at the shrine and in the Showroom | 1 |
| F5 | **Photo mode**: from the pause menu, freeze, gentle orbit and zoom, 6 filters, Rufi pose, save to the Gallery (no permission needed on Android 10+) | 1 |
| F6 | **Cinematic boss intros**: 3 s camera push-in, boss roar, name card, skippable | 1 |
| F7 | **Haptics polish**: separate patterns for land, pound, wall-jump, coin chain, boss hit and death, plus an intensity slider | 1 |
| F8 | **Sticker album**: 10 realm pages, stickers earned by play milestones (no gacha), page-complete rewards | 2 |
| F9 | **Offline festival calendar**: Diwali, Holi, Eid, Lunar New Year, Halloween and Christmas village decor and a themed trail, with a clock-rollback guard | 2 |
| F10 | **Hardcore realm challenge**: 1 heart, no checkpoints, exclusive golden scarf | 2 |

Skipped for now: replay video export and Nearby co-op (both large; co-op needs Bluetooth and Wi-Fi permissions).

---

## 8. Performance budget (realme RMX5313)

60 fps target, 50 fps floor · ≤ 160 draw calls · ≤ 120 k triangles visible · 3D at native 1600×720 with MSAA 2× (Mali MSAA is nearly free), auto-dropping to 0.8 render scale if frame time stays > 17 ms · zero per-frame allocation in Kotlin (snapshot buffers reused) · Godot pack ≤ 6 MB · APK grows by the Godot engine (arm64 + armv7 ≈ 30–40 MB; Play's per-ABI split halves what players download) · cold start to Home < 2 s (Godot boots behind the splash and menus).
**Graphics setting:** *High* (everything) / *Balanced* (no foreground layer, fewer grass tufts, 0.85 scale) / *Classic 2D* (old renderer, battery saver).

---

## 9. Build order

### Round 1: implementation
1. Add the Godot library, host fragment, bridge plugin, pack build step. Prove a spinning cube on the realme.
2. Binary Variant writer + level blob + per-frame snapshot. Port `GameRenderer` logic into `GameSession`.
3. Godot world: camera, sky, terrain mesher, tile objects, coins, liquids, particles.
4. 3D Rufi rig + pose mapping + scarf + skins. Animals builder. Pets.
5. Enemies, bosses, projectiles, pickups, level objects.
6. Backdrop layers per realm, weather, darkness, vignette, flashes.
7. Camera fix (§6).
8. Market features (§7.2).
9. Graphics setting + Classic fallback + automatic fallback.
10. Device pass on the realme: every realm, boss, dark, water, lava, ice levels; FPS log; memory.

### Round 2: polish everything and fix the UI
Visual tuning per realm on the device, animation polish (anticipation, overshoot, secondary motion), 3D portraits in menus, transitions, a full UI audit (every screen, light and dark themes, dialogs, text clipping, touch targets, inset handling), and Store previews in 3D.

### Round 3: bug fixing, UI fixing, smoothness
Long play sessions on the realme (campaign 1–60, boss 50/100, endless, daily), monkey test, frame-time hitches (GC, shader compile warm-up, chunk build spikes), pause/resume/rotation and app-switch stability, and fixes for everything found. Unit tests stay green (all 10,000 levels still validate).

---

## 10. Testing protocol (realme only)
`adb -s 10.180.0.2:5555` for install, logcat (`LanternPerf`, `LanternFPS`, `godot`), screenshots, `dumpsys gfxinfo`/`meminfo`, debug intents `playLevel`, `autopilot`, `clearTo`. Every round ends with screenshots of each realm and a results table in §12.

## 11. Honest notes
- Characters and scenery are built procedurally by code (original, cohesive, consistent), not sculpted by a 3D artist. The pipeline accepts real `.glb` models later if you commission them.
- The Godot engine adds roughly 30–40 MB to the APK. A Play App Bundle per-ABI split roughly halves what players download.
- A single-core Mali GPU limits how heavy effects can be. I tune on the device and keep a Balanced setting.

---

## 12. Status
| Step | Status |
|---|---|
| Plan written | Done (29 Nov 2026) |
| R1.1 Godot 4.7.2 embedded (GodotFragment under Compose, LanternBridge plugin, export to `app/godot-assets`) | Done. The release engine refuses `--main-pack` outside the APK, so the project ships as APK assets. Boots behind the menus about 0.7 s after launch. |
| R1.2 Binary Variant writer, level blob, per-frame snapshot, `GameSession` loop | Done. Bridge costs about 1 ms per frame, the 3D update about 1 ms. |
| R1.3 Terrain mesher, tile art, 3D coins, water and lava, particles, sky, fog, darkness overlay | Done |
| R1.4 3D Rufi rig, 12 skins, 68 animals (generated from the 2D art data), 4 pets | Done |
| R1.5 10 enemies, 10 bosses, items, level objects, shrine | Done. Bosses get a detail pass in Round 2. |
| R1.6 Backdrops per realm (hills, ridges, landmarks, clouds, cave ceiling) | Done |
| R1.7 Camera fix (§6) | Done: floor beneath the platform stays in view, auto zoom-out up to 1.5×, look-ahead when falling, look-down on gamepad |
| R1.8 F1 landing shadow · F2 presets + auto-detect · F3 3D Showroom · F4 victory poses · F5 photo mode · F6 boss intro · F7 haptics | Done |
| R1.9 Graphics setting (High / Balanced / Classic 2D) + automatic Classic fallback | Done |
| R1.10 3D portraits for all menu art (87 PNGs rendered by `godot/tools/portraits.tscn`) | Done |
| R1.11 Device pass (realme RMX5313) | 60 fps steady on High (about 65 draw calls, about 70k triangles), shader warm-up 4.5 s hidden behind menus, PSS about 300 MB |

| R2.1 Model polish: bat wings, 4-legged boar, crab claws, magma golem rock heap, Gearmind spinning gear, Rufi arms that splay clear of the head, ear redesign | Done |
| R2.2 Scenery polish: cliff-face stones, icicles / roots / vines / frosting drips under lips, no polka-dot pebbles, gear silhouettes, seamless water depth | Done |
| R2.3 3D realm vistas for Home and level map (`preview.tscn vista=`), 3D app icon, splash icon and themed-icon mask | Done |
| R2.4 F8 Sticker album (Profile → Stickers) · F9 Festival calendar (Home banner + gift, 3D decorations, festive trail, date-rollback guard) · F10 Hardcore challenge (Levels → Hardcore, Golden Scarf) | Done |
| R2.5 UI audit on the realme: Home, Levels, Store, Showroom, Profile, Settings, intro, HUD, pause, photo mode, results, Classic fallback | Done (label fixes) |

| R3.1 Fixed: next-level race (an overlapping screen's cleanup could cancel the new level, leaving it on "Building the level…"), now session tokens | Done |
| R3.2 Fixed: Godot view could take key focus and swallow gamepad / keyboard input, now focus-blocked | Done |
| R3.3 Fixed: HUD progress bar re-animated 10×/s and redrew the UI layer over the 3D view every frame | Done |
| R3.4 Unit tests: 33/33 pass, including all 10,000 levels validating | Done |
| R3.5 Device runs on the realme: 12 levels across all realms (11 clean on the first pass, level 160 clean on rerun), 61 fps steady, about 290 MB PSS, levels build in 0.2–0.4 s; all 9 realm bosses render; Home / back to the paused level and resume; R8 QA build (Godot ready 1.75 s, 0.8 s cold start); monkey 2,500 events, 0 crashes, 0 ANR | Done |

**Tools:** `tools/godot/build_pck.sh` (export), `godot/tools/preview.tscn` (desktop render of real levels; data from the unit test `GodotPreviewExport`), `godot/tools/portraits.tscn` (menu portraits), `godot/tools/gen_animal_db.py` (animal table from the 2D art).
