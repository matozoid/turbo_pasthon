#!/bin/sh
# Times Lumen against its C twin, c/lumen.c, on one scene:
#
#     ./bench.sh [SCENE] [SIZE] [SAMPLES]
#
# Builds both, the Pasthon one with `pst release` and the C one with `gcc -O1`, renders the
# scene with each (the best of three runs counts), says whether the two pictures are the
# same, and then renders it with a job for each core. `$PST` is the compiler, else
# ../../build/pst. The executables and pictures go to a temporary directory.

set -eu
cd "$(dirname "$0")"

PST=${PST:-../../build/pst}
SCENE=${1:-scenes/room.json}
SIZE=${2:-320x240}
SAMPLES=${3:-16}
OUT=$(mktemp -d)
trap 'rm -rf "$OUT"' EXIT

"$PST" release Lumen.pst -o "$OUT/lumen"
gcc -O1 -std=c99 -ffp-contract=off -o "$OUT/lumen-c" c/lumen.c -lm

# The lowest "rendered in N ms" of three runs of the command.
best() {
    for _ in 1 2 3; do "$@" | sed -n 's/^rendered in \([0-9]*\) ms.*/\1/p'; done | sort -n | head -n 1
}

echo "$SCENE, $SIZE, $SAMPLES samples, $(nproc) cores"
c=$(best "$OUT/lumen-c" "$SCENE" -o "$OUT/c.png" --size "$SIZE" --samples "$SAMPLES")
echo "C, gcc -O1:            $c ms"
one=$(best "$OUT/lumen" "$SCENE" -o "$OUT/one.png" --size "$SIZE" --samples "$SAMPLES" --jobs 1 --time)
echo "Pasthon, 1 job:        $one ms"
all=$(best "$OUT/lumen" "$SCENE" -o "$OUT/all.png" --size "$SIZE" --samples "$SAMPLES" --time)
echo "Pasthon, $(nproc) jobs:       $all ms"
"$OUT/lumen" "$SCENE" -o "$OUT/all.png" --size "$SIZE" --samples "$SAMPLES" --compare "$OUT/c.png" | tail -n 1 |
    sed "s|$OUT/c.png|the picture of the C twin|"
