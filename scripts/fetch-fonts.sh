#!/usr/bin/env bash
# Downloads the Yozora fonts (all SIL OFL) from the google/fonts repo into res/font.
# Run from the repo root:  ./scripts/fetch-fonts.sh   then commit the files.
# Needs fonttools for the Shippori Mincho subset:  pip install fonttools
set -euo pipefail

DEST="app/src/main/res/font"
BASE="https://github.com/google/fonts/raw/main/ofl"
mkdir -p "$DEST"

# res/font names must be lowercase a-z, 0-9 and underscore.
fetch() {
  local url="$1" out="$2"
  echo "-> $out"
  curl -fsSL "$url" -o "$DEST/$out"
  # a real font starts with 00 01 00 00 (TrueType) or OTTO (CFF)
  local magic
  magic=$(head -c 4 "$DEST/$out" | od -An -tx1 | tr -d ' \n')
  if [[ "$magic" != "00010000" && "$magic" != "4f54544f" ]]; then
    echo "   not a font file, check the URL: $url" >&2
    rm -f "$DEST/$out"
    exit 1
  fi
}

fetch "$BASE/geist/Geist%5Bwght%5D.ttf"                     geist.ttf
fetch "$BASE/geistmono/GeistMono%5Bwght%5D.ttf"             geist_mono.ttf
fetch "$BASE/shipporimincho/ShipporiMincho-Medium.ttf"      shippori_mincho_medium.ttf
fetch "$BASE/shipporimincho/ShipporiMincho-Bold.ttf"        shippori_mincho_bold.ttf
fetch "$BASE/anton/Anton-Regular.ttf"                       anton.ttf

# Shippori Mincho ships ~8.5 MB per weight with the full CJK set. Keep Latin, kana and 夜空 only.
SHIPPORI_GLYPHS="U+0020-007E,U+00A0-00FF,U+2010-2027,U+3000-303F,U+3040-309F,U+30A0-30FF,U+591C,U+7A7A"
for weight in medium bold; do
  file="$DEST/shippori_mincho_$weight.ttf"
  pyftsubset "$file" --unicodes="$SHIPPORI_GLYPHS" --layout-features='*' --output-file="$file.tmp"
  mv "$file.tmp" "$file"
done

echo "done: $(ls "$DEST" | wc -l) fonts in $DEST"
