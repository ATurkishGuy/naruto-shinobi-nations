#!/bin/bash
# posesheet.sh <out.png> <view> <clip@time>... : one framed shot per pose, composed side by side
S="$(cd "$(dirname "$0")" && pwd)/.work"; mkdir -p "$S"
T="$(cd "$(dirname "$0")" && pwd)"; out=$1; view=$2; shift 2; files=()
for p in "$@"; do c=${p%@*}; t=${p#*@}; node "$T/bb_anim.mjs" pose $c $t >/dev/null; (cd "$S" && node "$T/bb_shot.mjs" "pose_${c}_$t" $view >/dev/null); files+=("$S/pose_${c}_${t}_$view.png"); done
python "$T/sheet.py" "$out" "${files[@]}"
