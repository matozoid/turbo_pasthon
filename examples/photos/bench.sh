#!/bin/sh
# Times Photos on 1,000 small photos that MakePhotos writes: an import into a new catalogue,
# an import that finds nothing new, the window until its first thumbnails are drawn and until
# all are (on an X display of xvfb-run), and a contact sheet of them all. Release builds, best
# of three, in milliseconds.
#
# `$PST` is the compiler, else ../../build/pst. The files are made in a temporary directory
# and taken away at the end.
set -eu
here=$(cd "$(dirname "$0")" && pwd)
pst=${PST:-$here/../../build/pst}
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT

"$pst" release "$here/Photos.pst" -o "$work/photos"
"$pst" release "$here/MakePhotos.pst" -o "$work/makephotos"
cd "$work"

# The milliseconds that "$@" takes.
took() {
    start=$(date +%s%N)
    "$@" > /dev/null
    echo $(( ($(date +%s%N) - start) / 1000000 ))
}
best() {
    least=999999
    for _ in 1 2 3; do
        t=$("$@")
        [ "$t" -lt "$least" ] && least=$t
    done
    echo "$least"
}
fresh() {
    rm -rf library photos.db*
    took ./makephotos library 1000
}
imported() {
    rm -f photos.db*
    took ./photos import library
}
echo "making 1,000 photos: $(best fresh) ms"
echo "import: $(best imported) ms"
echo "import again: $(best took ./photos import library) ms"
for _ in 1 2 3; do
    xvfb-run -a ./photos show --timing
done
echo "sheet of 50 pages: $(best took ./photos sheet --out sheet.pdf) ms"
