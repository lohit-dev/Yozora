#!/usr/bin/env bash
# Builds res/font from a Google Fonts download.
# Usage, from the repo root:  ./scripts/prepare-fonts.sh <folder holding Anton/ Geist/ Geist_Mono/ Shippori_Mincho/>
# Needs fonttools for the Shippori Mincho subset:  pip install fonttools
set -euo pipefail

SRC="${1:?usage: $0 <folder with the unzipped Google Fonts downloads>}"
DEST="app/src/main/res/font"
LICENSES="licenses/fonts"
mkdir -p "$DEST" "$LICENSES"

# res/font names must be lowercase a-z, 0-9 and underscore.
cp "$SRC/Geist/Geist-VariableFont_wght.ttf"            "$DEST/geist.ttf"
cp "$SRC/Geist_Mono/GeistMono-VariableFont_wght.ttf"   "$DEST/geist_mono.ttf"
cp "$SRC/Anton/Anton-Regular.ttf"                      "$DEST/anton.ttf"

# Shippori Mincho ships ~8.5 MB per weight with the full CJK set. Keep Latin, kana and 夜空 only.
SHIPPORI_GLYPHS="U+0020-007E,U+00A0-00FF,U+2010-2027,U+3000-303F,U+3040-309F,U+30A0-30FF,U+591C,U+7A7A"
for weight in Medium Bold; do
  pyftsubset "$SRC/Shippori_Mincho/ShipporiMincho-$weight.ttf" \
    --unicodes="$SHIPPORI_GLYPHS" --layout-features='*' \
    --output-file="$DEST/shippori_mincho_$(echo "$weight" | tr '[:upper:]' '[:lower:]').ttf"
done

# SIL OFL asks for the licence to travel with the fonts.
cp "$SRC/Anton/OFL.txt"            "$LICENSES/OFL-Anton.txt"
cp "$SRC/Geist/OFL.txt"            "$LICENSES/OFL-Geist.txt"
cp "$SRC/Geist_Mono/OFL.txt"       "$LICENSES/OFL-Geist-Mono.txt"
cp "$SRC/Shippori_Mincho/OFL.txt"  "$LICENSES/OFL-Shippori-Mincho.txt"

echo "done: $(ls "$DEST" | wc -l) fonts in $DEST"
