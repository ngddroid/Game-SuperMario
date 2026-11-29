#!/bin/zsh
# Builds the Godot rendering layer (godot/) into app/godot-assets/ (an extra APK assets root).
# Godot's release engine reads res:// straight from the APK assets (res://project.binary), so the
# exported pack is unzipped there. Uses the headless editor; export templates are not needed.
set -e
ROOT=${0:A:h:h:h}
GODOT=${GODOT_BIN:-$ROOT/tools/godot/bin/Godot.app/Contents/MacOS/Godot}
OUT=$ROOT/app/godot-assets
if [[ ! -x $GODOT ]]; then
  echo "build_pck: Godot editor not found at $GODOT (set GODOT_BIN). Keeping the existing export." >&2
  exit 0
fi
cd $ROOT/godot
mkdir -p out
$GODOT --headless --path . --import >/dev/null 2>&1 || true
LOG=$(mktemp)
rm -f out/lantern3d.zip
if ! $GODOT --headless --path . --export-pack "Android" out/lantern3d.zip >$LOG 2>&1; then cat $LOG; exit 1; fi
if grep -E "SCRIPT ERROR|Parse Error|ERROR: Failed|ERROR: Cannot" $LOG; then echo "build_pck: errors above" >&2; exit 1; fi
rm -rf $OUT && mkdir -p $OUT
unzip -q -o out/lantern3d.zip -d $OUT
echo "build_pck: $(find $OUT -type f | wc -l | tr -d ' ') files, $(du -sk $OUT | cut -f1) KB -> $OUT"
