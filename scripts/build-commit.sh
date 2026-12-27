#!/bin/sh
# Builds the compiler of an older commit, to compare with it: scripts/build-commit.sh
# COMMIT DIR makes DIR/pst, with that commit's standard units in DIR/units and its
# libraries in DIR/lib, so it runs as that commit's build/pst did.
#
# $PST (else build/pst) builds the commit's compiler, which then builds itself, so
# DIR/pst has the commit's own code generation. A commit whose compiler uses a feature
# $PST no longer has needs an older $PST: the release before the commit, its seed.

set -eu
if [ $# -ne 2 ]; then
    echo "usage: scripts/build-commit.sh COMMIT DIR" >&2
    exit 2
fi
cd "$(dirname "$0")/.."
pst="$(readlink -f "${PST:-build/pst}")"
mkdir -p "$2"
dir="$(cd "$2" && pwd)"
rm -rf "$dir/src" "$dir/stage" "$dir/pst" "$dir/units" "$dir/lib"
mkdir "$dir/src" "$dir/stage"
git archive "$1" | tar -x -C "$dir/src"
ln -s ../src/std "$dir/stage/units"
ln -s ../src/lib "$dir/stage/lib"
ln -s src/std "$dir/units"
ln -s src/lib "$dir/lib"
cp "$pst" "$dir/stage/seed"
cd "$dir/src"
PST_UNITS=any "$dir/stage/seed" build compiler/Pst.pst -o "$dir/stage/pst"
"$dir/stage/pst" build compiler/Pst.pst -o "$dir/pst"
rm -rf "$dir/stage"
echo "built $dir/pst ($(git -C "$OLDPWD" rev-parse --short "$1"))"
