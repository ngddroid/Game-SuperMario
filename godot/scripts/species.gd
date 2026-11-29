class_name Species
## Species anatomy for every playable character (Rufi + 68 animals). Each animal family has its own skull, snout,
## eyes, ears, body build and limb proportions; each species then overrides what makes it itself, and its fur is
## painted onto the mesh (stripes, spots, rosettes, patches, masks, socks). This is what stops the roster from
## looking like one character wearing 68 costumes.

const FAMILY := {
	"canine": {"cr": Vector3(0.265, 0.245, 0.25), "snout": "canine", "snout_len": 0.19, "snout_w": 0.105, "snout_h": 0.095, "nose": "oval", "eye": "cartoon", "eye_size": 0.95, "eye_spread": 0.4, "eye_y": 0.12, "eye_yaw": 0.55, "iris": Color("#5A3418"), "ear": "pointy", "ear_scale": 1.0, "ear_pos": "top", "cheeks": 2, "body": "slim", "body_r": Vector3(0.18, 0.2, 0.17), "belly": "front", "arm_len": 0.23, "arm_r": 0.052, "leg_len": 0.18, "leg_r": 0.06, "tail": "plume", "tail_scale": 1.0, "whiskers": false},
	"feline": {"cr": Vector3(0.29, 0.255, 0.28), "snout": "feline", "snout_len": 0.08, "snout_w": 0.12, "snout_h": 0.08, "nose": "tri", "eye": "almond", "eye_size": 1.08, "eye_spread": 0.42, "eye_y": 0.1, "eye_yaw": 0.5, "iris": Color("#8CCB3A"), "pupil": "slit", "ear": "cat", "ear_scale": 1.0, "ear_pos": "top", "cheeks": 2, "body": "slim", "body_r": Vector3(0.18, 0.19, 0.17), "belly": "front", "arm_len": 0.22, "arm_r": 0.05, "leg_len": 0.18, "leg_r": 0.058, "tail": "long", "tail_scale": 1.0, "whiskers": true},
	"ursine": {"cr": Vector3(0.31, 0.28, 0.3), "snout": "ursine", "snout_len": 0.1, "snout_w": 0.14, "snout_h": 0.1, "nose": "big", "eye": "bead", "eye_size": 0.85, "eye_spread": 0.4, "eye_y": 0.14, "eye_yaw": 0.5, "iris": Color("#2A1A12"), "ear": "round", "ear_scale": 1.0, "ear_pos": "top", "cheeks": 0, "body": "barrel", "body_r": Vector3(0.235, 0.22, 0.22), "belly": "front", "arm_len": 0.22, "arm_r": 0.068, "leg_len": 0.16, "leg_r": 0.075, "tail": "stub", "tail_scale": 1.0, "whiskers": false},
	"rodent": {"cr": Vector3(0.29, 0.28, 0.29), "snout": "rodent", "snout_len": 0.06, "snout_w": 0.1, "snout_h": 0.08, "nose": "small", "eye": "cartoon", "eye_size": 1.15, "eye_spread": 0.42, "eye_y": 0.14, "eye_yaw": 0.55, "iris": Color("#1E120C"), "ear": "round", "ear_scale": 1.0, "ear_pos": "top", "cheeks": 0, "body": "bean", "body_r": Vector3(0.19, 0.19, 0.18), "belly": "front", "arm_len": 0.18, "arm_r": 0.045, "leg_len": 0.14, "leg_r": 0.055, "tail": "long", "tail_scale": 1.0, "whiskers": true},
	"hoofed": {"cr": Vector3(0.24, 0.25, 0.235), "snout": "hoof", "snout_len": 0.2, "snout_w": 0.15, "snout_h": 0.14, "nose": "nostrils", "eye": "side", "eye_size": 0.95, "eye_spread": 0.6, "eye_y": 0.24, "eye_yaw": 1.0, "iris": Color("#3A2416"), "ear": "horse", "ear_scale": 1.0, "ear_pos": "top", "cheeks": 0, "body": "bean", "body_r": Vector3(0.19, 0.2, 0.18), "belly": "front", "neck": 0.06, "arm_len": 0.25, "arm_r": 0.05, "leg_len": 0.2, "leg_r": 0.058, "arm": "hoof", "leg": "hoof", "tail": "tuft", "tail_scale": 1.0, "whiskers": false},
	"primate": {"cr": Vector3(0.28, 0.26, 0.27), "snout": "primate", "snout_len": 0.07, "snout_w": 0.14, "snout_h": 0.1, "nose": "nostrils", "eye": "cartoon", "eye_size": 1.0, "eye_spread": 0.34, "eye_y": 0.1, "eye_yaw": 0.4, "iris": Color("#4A2A14"), "ear": "round", "ear_scale": 1.0, "ear_pos": "side", "cheeks": 0, "body": "bean", "body_r": Vector3(0.19, 0.2, 0.18), "belly": "front", "arm_len": 0.3, "arm_r": 0.05, "leg_len": 0.16, "leg_r": 0.055, "tail": "long", "tail_scale": 1.2, "whiskers": false},
	"bird": {"cr": Vector3(0.27, 0.27, 0.27), "snout": "beak", "snout_len": 0.11, "snout_w": 0.07, "snout_h": 0.06, "nose": "none", "eye": "bead", "eye_size": 0.9, "eye_spread": 0.55, "eye_y": 0.12, "eye_yaw": 0.85, "iris": Color("#120A08"), "ear": "none", "ear_pos": "top", "cheeks": 0, "body": "egg", "body_r": Vector3(0.21, 0.24, 0.21), "belly": "full", "arm_len": 0.24, "arm_r": 0.05, "arm": "wing", "leg_len": 0.15, "leg_r": 0.03, "leg": "bird", "tail": "feathers", "tail_scale": 1.0, "whiskers": false},
	"reptile": {"cr": Vector3(0.29, 0.22, 0.26), "snout": "reptile", "snout_len": 0.18, "snout_w": 0.16, "snout_h": 0.1, "nose": "nostrils", "eye": "top", "eye_size": 0.95, "eye_spread": 0.45, "eye_y": 0.55, "eye_yaw": 0.6, "iris": Color("#C8A02A"), "pupil": "slit", "ear": "none", "ear_pos": "top", "cheeks": 0, "body": "bean", "body_r": Vector3(0.2, 0.2, 0.19), "belly": "plates", "arm_len": 0.2, "arm_r": 0.055, "leg_len": 0.16, "leg_r": 0.07, "leg": "dino", "tail": "reptile", "tail_scale": 1.0, "whiskers": false},
	"amphib": {"cr": Vector3(0.32, 0.22, 0.3), "snout": "wide", "snout_len": 0.0, "snout_w": 0.2, "snout_h": 0.06, "nose": "dots", "eye": "top", "eye_size": 1.15, "eye_spread": 0.55, "eye_y": 0.6, "eye_yaw": 0.6, "iris": Color("#2A1A08"), "ear": "none", "ear_pos": "top", "cheeks": 0, "body": "round", "body_r": Vector3(0.21, 0.18, 0.2), "belly": "front", "arm_len": 0.18, "arm_r": 0.045, "leg_len": 0.14, "leg_r": 0.06, "leg": "webbed", "tail": "none", "tail_scale": 1.0, "whiskers": false},
	"marine": {"cr": Vector3(0.27, 0.25, 0.26), "snout": "rodent", "snout_len": 0.07, "snout_w": 0.13, "snout_h": 0.09, "nose": "big", "eye": "bead", "eye_size": 1.05, "eye_spread": 0.42, "eye_y": 0.16, "eye_yaw": 0.55, "iris": Color("#120A08"), "ear": "none", "ear_pos": "top", "cheeks": 0, "body": "slim", "body_r": Vector3(0.19, 0.21, 0.18), "belly": "front", "arm_len": 0.18, "arm_r": 0.05, "arm": "flipper", "leg_len": 0.13, "leg_r": 0.05, "leg": "flipper", "tail": "paddle", "tail_scale": 1.0, "whiskers": true},
}

## Per-species anatomy. "fam" picks the family; every other key overrides the family default.
const SPECIES := {
	"rufi": {"fam": "ursine", "cr": Vector3(0.305, 0.27, 0.295), "snout": "ursine", "snout_len": 0.085, "snout_w": 0.13, "eye": "cartoon", "eye_size": 1.0, "eye_y": 0.1, "eye_spread": 0.4, "iris": Color("#3B2212"), "nose": "small", "ear": "panda", "cheeks": 2, "face": "rufi", "body": "bean", "body_r": Vector3(0.2, 0.19, 0.18), "belly": "dark", "tail": "rufi", "sock": "limb"},
	"fox": {"fam": "canine", "ear_scale": 1.15, "iris": Color("#B8701C"), "sock": "dark", "tail_tip": "white"},
	"arctic_fox": {"fam": "canine", "ear_scale": 0.85, "snout_len": 0.15, "cheeks": 3, "tail_scale": 1.25, "iris": Color("#3A5A8A")},
	"wolf": {"fam": "canine", "cr": Vector3(0.275, 0.25, 0.26), "snout_len": 0.22, "iris": Color("#D8A82A"), "face": "wolf", "cheeks": 2},
	"husky": {"fam": "canine", "iris": Color("#4AA8F0"), "face": "husky", "tail": "curl"},
	"shiba": {"fam": "canine", "snout_len": 0.15, "ear_scale": 0.85, "face": "shiba", "tail": "curl", "iris": Color("#2A1A10")},
	"corgi": {"fam": "canine", "ear_scale": 1.35, "leg_len": 0.11, "body_r": Vector3(0.2, 0.18, 0.18), "tail": "stub", "face": "shiba"},
	"beagle": {"fam": "canine", "ear": "floppy", "ear_scale": 1.1, "snout_len": 0.17, "pattern": "saddle", "face": "blaze", "tail_tip": "white"},
	"dalmatian": {"fam": "canine", "ear": "floppy", "pattern": "spots", "tail": "long", "nose": "oval"},
	"cat": {"fam": "feline", "pattern": "tabby", "face": "tabby"},
	"black_cat": {"fam": "feline", "iris": Color("#F2C230")},
	"siamese": {"fam": "feline", "iris": Color("#4AA8F0"), "face": "points", "sock": "dark"},
	"tiger": {"fam": "feline", "cr": Vector3(0.3, 0.26, 0.29), "pattern": "stripes", "face": "tiger", "iris": Color("#E8A21A"), "cheeks": 3, "tail": "ringed"},
	"white_tiger": {"fam": "feline", "cr": Vector3(0.3, 0.26, 0.29), "pattern": "stripes", "face": "tiger", "iris": Color("#5AB8F0"), "cheeks": 3, "tail": "ringed"},
	"lion": {"fam": "feline", "cr": Vector3(0.29, 0.26, 0.28), "eye": "cartoon", "pupil": "round", "iris": Color("#C8861A"), "mane": true, "tail": "tuft", "cheeks": 0},
	"cheetah": {"fam": "feline", "pattern": "spots", "face": "tear", "iris": Color("#D8961A"), "ear_scale": 0.8, "body_r": Vector3(0.17, 0.19, 0.16), "leg_len": 0.2},
	"leopard": {"fam": "feline", "pattern": "rosettes", "iris": Color("#B8C83A")},
	"snow_leopard": {"fam": "feline", "pattern": "rosettes", "iris": Color("#8AC8E0"), "tail_scale": 1.3, "ear_scale": 0.8},
	"bear": {"fam": "ursine", "face": "muzzle"},
	"polar_bear": {"fam": "ursine", "cr": Vector3(0.3, 0.27, 0.29), "ear_scale": 0.8, "snout_len": 0.13, "face": "none"},
	"panda": {"fam": "ursine", "face": "panda", "pattern": "panda", "sock": "dark", "eye": "cartoon", "eye_size": 0.9, "iris": Color("#1A1A20")},
	"koala": {"fam": "ursine", "ear": "koala", "ear_scale": 1.2, "nose": "koala", "snout": "none", "eye": "bead", "eye_size": 0.9, "face": "none"},
	"raccoon": {"fam": "canine", "cr": Vector3(0.29, 0.26, 0.28), "snout_len": 0.11, "ear": "round", "ear_scale": 0.9, "face": "raccoon", "tail": "ringed", "body": "bean", "body_r": Vector3(0.2, 0.19, 0.18), "eye": "cartoon"},
	"otter": {"fam": "marine", "ear": "round", "ear_scale": 0.55, "ear_pos": "side", "arm": "paw", "leg": "paw", "tail": "reptile", "tail_scale": 0.8, "face": "muzzle"},
	"beaver": {"fam": "rodent", "teeth": true, "tail": "paddle", "ear_scale": 0.55, "eye_size": 0.95, "snout_w": 0.12},
	"squirrel": {"fam": "rodent", "ear": "tufts", "tail": "squirrel", "tail_scale": 1.2, "face": "muzzle"},
	"chipmunk": {"fam": "rodent", "ear_scale": 0.75, "pattern": "chip", "face": "chip", "tail": "plume", "tail_scale": 0.8},
	"hamster": {"fam": "rodent", "cheeks_puff": true, "ear_scale": 0.65, "tail": "none", "body": "round", "body_r": Vector3(0.2, 0.18, 0.2), "leg_len": 0.11},
	"mouse": {"fam": "rodent", "ear": "mouse", "ear_scale": 1.25, "tail": "long", "tail_scale": 1.2, "snout_len": 0.09},
	"rabbit": {"fam": "rodent", "ear": "long", "ear_scale": 1.1, "teeth": true, "tail": "cotton", "leg": "big", "whiskers": true},
	"lop_bunny": {"fam": "rodent", "ear": "lop", "ear_scale": 1.0, "teeth": true, "tail": "cotton", "leg": "big"},
	"hedgehog": {"fam": "rodent", "snout": "canine", "snout_len": 0.1, "snout_w": 0.07, "nose": "oval", "spines": true, "ear_scale": 0.6, "eye": "bead", "tail": "none", "face": "muzzle"},
	"skunk": {"fam": "canine", "snout_len": 0.11, "ear": "round", "ear_scale": 0.8, "pattern": "skunk", "face": "skunk", "tail": "plume", "tail_scale": 1.35, "tail_tip": "white"},
	"badger": {"fam": "ursine", "cr": Vector3(0.28, 0.24, 0.27), "snout": "canine", "snout_len": 0.12, "snout_w": 0.09, "face": "badger", "ear_scale": 0.7, "leg_len": 0.12},
	"deer": {"fam": "hoofed", "ear": "antler", "pattern": "fawn", "tail": "stub", "snout_len": 0.16},
	"moose": {"fam": "hoofed", "ear": "moose", "cr": Vector3(0.25, 0.25, 0.24), "snout_len": 0.24, "snout_h": 0.16, "beard": true, "body": "barrel", "body_r": Vector3(0.22, 0.21, 0.2)},
	"sheep": {"fam": "hoofed", "snout_len": 0.12, "ear": "side", "ear_scale": 0.9, "wool": true, "tail": "stub", "face": "none"},
	"goat": {"fam": "hoofed", "ear": "goathorn", "beard": true, "snout_len": 0.16, "tail": "stub"},
	"cow": {"fam": "hoofed", "ear": "cowhorn", "snout_len": 0.17, "snout_w": 0.17, "muzzle": "pink", "pattern": "cow", "tail": "tuft"},
	"pig": {"fam": "hoofed", "snout": "pig", "snout_len": 0.07, "ear": "pig", "eye": "cartoon", "eye_spread": 0.45, "eye_yaw": 0.6, "eye_y": 0.16, "tail": "curl", "body": "round", "body_r": Vector3(0.21, 0.19, 0.2), "arm_len": 0.2, "leg_len": 0.15},
	"pony": {"fam": "hoofed", "mane": true, "tail": "hair", "neck": 0.08},
	"zebra": {"fam": "hoofed", "mane": true, "pattern": "zebra", "face": "zebra", "tail": "tuft", "neck": 0.08},
	"unicorn": {"fam": "hoofed", "mane": true, "unihorn": true, "tail": "hair", "neck": 0.08, "eye": "cartoon", "eye_spread": 0.5, "eye_yaw": 0.75, "iris": Color("#8A4AE0")},
	"giraffe": {"fam": "hoofed", "ear": "ossicone", "pattern": "giraffe", "neck": 0.28, "tail": "tuft", "snout_len": 0.17},
	"kangaroo": {"fam": "canine", "snout_len": 0.14, "ear": "long", "ear_scale": 0.85, "leg": "big", "leg_len": 0.17, "tail": "reptile", "tail_scale": 1.15, "body": "bean", "body_r": Vector3(0.19, 0.22, 0.18), "arm_len": 0.18, "cheeks": 0},
	"monkey": {"fam": "primate", "tail": "curl", "face": "heart"},
	"gorilla": {"fam": "primate", "cr": Vector3(0.26, 0.25, 0.26), "brow": true, "face": "heart", "body": "barrel", "body_r": Vector3(0.25, 0.23, 0.23), "arm_r": 0.07, "arm_len": 0.3, "tail": "none", "eye_size": 0.85},
	"lemur": {"fam": "primate", "snout": "canine", "snout_len": 0.12, "snout_w": 0.08, "eye_size": 1.3, "iris": Color("#F2A21A"), "ear": "round", "ear_pos": "top", "face": "lemur", "tail": "ringed", "tail_scale": 1.35},
	"sloth": {"fam": "primate", "eye": "sleepy", "face": "sloth", "arm_len": 0.3, "tail": "none", "snout": "rodent"},
	"elephant": {"fam": "ursine", "snout": "trunk", "ear": "elephant", "ear_pos": "side", "eye": "cartoon", "eye_size": 0.85, "eye_y": 0.18, "nose": "none", "body": "barrel", "body_r": Vector3(0.24, 0.22, 0.23), "tail": "tuft", "tusks": true},
	"rhino": {"fam": "hoofed", "cr": Vector3(0.26, 0.24, 0.25), "snout_len": 0.2, "snout_w": 0.17, "rhorn": true, "ear": "side", "ear_scale": 0.8, "body": "barrel", "body_r": Vector3(0.24, 0.21, 0.22), "tail": "tuft"},
	"hippo": {"fam": "hoofed", "cr": Vector3(0.27, 0.22, 0.26), "snout_len": 0.16, "snout_w": 0.22, "snout_h": 0.18, "ear": "round", "ear_scale": 0.5, "eye": "top", "eye_y": 0.55, "eye_spread": 0.45, "body": "barrel", "body_r": Vector3(0.25, 0.21, 0.23), "tail": "stub", "arm": "paw", "leg": "paw"},
	"seal": {"fam": "marine", "tail": "paddle"},
	"bat": {"fam": "rodent", "ear": "bat", "ear_scale": 1.2, "arm": "batwing", "snout_len": 0.05, "fangs": true, "tail": "none", "eye_size": 1.0},
	"owl": {"fam": "bird", "eye": "owl", "eye_size": 1.25, "eye_spread": 0.36, "eye_yaw": 0.25, "snout": "hook", "snout_len": 0.06, "ear": "tufts", "ear_scale": 1.0, "pattern": "scallop", "head_merge": true, "iris": Color("#F2B82A")},
	"penguin": {"fam": "bird", "body_r": Vector3(0.21, 0.26, 0.2), "arm": "flipper", "leg": "webbed", "eye": "bead", "belly": "full", "face": "penguin"},
	"duck": {"fam": "bird", "snout": "bill", "snout_len": 0.12, "leg": "webbed", "tail": "feathers"},
	"chick": {"fam": "bird", "cr": Vector3(0.28, 0.28, 0.28), "snout_len": 0.07, "crest": true, "body_r": Vector3(0.2, 0.21, 0.2), "eye": "cartoon", "eye_size": 0.95, "eye_spread": 0.45, "eye_yaw": 0.65},
	"parrot": {"fam": "bird", "snout": "hook", "snout_len": 0.11, "crest": true, "tail": "long_feathers", "eye_spread": 0.5},
	"toucan": {"fam": "bird", "snout": "toucan", "snout_len": 0.26, "face": "toucan", "eye_spread": 0.5},
	"flamingo": {"fam": "bird", "snout": "flamingo", "snout_len": 0.13, "neck": 0.2, "leg_len": 0.26, "body_r": Vector3(0.2, 0.18, 0.18)},
	"frog": {"fam": "amphib"},
	"axolotl": {"fam": "amphib", "eye": "bead", "eye_size": 0.85, "eye_y": 0.25, "gills": true, "tail": "reptile", "tail_scale": 0.9, "body": "slim", "body_r": Vector3(0.19, 0.18, 0.17)},
	"turtle": {"fam": "reptile", "snout": "round", "snout_len": 0.08, "eye": "cartoon", "eye_y": 0.18, "eye_spread": 0.45, "shell": true, "tail": "stub", "body": "round"},
	"crocodile": {"fam": "reptile", "snout": "croc", "snout_len": 0.3, "snout_w": 0.15, "back_plates": true},
	"chameleon": {"fam": "reptile", "snout": "round", "snout_len": 0.08, "eye": "turret", "eye_size": 1.1, "eye_spread": 0.6, "eye_y": 0.2, "casque": true, "tail": "curl", "pattern": "dots"},
	"trex": {"fam": "reptile", "cr": Vector3(0.3, 0.24, 0.26), "snout": "dino", "snout_len": 0.22, "snout_w": 0.17, "snout_h": 0.14, "eye": "cartoon", "eye_y": 0.28, "eye_spread": 0.48, "eye_yaw": 0.65, "arm": "tiny", "arm_len": 0.12, "back_plates": true},
	"triceratops": {"fam": "reptile", "snout": "beakdino", "snout_len": 0.16, "eye": "cartoon", "eye_y": 0.2, "eye_spread": 0.5, "eye_yaw": 0.7, "frill": true, "body": "barrel", "body_r": Vector3(0.23, 0.2, 0.21), "arm": "hoof", "leg": "dino"},
	"dragon": {"fam": "reptile", "snout": "round", "snout_len": 0.12, "eye": "cartoon", "eye_size": 1.05, "eye_y": 0.18, "eye_spread": 0.45, "eye_yaw": 0.6, "ear": "dragonhorn", "wings": true, "pupil": "slit", "iris": Color("#F2C230")},
}

static func profile(spec: Dictionary) -> Dictionary:
	var id: String = spec.get("id", "rufi")
	var sp: Dictionary = SPECIES.get(id, {"fam": "canine"})
	var fam: Dictionary = FAMILY[sp.get("fam", "canine")]
	var p := fam.duplicate()
	for k in sp: p[k] = sp[k]
	p["id"] = id
	# legacy AnimalDB part types still matter when the species table doesn't say otherwise
	if not sp.has("ear") and spec.has("ear") and spec["ear"] != "" and id != "rufi": p["ear"] = spec["ear"]
	if not sp.has("tail") and spec.get("tail", "") != "" and id != "rufi": p["tail"] = spec["tail"]
	return p

# ------------------------------------------------------------------ colours
static func c(spec: Dictionary, key, fallback := Color.MAGENTA) -> Color:
	if key is Color: return key
	match key:
		"white": return Color("#FFFDF8")
		"black": return Color("#22202A")
	return spec.get(key, fallback)

## Spot centres on the unit sphere (deterministic).
static func _points(seed: int, n: int) -> Array:
	var rng := RandomNumberGenerator.new(); rng.seed = seed
	var out := []
	for i in range(n):
		var z := rng.randf_range(-1.0, 1.0); var a := rng.randf() * TAU; var r := sqrt(1.0 - z * z)
		out.append(Vector3(cos(a) * r, z, sin(a) * r))
	return out

static func _nearest2(u: Vector3, pts: Array) -> Vector2:
	var d1 := 9.0; var d2 := 9.0
	for q in pts:
		var d := u.distance_to(q)
		if d < d1: d2 = d1; d1 = d
		elif d < d2: d2 = d
	return Vector2(d1, d2)

## Body fur: soft top-to-bottom shading, belly, and the species pattern painted on the vertices.
static func body_painter(spec: Dictionary, p: Dictionary) -> Callable:
	var fur: Color = spec["fur"]; var furl: Color = spec.get("fur_l", fur.lightened(0.2))
	var belly: Color = spec.get("belly", spec.get("cream", furl))
	var dark: Color = spec.get("dark", fur.darkened(0.5))
	var belly_style: String = p.get("belly", "front")
	var pat: String = p.get("pattern", "none")
	var pts := _points(hash(p["id"]), 14 if pat in ["spots", "rosettes", "dots"] else 7)
	var white := Color("#FFFDF8")
	return func(u: Vector3) -> Color:
		var col := furl.lerp(fur, clampf(0.55 - u.y * 0.55, 0.0, 1.0))
		match belly_style:
			"front":
				var b := smoothstep(0.15, 0.6, u.x) * smoothstep(0.85, 0.15, u.y)
				col = col.lerp(belly, b)
			"full":
				col = col.lerp(belly, smoothstep(-0.05, 0.4, u.x))
			"dark":
				col = col.lerp(belly, smoothstep(0.05, 0.5, u.x) * smoothstep(0.7, 0.0, u.y))
			"plates":
				var b := smoothstep(0.2, 0.55, u.x)
				var band := 0.85 + 0.15 * Species._st(0.5, Species._fr(u.y * 4.0 + 0.5))
				col = col.lerp(belly * band, b)
		var back := smoothstep(0.35, -0.2, u.x)
		match pat:
			"stripes", "tabby":
				var a := atan2(u.z, -u.x)
				var band := sin(a * (6.0 if pat == "stripes" else 5.0) + u.y * 2.5)
				col = col.lerp(dark, smoothstep(0.55, 0.8, band) * back)
			"zebra":
				var band := sin(atan2(u.z, -u.x) * 8.0 + u.y * 3.0)
				col = col.lerp(Color("#24222A"), smoothstep(0.1, 0.35, band) * smoothstep(0.7, 0.1, u.x))
			"spots", "dots":
				var d := Species._nearest2(u, pts).x
				col = col.lerp(dark if pat == "spots" else furl.lightened(0.25), smoothstep(0.3, 0.2, d) * (1.0 - smoothstep(0.3, 0.7, u.x) * 0.6))
			"rosettes":
				var d := Species._nearest2(u, pts).x
				col = col.lerp(dark, smoothstep(0.17, 0.22, d) * smoothstep(0.33, 0.27, d) * (1.0 - smoothstep(0.3, 0.7, u.x)))
			"cow":
				var n := Species._nearest2(u, pts)
				col = col.lerp(dark, smoothstep(0.55, 0.45, n.x) * Species._st(0.5, Species._fr(n.x * 3.7 + n.y)))
			"giraffe":
				var n := Species._nearest2(u * 1.3, _points(77, 18))
				col = col.lerp(Color("#B8662A"), smoothstep(0.06, 0.12, n.y - n.x) * smoothstep(0.65, 0.2, u.x))
			"saddle":
				col = col.lerp(dark, smoothstep(0.1, 0.4, u.y) * back)
			"chip":
				var s := smoothstep(0.16, 0.08, absf(u.z)) * back
				var side := smoothstep(0.32, 0.26, absf(absf(u.z) - 0.3)) * back
				col = col.lerp(dark, s).lerp(white, side * 0.9)
			"skunk":
				col = col.lerp(white, smoothstep(0.2, 0.1, absf(u.z)) * smoothstep(-0.4, 0.2, u.y) * back)
			"panda":
				col = col.lerp(Color("#24222A"), smoothstep(0.08, 0.2, u.y) * smoothstep(0.62, 0.48, u.y))
			"fawn":
				var d := Species._nearest2(u, pts).x
				col = col.lerp(white, smoothstep(0.13, 0.08, d) * back * Species._st(0.0, u.y))
			"scallop":
				var b := smoothstep(0.1, 0.5, u.x)
				var sc := smoothstep(0.35, 0.5, Species._fr(u.y * 6.0 + absf(u.z) * 2.0))
				col = col.lerp(belly.darkened(0.15 * sc), b)
		return col

## Head fur: face masks and markings painted on the cranium (unit space: +X = face).
static func head_painter(spec: Dictionary, p: Dictionary) -> Callable:
	var fur: Color = spec["fur"]; var furl: Color = spec.get("fur_l", fur.lightened(0.2))
	var cream: Color = spec.get("cream", furl.lightened(0.3))
	var dark: Color = spec.get("dark", fur.darkened(0.5))
	var face: String = p.get("face", "none")
	var pat: String = p.get("pattern", "none")
	var ey: float = p.get("eye_y", 0.1)
	var white := Color("#FFFDF8")
	var pts := _points(hash(p["id"]) + 5, 7)
	return func(u: Vector3) -> Color:
		var col := furl.lerp(fur, clampf(0.45 - u.y * 0.5, 0.0, 1.0))
		var front := smoothstep(0.25, 0.75, u.x)
		match face:
			"rufi":
				col = col.lerp(cream, smoothstep(0.55, 0.85, u.x) * smoothstep(0.2, -0.25, u.y))
				col = col.lerp(cream, smoothstep(0.42, 0.62, u.x) * smoothstep(0.35, 0.0, absf(u.y + 0.25)) * smoothstep(0.35, 0.65, absf(u.z)))
			"muzzle":
				col = col.lerp(cream, smoothstep(0.6, 0.9, u.x) * smoothstep(0.1, -0.3, u.y))
			"husky":
				col = col.lerp(white, front * smoothstep(ey + 0.25, ey - 0.05, u.y)).lerp(white, smoothstep(0.75, 0.95, u.x) * smoothstep(0.25, 0.05, absf(u.z)) * Species._st(u.y, 0.6))
			"wolf", "shiba":
				col = col.lerp(cream, front * smoothstep(ey - 0.05, ey - 0.35, u.y))
			"blaze":
				col = col.lerp(white, smoothstep(0.12, 0.05, absf(u.z)) * smoothstep(0.2, 0.6, u.x) * Species._st(-0.2, u.y))
			"points":
				col = col.lerp(dark, smoothstep(0.6, 0.95, u.x) * smoothstep(0.45, 0.0, absf(u.y - ey + 0.1)))
			"tiger":
				col = col.lerp(white, front * smoothstep(ey - 0.05, ey - 0.4, u.y))
				# three bold forehead stripes, not a camouflage blotch
				col = col.lerp(dark, smoothstep(0.035, 0.0, absf(absf(u.z) - 0.0) - 0.0) * 0.0 + smoothstep(0.05, 0.02, absf(absf(u.z) - 0.18)) * smoothstep(ey + 0.25, ey + 0.45, u.y) * Species._st(-0.2, u.x))
				col = col.lerp(dark, smoothstep(0.045, 0.015, absf(u.z)) * smoothstep(ey + 0.3, ey + 0.5, u.y) * Species._st(-0.1, u.x))
			"tabby":
				col = col.lerp(dark, (smoothstep(0.045, 0.015, absf(u.z)) + smoothstep(0.04, 0.012, absf(absf(u.z) - 0.16))) * smoothstep(ey + 0.25, ey + 0.45, u.y) * Species._st(0.0, u.x))
				col = col.lerp(cream, front * smoothstep(ey - 0.1, ey - 0.4, u.y))
			"tear":
				col = col.lerp(cream, front * smoothstep(ey - 0.1, ey - 0.45, u.y))
			"raccoon":
				col = col.lerp(white, front * smoothstep(ey - 0.1, ey - 0.4, u.y))
				col = col.lerp(Color("#2A2630"), front * smoothstep(0.17, 0.08, absf(u.y - ey)) * smoothstep(0.05, 0.2, absf(u.z)))
				col = col.lerp(white, front * smoothstep(0.1, 0.03, absf(u.y - ey - 0.22)))
			"badger":
				col = col.lerp(white, smoothstep(0.12, 0.05, absf(absf(u.z) - 0.32)) * Species._st(-0.4, u.x))
				col = col.lerp(white, smoothstep(0.1, 0.04, absf(u.z)) * Species._st(-0.3, u.x))
			"skunk":
				col = col.lerp(white, smoothstep(0.08, 0.03, absf(u.z)) * smoothstep(0.0, 0.5, u.y + u.x * 0.5))
			"chip":
				col = col.lerp(cream, front * smoothstep(ey - 0.1, ey - 0.4, u.y))
				col = col.lerp(dark, smoothstep(0.06, 0.02, absf(u.y - ey - 0.02)) * smoothstep(0.3, 0.6, absf(u.z)))
			"heart":
				var e := smoothstep(0.55, 0.85, u.x) * smoothstep(0.55, 0.2, absf(u.y - ey + 0.08))
				col = col.lerp(spec.get("face_col", cream), e)
			"lemur":
				col = col.lerp(white, front).lerp(Color("#2A2630"), smoothstep(0.75, 0.95, u.x) * smoothstep(0.3, 0.0, u.y + 0.1))
				col = col.lerp(Color("#2A2630"), front * smoothstep(0.15, 0.08, absf(u.y - ey)) * smoothstep(0.05, 0.25, absf(u.z)))
			"sloth":
				col = col.lerp(cream, front)
				col = col.lerp(Color("#5A3A22"), front * smoothstep(0.1, 0.05, absf(u.y - ey + u.z * 0.0)) * smoothstep(0.05, 0.3, absf(u.z)))
			"zebra":
				col = col.lerp(Color("#24222A"), smoothstep(0.1, 0.35, sin(u.y * 16.0 + absf(u.z) * 4.0)) * smoothstep(0.75, 0.3, u.x))
			"penguin":
				col = col.lerp(white, smoothstep(0.55, 0.8, u.x) * smoothstep(ey + 0.2, ey - 0.3, u.y))
			"toucan":
				col = col.lerp(Color("#FFE88A"), smoothstep(0.5, 0.8, u.x) * smoothstep(ey, ey - 0.4, u.y))
			"panda":
				col = col.lerp(white, 1.0)
		if pat == "giraffe":
			var n := Species._nearest2(u * 1.2, pts)
			col = col.lerp(Color("#B8662A"), smoothstep(0.06, 0.12, n.y - n.x) * smoothstep(0.7, 0.2, u.x) * 0.8)
		elif pat == "cow":
			var n := Species._nearest2(u, pts)
			col = col.lerp(dark, smoothstep(0.6, 0.5, n.x) * Species._st(0.5, Species._fr(n.x * 3.7 + n.y)) * smoothstep(0.7, 0.3, u.x))
		return col

static func _fr(x: float) -> float: return x - floor(x)
static func _st(edge: float, x: float) -> float: return 0.0 if x < edge else 1.0
