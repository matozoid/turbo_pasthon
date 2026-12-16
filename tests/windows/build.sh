#!/bin/sh
# Builds the programs of tests/cases/build.windows for Windows into directory $1, for
# the CI job that runs them on Windows itself (#34, step 5): run.sh runs them there.
set -e
out=$1
mkdir -p "$out"
here=$(dirname "$0")
cases=$here/../cases/build.windows
for p in Hello Ext Deep Std Child Proc FilesTest Clocks Zones Wait; do
    build/pst build "$cases/$p.pst" --target windows -o "$out/$(echo "$p" | tr 'A-Z' 'a-z').exe" 2>/dev/null
done
cp "$here/run.sh" "$here/expected.out" "$out/"
