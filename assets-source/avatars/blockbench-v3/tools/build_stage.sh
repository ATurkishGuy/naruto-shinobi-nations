#!/bin/bash
# build_stage.sh <generator.py> <stage> <name> <palette> <shotprefix> [views]
set -e
S="$(cd "$(dirname "$0")" && pwd)/.work"; mkdir -p "$S"
T="$(cd "$(dirname "$0")" && pwd)"
cd "$T"
python "$1" "$2" "$S/$3.json"
node bb_apply.mjs "$S/$3.json"
node "$T/bb_mcp.mjs" ensure_texture "{\"name\":\"$3\",\"width\":512,\"height\":512}" > /dev/null
node "$T/bb_mcp.mjs" set_project_meta "{\"texture_width\":512,\"texture_height\":512}" > /dev/null
node "$T/bb_mcp.mjs" pack_box_uv '{"mode":"box","auto_resize":true,"max_size":2048,"padding":1}' | python -c "import sys,json;r=json.loads(sys.stdin.read());print(\"uv\",r[\"result\"][\"used\"],r[\"result\"][\"texture_size\"]) if r.get(\"ok\") else sys.exit(\"UV PACK FAILED \"+str(r))"
node bb_uv.mjs "$S/$3_uv.json"
python paint_textures.py "$S/$3_uv.json" "$S/$3_tex.png" "$4"
node bb_settex.mjs "$S/$3_tex.png" "$3"
cd "$S" && node "$T/bb_shot.mjs" "$5" "${6:-front,iso}"
