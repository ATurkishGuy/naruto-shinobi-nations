# draw.sh script name... : three at a time
s=$1; shift; printf '%s\n' "$@" | xargs -P 4 -n 1 python $s 2>&1 | grep -v "^  "
