#!/bin/sh
# Times the rendering of a minute of music against the minute itself: 24 bars at 96 beats in
# a minute, with a lead, a bass, a pad of chords and a hat, about nine voices at once, each of
# one to three oscillators, at 44100 Hz. Best of five, in milliseconds, for the whole score,
# for the score without its effects, and for one track alone. The files are made in a
# temporary directory and taken away at the end.
#
# `$PST` is the compiler, else ../../build/pst. With `--profile`, it says where the time
# goes instead (`perf` has to be installed).
set -eu
here=$(cd "$(dirname "$0")" && pwd)
pst=${PST:-$here/../../build/pst}
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT

# evening.txt is 16 bars: play each track half as often again.
sed -e 's/round\*4/round*6/' -e 's/low\*4/low*6/' -e 's/beat\*24/beat*40/' \
    -e '/^track pad/a\    [a3 c4 e4]/1 [f3 a3 c4] [c4 e4 g4] [g3 b3 d4] [a3 c4 e4]/1 [f3 a3 c4] [c4 e4 g4] [g3 b3 d4]' \
    "$here/scores/evening.txt" > "$work/minute.txt"
grep -v '^effect' "$work/minute.txt" > "$work/dry.txt"
sed -e '/^track bass/,$d' "$work/minute.txt" > "$work/lead.txt"

if [ "${1:-}" = "--profile" ]; then
    "$pst" release --profile "$here/Synth.pst" -o "$work/synth"
    perf record -q -o "$work/perf.data" "$work/synth" "$work/minute.txt" -o "$work/out.wav" > /dev/null
    perf report -i "$work/perf.data" --stdio --no-children 2> /dev/null | grep -v '^#' | grep -v '^$' | head -n 25
    exit 0
fi

"$pst" release "$here/Synth.pst" -o "$work/synth"
best() {
    least=999999
    for _ in 1 2 3 4 5; do
        start=$(date +%s%N)
        "$@" > /dev/null
        took=$(( ($(date +%s%N) - start) / 1000000 ))
        [ "$took" -lt "$least" ] && least=$took
    done
    echo "$least"
}
"$work/synth" "$work/minute.txt" -o "$work/out.wav"
for score in minute dry lead; do
    echo "$score.txt: $(best "$work/synth" "$work/$score.txt" -o "$work/out.wav") ms"
done
echo "check minute.txt: $(best "$work/synth" check "$work/minute.txt") ms, info out.wav: $(best "$work/synth" info "$work/out.wav") ms"
