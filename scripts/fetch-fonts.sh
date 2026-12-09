#!/usr/bin/env bash
# Downloads the Yozora fonts (all SIL OFL) from the google/fonts repo into res/font.
# Run once from the repo root:  ./scripts/fetch-fonts.sh   then commit the files.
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

echo "done: $(ls "$DEST" | wc -l) fonts in $DEST"
