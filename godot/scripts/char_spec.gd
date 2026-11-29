class_name CharSpec
## Turns a run's look (fur id + accessories) into colours and part shapes for Creature.

const RUFI := {
	"amber": {"fur": Color("#E8743B"), "fur_l": Color("#F7A267"), "limb": Color("#4A2A20"), "cream": Color("#FFF3E2"), "ring": Color("#F9D7AE"), "tail_dark": Color("#7B3A20"), "tear": Color("#B44E25"), "nose": Color("#2B1712"), "iris": Color("#3B2212")},
	"snow": {"fur": Color("#E7EDF6"), "fur_l": Color("#FFFFFF"), "limb": Color("#7F8AA3"), "cream": Color("#FFFFFF"), "ring": Color("#C4D0E2"), "tail_dark": Color("#8E9AB4"), "tear": Color("#A9B6CC"), "nose": Color("#34384A"), "iris": Color("#2D4A7A")},
	"golden": {"fur": Color("#F4B23A"), "fur_l": Color("#FFD978"), "limb": Color("#8C4E14"), "cream": Color("#FFF7D6"), "ring": Color("#FFE7A0"), "tail_dark": Color("#B8701C"), "tear": Color("#C98418"), "nose": Color("#3B220C"), "iris": Color("#5A3208")},
	"shadow": {"fur": Color("#55407A"), "fur_l": Color("#7A63A6"), "limb": Color("#1E1730"), "cream": Color("#C9BCF0"), "ring": Color("#8C77C2"), "tail_dark": Color("#2A1F44"), "tear": Color("#3A2C58"), "nose": Color("#120C1E"), "iris": Color("#7CF5FF")},
}

const HEADS := {
	"round": Vector3(0.3, 0.27, 0.29), "chubby": Vector3(0.33, 0.27, 0.31), "fluffy": Vector3(0.32, 0.28, 0.3),
	"oval": Vector3(0.27, 0.3, 0.27), "long": Vector3(0.34, 0.25, 0.26), "plump": Vector3(0.31, 0.28, 0.3),
	"wide": Vector3(0.34, 0.25, 0.33), "frog": Vector3(0.33, 0.24, 0.33), "dino": Vector3(0.36, 0.26, 0.27), "croc": Vector3(0.38, 0.22, 0.26),
}
const SPOTTED := ["dalmatian", "cow", "giraffe", "cheetah", "leopard", "snow_leopard", "beagle", "pony"]
const STRIPED := ["tiger", "white_tiger", "zebra", "cat", "chipmunk", "skunk", "raccoon", "badger", "lemur"]

static func resolve(look: Dictionary) -> Dictionary:
	var fur_id: String = look.get("fur", "amber")
	if fur_id.begins_with("an_"):
		var id := fur_id.substr(3)
		if AnimalDB.DATA.has(id): return _animal(id, AnimalDB.DATA[id])
	var f: Dictionary = RUFI.get(fur_id, RUFI["amber"])
	var s := f.duplicate()
	s["kind"] = "rufi"; s["id"] = "rufi"
	s["belly"] = (f["limb"] as Color).lightened(0.22).lerp(f["fur"], 0.15)
	s["paw"] = (f["limb"] as Color).darkened(0.1)
	s["ear"] = "panda"; s["tail"] = "rufi"; s["face"] = "rufi"
	s["head_r"] = Vector3(0.31, 0.27, 0.3); s["cheeks"] = true
	s["arm"] = "paw"; s["leg"] = "paw"; s["body_shape"] = "round"
	s["feats"] = []
	return s

static func _c(cols: Dictionary, k: String, fallback: Color) -> Color:
	return cols[k] if cols.has(k) else fallback

static func _animal(id: String, a: Dictionary) -> Dictionary:
	var c: Dictionary = a["c"]
	var fur: Color = c["fur"]
	var dark := _c(c, "dark", fur.darkened(0.45))
	var s := {}
	s["kind"] = "animal"; s["id"] = id
	s["fur"] = fur; s["fur_l"] = _c(c, "furL", fur.lightened(0.2)); s["cream"] = _c(c, "cream", fur.lightened(0.55))
	s["limb"] = _c(c, "limb", fur.darkened(0.06)); s["nose"] = _c(c, "nose", dark.darkened(0.3)); s["dark"] = dark
	s["inner"] = _c(c, "inner", Color("#F2A6B4")); s["iris"] = Color(0.18, 0.11, 0.08)
	s["muzzle_col"] = _c(c, "muzzle", s["cream"])
	var bc = a.get("belly_col")
	s["belly"] = bc if bc != null else _c(c, "belly", s["cream"])
	s["belly_full"] = a["belly"] == "full"
	s["paw"] = a["paw"] if a["paw"] != null else _c(c, "hoof", s["limb"])
	if a["foot"] != null: s["foot"] = a["foot"]
	elif c.has("foot"): s["foot"] = c["foot"]
	s["head_r"] = HEADS.get(a["head"], HEADS["round"])
	s["head_shape"] = a["head"]
	s["cheeks"] = a["head"] == "fluffy"
	s["face"] = "animal"; s["muzzle"] = a["muzzle"]; s["nose_kind"] = a["nose"]
	s["ear"] = a["ear"]; s["ear_col"] = a["ear_col"] if a["ear_col"] != null else fur
	s["ear_inner"] = a["ear_inner"] if a["ear_inner"] != null else s["inner"]
	s["ear_tip"] = a["ear_tip"]
	s["body_shape"] = "plump" if a["body"] == "plump" else "round"
	s["arm"] = a["arm"]; s["leg"] = a["leg"]
	s["tail"] = a["tail"]; s["tail_tip"] = a["tail_tip"]; s["tail_col"] = a["tail_col"] if a["tail_col"] != null else fur
	s["tail_ring"] = a["tail_ring"]
	var feats: Array = (a["feats"] as Array).duplicate()
	s["feats"] = feats
	for k in ["horn", "beak", "wing", "shell", "rim", "mane", "antler", "spine", "patch", "stripe", "gill", "frill", "bill", "beard", "wool", "hoof", "face", "silver"]:
		if c.has(k): s["c_" + k] = c[k]
	# per-animal touches the generic table can't express
	match id:
		"panda": s["ear_col"] = Color("#2B2A31"); s["limb"] = Color("#2B2A31"); s["paw"] = Color("#2B2A31"); s["dark"] = Color("#2B2A31")
		"koala": s["ear"] = "koala"; s["nose_kind"] = "koala"
		"lion": s["mane"] = _c(c, "mane", Color("#C9682C"))
		"unicorn": s["unihorn"] = true; s["mane"] = Color("#FF9AD5")
		"pony", "zebra": s["mane"] = dark
		"dragon", "bat": s["wings"] = _c(c, "wing", fur.lightened(0.2))
		"turtle": s["shell"] = _c(c, "shell", Color("#4E9A44"))
		"hedgehog": s["spines"] = _c(c, "spine", fur.darkened(0.3))
		"penguin", "chick", "duck", "owl", "parrot", "toucan", "flamingo": s["beak"] = _c(c, "beak", _c(c, "bill", Color("#FF9F2E")))
		"triceratops": s["frill"] = _c(c, "frill", fur.lightened(0.15))
		"axolotl": s["gills"] = _c(c, "gill", Color("#FF7AA8")); s.erase("gills_geo")
		"sheep": s["wool"] = _c(c, "wool", Color("#FFFFFF"))
		"rhino": s["rhorn"] = _c(c, "horn", Color("#E8E0D0"))
	return s
