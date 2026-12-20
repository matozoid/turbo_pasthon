#!/bin/sh
# Times the editor on a file of 10 MB (184,000 lines of words, some of them CJK, accented
# or emoji, and tabs): opening it, moving through it, searching it, typing in its middle
# and writing it. Each is a key file replayed with `edit --keys`, which makes the screen
# after each key as on a terminal; the times are of the whole run, best of three, in
# milliseconds, so the cost of a key is its run less the one that only opens and quits.
# vi (vim.tiny, in ex mode, which draws nothing) opens the file for comparison.
#
# `$PST` is the compiler, else ../../build/pst. The files are made in a temporary directory
# and taken away at the end.
set -eu
here=$(cd "$(dirname "$0")" && pwd)
pst=${PST:-$here/../../build/pst}
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT

"$pst" release "$here/Edit.pst" -o "$work/edit"

python3 - "$work" <<'PY'
import random, sys
work = sys.argv[1]
random.seed(7)
words = "the quick brown fox jumps over lazy dog editor buffer line cursor screen 中文 grüße naïve 😀 tab\tstop".split(" ")
lines, size = [], 0
while size < 10_000_000:
    line = " ".join(random.choice(words) for _ in range(random.randint(4, 14)))
    lines.append(line)
    size += len(line.encode()) + 1
open(f"{work}/big.txt", "w").write("\n".join(lines) + "\n")
keys = {
    "open": ":q<Enter>",
    "last": "G:q<Enter>",
    "pages": "<C-f>" * 1000 + ":q<Enter>",
    "lines": "j" * 10000 + ":q<Enter>",
    "words": "w" * 10000 + ":q<Enter>",
    "search": "/no such words<Enter>:q<Enter>",
    "middle": "92000Gix<Esc>:q!<Enter>",
    "typing": "92000Gi" + "x" * 1000 + "<Esc>:q!<Enter>",
    "undo": "92000Gi" + "x" * 1000 + "<Esc>u:q!<Enter>",
    "write": "92000Gix<Esc>:wq<Enter>",
}
for name, text in keys.items():
    open(f"{work}/{name}.keys", "w").write(text)
PY

cd "$work"
best() {
    least=999999
    for _ in 1 2 3; do
        cp big.txt file.txt
        start=$(date +%s%N)
        "$@" > /dev/null
        took=$(( ($(date +%s%N) - start) / 1000000 ))
        [ "$took" -lt "$least" ] && least=$took
    done
    echo "$least"
}
for k in open last pages lines words search middle typing undo write; do
    echo "$k: $(best ./edit --keys "$k.keys" file.txt) ms"
done
if [ -x /usr/bin/vim.tiny ]; then
    echo "vim.tiny -es, open and quit: $(best /usr/bin/vim.tiny -u NONE -i NONE -es -c q file.txt) ms"
fi
