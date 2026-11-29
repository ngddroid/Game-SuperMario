# Lantern Leap, Round 4: Visual, Weapons and Polish Script

> Three scripts in one file, run in one continuous flow:
> - **A** Scenery upgrade.
> - **B** Character and skin upgrade.
> - **C** Shooting and weapons.
> - **D** App polish.
>
> The market analysis comes first (§0). Step status is in §5. Testing is done **only on the realme RMX5313** (`adb -s 10.180.0.2:5555`), with the keep-awake loop running.

---

## 0. Market analysis (Nov 2026)

### 0.1 What "premium" looks like in stylised 2.5D platformers

| Reference | What players praise | What we take from it |
|---|---|---|
| Ori, Hollow Knight, Trine | Strong depth planes, coloured haze, foreground framing | 5 to 6 depth planes, haze tinted per biome, dark foreground silhouettes |
| Leo's Fortune, Captain Toad | Diorama feel, ambient motion (petals, birds) | Ambient-life layer: butterflies, fireflies, birds, falling leaves |
| Dead Cells | Playfield always reads against the background | Value hierarchy: full contrast on the playfield, compressed background, darkest foreground |
| Astro Bot | ~70 different animal cameos, one unified style (shared LED eyes) | Shared "cuteness constants" (big head, big low eyes, small mouth) with per-family anatomy |
| Super Bear Adventure (mobile) | 3D animal platformer, outfit shop | We go further, with weapons and a showroom |

Constraints from the **Mali-G57 MP1** (Arm guidance):
- Per-pixel work and overdraw cost the most. Vertices are almost free.
- `discard` (alpha-tested cards) disables early-Z, so foliage stays **solid meshes**, not alpha cards.
- Blended layers are few and thin.
- The Godot Compatibility renderer has no decals and no volumetric fog, so those looks are faked with vertex colour and additive quads.

### 0.2 Why our animals looked like costumes (before this round)

- Every animal shared one skull, and face parts were glued onto it.
- Only the ears and tail changed between species.
- Everyone wore Rufi's scarf.
- The colour seam at the neck looked like a mascot head.

In a side-scroller the **profile** carries identity: snout length, ear position, back line and tail. *(Fixed this round. See B.)*

### 0.3 Shooting in family platformers

| Game | Model | Lesson |
|---|---|---|
| Cuphead | 6 weapons; each one trades range against damage against homing | Every weapon gets a clear trade-off and a one-line verb |
| Mega Man | Weapon energy per weapon, refilled by drops | An energy meter makes ammo part of exploring |
| Dan the Man | Realistic guns. Rated Teen (Violence) on Google Play | Realism raises the age rating, so stay toy-like |
| Splatoon 3 | Frequent shooter combat. Rated E10+ | Frequency matters too, so platforming stays the core |
| Super Mario Bros. Wonder | Cartoon power-ups. Rated E (Mild Fantasy Violence) | **Our target rating** |

**Policy:**
- Google Play Families allows cartoon fantasy action for ages 6 and up. The "5 and under" group excludes weapons, so we declare **6–8 and up**.
- Wording uses **zap, poof, bubble, freeze**. Never "kill" or "gun".
- Foes poof into sparkles. No pain sounds.

### 0.4 Decisions

1. Scenery: depth haze, smooth organic canopies, darker earth faces, foreground framing, ambient life, a far landmark. Everything stays cheap on the MP1.
2. Characters: per-family anatomy, shared cute constants, no scarves on animals, a full outfit for each skin.
3. Weapons:
   - 7 toy weapons with a shared **Glow meter**. The starter Spark Lantern is free and infinite.
   - Upgrades go to Lv 3.
   - A new FIRE button.
   - Shooting never changes jump physics. Hazards cannot be shot. Bosses take half damage from shots.
4. Polish: Weapons tab with stat bars, buy and upgrade feedback, HUD meter, results and controls editor updates, and a performance check.

---

## A. Scenery upgrade script (Godot)

Each line lists the change, then where it goes.

| # | Change | Where | Cost on the MP1 |
|---|---|---|---|
| A1 | **Two-colour depth haze.** Warm toward the sun, cool away from it. Desaturate with distance. | `toon.gdshaderinc`, `terrain.gdshader` | ~0 ALU |
| A2 | **Smooth canopies.** Background and prop trees use 3 to 5 overlapping ellipsoids (seg ≥ 12) instead of one faceted ball. Vertex AO (darker underneath), random hue (±4%) and value (±8%). | `backdrop._bg_tree`, `prop_art._round_tree` | Vertices only |
| A3 | **Earth face value hierarchy.** The cliff face darkens with depth below the lip, adds soft strata bands, fewer and bigger pebbles, and a shadow band under the grass lip. Crystal-realm veins are toned down to 40%. | `terrain.gdshader` | ~0 |
| A4 | **Grass lip fringe.** Small tufts hang over every top edge to break the hard ground line. | `TerrainMesher`/`props` scatter | Small |
| A5 | **Foreground framing.** Every 18–26 tiles, dark opaque leaves or rocks sit at the bottom screen edge (z +2.5). They never cover the path. | `props.gd` | Small, opaque |
| A6 | **Ambient life.** Butterflies by day, fireflies at night, petals or leaves or snow per realm, a bird flock on the far plane. One MultiMesh, animated in the vertex shader. | new `ambient.gd` + `ambient.gdshader` | 1 draw call |
| A7 | **Stars and sky.** Round soft stars instead of square pixels, and a sun glow sprite. | `sky.gdshader` | ~0 |
| A8 | **Far silhouettes.** A 2nd far tree-line strip in haze colour behind the hills (extra depth plane). | `backdrop.gd` | Merged mesh |

Guard rails:
- The playfield keeps full contrast.
- Background value range stays narrow.
- No alpha-tested foliage.
- The draw-call budget stays ≤ 80.

## B. Character and skin upgrade script

| # | Change | Status |
|---|---|---|
| B1 | `species.gd` defines 10 families plus per-species overrides covering snout, nose, eyes and pupils, ears, body, limbs, tail and neck. Cat, fox and croc have slit pupils; goat and sheep have bar pupils; the rest have round pupils. | Done |
| B2 | Painted fur patterns (stripes, tabby, zebra, spots, rosettes, cow, giraffe, saddle, panda…) and face masks (blaze, raccoon, panda, tiger, tear lines…). | Done |
| B3 | Head stripes are clean forehead bars (no blotches). | Done |
| B4 | Scarf only on Rufi. Animals wear their own fur. | Done |
| B5 | Smile is a shallow U on the chin (the old side-facing half-ring read as a "c"). | Done |
| B6 | Each skin gets a full outfit painted on a body shell, plus trims: Ninja gi with red belt, Pirate stripes and sash, Knight plate, Robo panels and light, Snowy sweater, Wizard star robe, Samurai red with gold belt, Night Hero suit and emblem, Golden King robe with ermine trim, Moon Shadow cloak. | Done |
| B7 | All 89 portraits re-rendered (store, results, pets, icon, splash), and `icon_mono` regenerated. | Done |

## C. Shooting and weapons script

### C1. Controls
- New **FIRE** button above JUMP, shown only when a weapon is equipped (always, because the Spark Lantern is free).
- `In.FIRE` (held) and `In.FIRE_PRESSED` (edge).
- Gamepad: X / Y / R1. Keyboard: K / L.
- The custom-layout editor gets a 5th handle. Old saves (8 floats) fall back to the default fire position.
- One-thumb mode: a two-finger tap fires.

### C2. Glow meter
- 10 pips. The Spark Lantern costs 0 pips; the others cost 1 to 4.
- Refills:
  - +1 pip from each foe poofed by stomp or shot (a firefly floats to Rufi);
  - +2 pips from each gem or crate;
  - 1 pip every 4 s regen after 1.5 s without firing.
- The meter is shown on the HUD under the hearts and as a ring around the FIRE button.

### C3. Roster
Damage is in "hits". Small foes have 1 hit; Golem and frozen foes have 2.

| # | Weapon | Verb | Shot | Rate | Range | Pips | Price | Lv2 / Lv3 |
|---|---|---|---|---|---|---|---|---|
| 1 | Spark Lantern | "Zaps foes with light!" | straight orb | 3/s | 7 | 0 | Free | 300 / 700 |
| 2 | Dandelion Puffer | "Puffs a fan of seeds!" | 3 × 22° fan | 1.6/s | 4.5 | 1 | 600 | 300 / 700 |
| 3 | Bubble Wand | "Traps foes in bubbles!" | slow bubble; the foe floats up and pops | 1.1/s | 5.5 | 1 | 900 | 450 / 900 |
| 4 | Boomerleaf | "Out and back, grabs coins!" | piercing leaf that returns and collects coins | 1 at a time | 5 out | 1 | 1,300 | 650 / 1,300 |
| 5 | Frost Puff | "Freezes foes into ice!" | frost ball; the foe becomes an ice block for 4 s that you can bounce on | 1.2/s | 6 | 2 | 1,800 | 900 / 1,800 |
| 6 | Firefly Swarm | "Fireflies seek out foes!" | 3 homing motes | 1/s | 8 seek | 2 | 2,400 | 1,200 / 2,400 |
| 7 | Storm Kite | "Chains between 3 foes!" | lightning kite that chains to 2 more foes | 0.6/s | 6, chain 4 | 3 | 60 gems | 30 / 60 gems |

Upgrades:
- **Lv2:** +25% fire rate and +1 projectile life.
- **Lv3:** one extra effect per weapon:
  - Spark: twin shot.
  - Puffer: 5 seeds.
  - Bubble: bigger bubble.
  - Leaf: 2 leaves.
  - Frost: freeze 6 s.
  - Swarm: 4 motes.
  - Kite: chains to 4.

### C4. Fairness rules
- At most 3 player shots alive.
- Range is limited by projectile life.
- Saws, spikes, falling rocks and pits **cannot** be shot.
- Spikeshell and Wisp (which cannot be stomped) **can** be shot. This gives weapons a clear purpose.
- Bosses:
  - each shot adds 0.5 to a chip counter, and every 1.0 chip = 1 boss HP;
  - shots during the boss's invulnerability go "ting";
  - stomping a boss still does the full 1 HP.
- Shooting never touches `PlayerSim`, so it can't change jump physics or hover.
- Hardcore mode allows weapons. Ghost replays record only movement.

### C5. Sim, renderer and UI
- **Kotlin sim:**
  - `Weapons.kt` holds the definitions, levels and fire logic;
  - new `Projectile` types 10 to 16;
  - Enemy gets `bubbled` and `frozen` timers;
  - new snapshot fields: glow, weapon id and charge.
- **Godot:**
  - projectile meshes for each type (orb, seed, bubble, leaf, frost ball, firefly, kite bolt);
  - muzzle puff;
  - the held weapon prop in Rufi's right hand is visible while firing (fire pose);
  - a bubble around trapped foes and an ice block around frozen foes.
- **Shop:**
  - a **Weapons** tab with a 3D portrait, verb, 4 stat bars (Power, Speed, Range, Glow), and Buy / Equip / Upgrade buttons;
  - the next level's improvements show as ghost pips.
- **Results:** a "Zaps" counter. **Missions:** "Zap 15 foes". **Achievements:** "Sharp Shooter" (100 zaps) and "Arsenal" (own all 7).

## D. App polish script

| # | Area | Polish |
|---|---|---|
| D1 | Shop | Weapons tab; stat bars animate when the selection changes; buying plays a coin-fly animation, a chime and a haptic tick; equipped/owned badges are consistent across tabs |
| D2 | HUD | Glow meter pips; weapon icon on the FIRE button; cooldown ring; the meter flashes red when you can't afford a shot |
| D3 | Controls | Layout editor handles 5 buttons, with a Reset button; first-run hint "Tap FIRE to zap foes" |
| D4 | Results | Zaps line; star fill and coin count-up already exist (verify timing) |
| D5 | Profile | Stats tab adds zaps and the favourite weapon |
| D6 | Performance | Frame time on High stays ≤ 16.6 ms with ambient life; draw calls ≤ 80; no per-frame allocations in the weapon code |
| D7 | Accessibility | FIRE button ≥ 48 dp, content descriptions on the new controls, stat bars readable in greyscale (numbers next to bars) |
| D8 | Copy | Toy wording everywhere (zap, poof, puff). No "kill", "gun" or "shoot enemy" |

---

## 5. Status

| Step | State | Notes |
|---|---|---|
| 0 Market analysis | Done | Research report folded into §0 |
| B1–B7 Characters and skins | Done | Portraits re-rendered into `drawable-nodpi` |
| A1 Two-tone haze and aerial desaturation | Done | `toon.gdshaderinc` and `haze_warm` set per realm in `mats.gd` |
| A2 Smooth clustered canopies with hue/value jitter | Done | `backdrop._canopy` and `_jitter`. Prop trees use 14×10 blobs. Candy lollipops are smooth with a swirl |
| A3 Earth-face value hierarchy | Done | Soil is darker and less saturated, with a contact shadow under each grass lip (`TerrainMesher`). Veins toned down (caves 0.32, grove 0.14, volcano 0.62). Clockwork has riveted plates |
| A4 Grass lip fringe | Already present | `grass_front` and `lip` props |
| A5 Foreground framing | Deferred | Close-up perspective makes framing props huge (they were removed in round 3 for this reason) |
| A6 Ambient life | Done | `ambient.gd` and `ambient_*.gdshader`: butterflies, fireflies, embers, dust motes, bird flocks; one draw call per layer |
| A7 Round soft twinkling stars | Done | `sky.gdshader` |
| A8 Far tree-line depth plane | Done | `backdrop._tree_line`. Pits get a deeper, darker valley floor |
| Home and map vistas re-rendered | Done | All 10 `scene_*.webp` files |
| C1 FIRE button | Done | `In.FIRE` and `FIRE_PRESSED`; touch, one-thumb (top right), gamepad Y/R1/R2, keys K/L; 5-handle layout editor (old 4-button layouts still load) |
| C2 Glow meter | Done | 10 pips. +1 per poofed foe; regen 1 per 4 s after 1.5 s idle. Shown on the HUD and as a ring on FIRE; flashes red when empty |
| C3 Seven zappers with Lv1–3 | Done | `data/Weapons.kt` |
| C4 Fairness rules | Done | Hazards can't be shot; bosses take half damage (chip); shooting never touches `PlayerSim`; at most 6 shots alive and 1–2 leaves |
| C5 Sim, renderer and UI | Done | Projectiles 10–16; bubble and freeze states; held prop; shot visuals; Zappers shop tab with 3D icons, stat pips and upgrades |
| D1 Shop | Done | Wide two-column cards that fit a landscape phone; deeper bar colour for pale zappers |
| D2 HUD | Done | Glow meter pill and FIRE ring |
| D3 First-run hint | Done | Toast until 3 zaps |
| D4 Results | Done | "N zapped" on the stats line |
| D5 Profile | Done | "Foes zapped" stat. Missions add "Zap 15 foes"; new trophies Sparkle Maker, Lantern Storm and Zapper Collector |
| D6 Performance (realme, High) | Done | 60 fps, 51 draw calls, 122k triangles, bridge 1.1 ms |
| D8 Copy | Done | zap / poof / puff only |
| Device test (realme) | Done | Level 2 on High: FIRE, spark shots, held lantern and Glow ring OK. Zappers shop tab fits and works. No crashes. Not run on the phone: a real purchase, since the phone looked in use and its save holds real coins (purchase code mirrors the other shop tabs) |
| Unit tests | Pass | Full suite, including the 10,000-level validation |

Sources (research summary):
- Frozenbyte Level Art: Composition
- 80.lv stylised environments
- Unity "Atmospheric environments on a budget"
- Arm Mali hidden-surface removal and SIGGRAPH 2015 notes
- Godot renderer and 3D optimisation docs
- PlayStation Blog on Astro Bot
- Banks et al. 2015 (pupil shapes)
- Cuphead and Mega Man weapon wikis
- critpoints "ammo vs cooldowns"
- Google Play Families policy and target-audience help
- ESRB entries for Splatoon 3 and Super Mario Bros. Wonder

---

## Round 4b: Secret rooms and blasters (follow-up feedback)

**Feedback received:**
1. "Every coin room behind the purple portal is the same."
2. "Gun option not working properly, only the lantern, it must look like a real gun, more options in the shop, more power earned on big stages."

### Secret coin rooms (done)
- `LevelGenerator.buildBonusRoom` now has **10 layouts**, rotated as `(n*7 + n/10) % 10` so neighbouring levels never repeat:
  0. Lantern Vault
  1. Coin Pyramid
  2. Cloud Ladder
  3. Spring Fountain
  4. Coin Heart
  5. Coin Star
  6. Coin Diamond
  7. Rolling Hills
  8. Lantern Lift
  9. Twin Pillars
- Each layout has its own coin picture and a gem spot checked against the ~4.3-tile jump.
- Rooms use a separate random stream, so main levels and their validation are unchanged.
- The 3D view dresses every room as a treasure vault (`bonus_room.gd`):
  - violet brick back wall, gold trims and framing columns;
  - hanging lanterns and coin piles;
  - one centrepiece per layout: vault door, pyramid, rainbow, fountain, heart, star, crystal, sunrise, treasure chest or temple.

### Blasters (done)
- **What was wrong:**
  - Only the free lantern was usable early.
  - The props were wands, not guns.
  - Every foe died in one hit, so power never mattered.
  - There was no aiming, so shots missed foes above or below.
  - The prop only appeared while firing.
- **New roster:** 10 toy sci-fi blasters with real gun silhouettes (grip, body, barrel, energy cell). Each unlocks at a stage:

  | Blaster | Unlocks at stage |
  |---|---|
  | Pop Pistol | 1 (free) |
  | Twin Blasters | 6 |
  | Scatter Blaster | 12 |
  | Rapid Repeater | 20 |
  | Bubble Bazooka | 30 |
  | Frost Ray | 45 |
  | Disc Launcher | 60 |
  | Seeker Rockets | 80 |
  | Thunder Rifle | 110 |
  | Nova Cannon | 150 (gems) |

- **Power from big stages:**
  - Boss stages give 2 Power Cores, every 10th stage gives 1, and hardcore clears give 2.
  - Lv2 and Lv3 cost coins; Lv4 and Lv5 cost Power Cores (+45% and +90% damage).
- **Foe toughness:** from stage 15, foes need more blaster hits (up to ×3.2 by stage 235). Stomps still defeat them in one hit as before.
- **Feel:**
  - Gentle auto-aim (up to 28°).
  - The gun is always in Rufi's front paw; while firing the arm holds it out, tilted with the aim, with recoil and a muzzle flash.
  - The FIRE button shows a crosshair.
- Foes still poof into sparkles (no gore), which keeps the cartoon-action rating band.
- **Not verified yet:** on-device test. Waiting for the user's go-ahead on which device to use.

### Round 4c: Follow-up fixes (device: Samsung A07)
- **"Gun stops working" bug, fixed:**
  - Cause: the dying timer (`Player.deadAnim`) was never reset on respawn, and `updateFire` refused to fire while it was above 0. So after the first lost life the blaster never fired again.
  - Respawn now resets the timer and gives a ready blaster (no cooldown, Glow at least half full).
  - `BlasterTest` covers all 10 blasters at Lv1 and Lv5: 10 s of firing, lose a life, then fire again.
- **Toughness retuned:** ×1 up to stage 30, about ×1.65 at stage 160, capped at ×2.2. Golem base is 2.5. A test caps any foe at ≤6.5 Pop Pistol hits.
- **Hit feedback:** foes show a small health bar after their first blaster hit, plus a flash, a nudge and sparkles.
- **Foe models (`foe_kit.gd`):**
  - Proper villain eyes (iris, pupil, shine, angry lid, 1.35× size) on every enemy and boss.
  - Painted shells and fur.
  - Ladybug with crisp spots and knee-bent legs.
  - Spiral-shell snail.
  - Spotted frog with webbed feet.
  - Fanged bat.
  - Toothy pod plant.
  - Masked penguin with scarf.
  - Glossy bomb.
  - Boar with a fur gradient, snout nostrils, mane and pink ears.
  - Horned blue-faced yeti.
  - Frilled, dotted Jelly Queen.
  - Crab with eyes on stalks.
  - Mustached Captain Clawde.
  - Feathered owl.
  - Foes and bosses turn ~35–40° toward the camera so faces read.
- **UI fixes:**
  - Onboarding demo arrows match the in-game buttons; onboarding text mentions blasters.
  - Blasters tab has its own gun icon, and the Store opens on it.
  - Settings sliders are game-styled (round thumb, rounded track).
  - Pause tips rotate, including blaster and Power Core tips.
- **Verified on the Samsung:**
  - onboarding, daily reward, home, map, profile, settings, pause menu;
  - buying a blaster, upgrading Lv1→Lv5 (coins, then cores);
  - firing and poofing a stage-161 golem.
  All 35 unit tests pass.
