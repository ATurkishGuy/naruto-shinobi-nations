#!/bin/bash
# Rebuild every v3 avatar end to end through the running Blockbench (DevTools port 9333 + MCP plugin):
# geometry -> UV pack -> painted textures (all palettes) -> animations -> geo/bbmodel export -> review shots.
# usage: build_all.sh [names...]   (default: all seven)
set -e
T="$(cd "$(dirname "$0")" && pwd)"; V="$(dirname "$T")"
R="$V/../../../src/main/resources/assets/naruto_shinobi_nations"
S="$(cd "$(dirname "$0")" && pwd)/.work"; mkdir -p "$S"
win(){ cygpath -m "$1"; }
names=${@:-"susanoo_1 susanoo_2 susanoo_3 susanoo_4 susanoo_5 susanoo_6 wood_human wood_human_dragon"}
cd "$T"
for n in $names; do
  if [ "$n" = wood_human ]; then gen=wood_human.py; arg=0; kind=wood; pals="wood";
  elif [ "$n" = wood_human_dragon ]; then gen=wood_dragon.py; arg=0; kind=dragon; pals="wood"; else gen=susanoo.py; arg=${n#susanoo_}; kind=susanoo$arg; pals="sasuke itachi madara obito"; fi
  echo "== $n"
  ./build_stage.sh $gen $arg $n ${pals%% *} "$S/$n" front,iso >/dev/null
  python anim.py "$S/$n.json" "$S/$n.animation.json" $kind >/dev/null
  node bb_anim.mjs load "$S/$n.animation.json" >/dev/null
  node bb_export.mjs "$(win "$R/geo/avatars/$n.geo.json")" "$(win "$V/$n.bbmodel")"
  cp "$S/$n.animation.json" "$R/animations/avatars/$n.animation.json"
  cp "$S/$n.json" "$V/generated/$n.geometry-batch.json"
  for p in $pals; do
    out=$([ "${n#wood_human}" != "$n" ] && echo "$n.png" || echo "${n}_$p.png")
    python paint_textures.py "$S/${n}_uv.json" "$(win "$R/textures/entity/avatars/$out")" $p
    cp "$R/textures/entity/avatars/$out" "$V/textures/$out"
  done
done
python "$T/gen_metrics.py" > /dev/null && echo "metrics.json regenerated"
