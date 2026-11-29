class_name Proto
## Snapshot layout shared with Kotlin (app/.../godot/GameSession.kt). Keep both in sync.

const PROTOCOL := 1
const CMD_START := 1
const CMD_END := 2
const CMD_PAUSE := 3
const CMD_RESUME := 4
const CMD_PHOTO := 5
const CMD_PHOTO_END := 6
const CMD_SHOWROOM := 7
const CMD_SHOWROOM_END := 8

const H_PROTO := 0
const H_STATE := 1
const H_CAMX := 2
const H_CAMY := 3
const H_VIEWH := 4
const H_SHAKEX := 5
const H_SHAKEY := 6
const H_TIME := 7
const H_HURT := 8
const H_LANTERN := 9
const H_GOALOPEN := 10
const H_DARK := 11
const H_LIGHTX := 12
const H_LIGHTY := 13
const H_COMET := 14
const H_BONUS := 15
const H_BOSSDEF := 16
const H_WIND := 17
const H_NENT := 18
const H_NEVT := 19
const H_NBUMP := 20
const H_LANDY := 21
const H_PAUSED := 22
const H_ASPECT := 23
const H_NPA := 24
const H_NPB := 25
const H_BOSSINTRO := 26
const H_ZOOM := 27
const H_FLOOR := 29
const H_REDUCE := 30
const H_WEAPON := 31
const H_FIREANIM := 32
const H_GLOW := 33
const H_AIM := 34

const PLAYER := 40
const PET := 96
const GHOST := 104
const ENT0 := 112
const ENT_STRIDE := 10
const EVT_STRIDE := 3
const BUMP_STRIDE := 3
const MAX_ENT := 220
const MAX_EVT := 256
const MAX_BUMP := 64
const EVT0 := ENT0 + MAX_ENT * ENT_STRIDE
const BUMP0 := EVT0 + MAX_EVT * EVT_STRIDE

const K_ENEMY := 100
const K_BOSS := 200
const K_PICKUP := 300
const K_PROJ := 400
const K_MOVER := 500
const K_SPRING := 510
const K_GEYSER := 520
const K_SAW := 530
const K_ROCK := 540
const K_CHECKPOINT := 550
const K_GEM := 560
const K_PORTAL := 570
const K_SIGN := 580
const K_FLYCOIN := 590
const EV_TILE := 1
const EV_COIN := 2

const PCAP := 640

# world states
const PLAYING := 0
const DYING := 1
const WON := 2
const OVER := 3

# tile ids (app/.../level/Tiles.kt)
const T_EMPTY := 0
const T_GROUND := 1
const T_STONE := 2
const T_BRICK := 3
const T_CRATE := 4
const T_CRATE_USED := 5
const T_ONEWAY := 6
const T_SPIKE := 7
const T_CRUMBLE := 8
const T_ICE := 9
const T_CONV_L := 10
const T_CONV_R := 11
const T_BOUNCE := 12
const T_SPIKE_DOWN := 13

const REALMS := ["meadow", "forest", "caves", "desert", "frost", "lagoon", "candy", "volcano", "grove", "clockwork"]
