#!/bin/sh
# Measures how many requests a second the server answers, with keep-alive: a page that is
# rendered from Markdown at each request (/wiki/Home), the stylesheet (/style.css), which is
# only written, and a page of the API (/api/pages/Home), each over 1, 4 and 16 connections at
# once, by tools/Load.pst on this machine. 20,000 requests each; the best of three. The pages
# are a copy of pages/ in a temporary directory, taken away at the end.
#
# `$PST` is the compiler, else ../../build/pst.
set -eu
here=$(cd "$(dirname "$0")" && pwd)
pst=${PST:-$here/../../build/pst}
work=$(mktemp -d)
trap 'kill -INT $(cat "$work/pid") 2>/dev/null; rm -rf "$work"' EXIT

"$pst" release "$here/Wiki.pst" -o "$work/wiki"
"$pst" release "$here/tools/Load.pst" -o "$work/load"
cp -r "$here/pages" "$work/pages"
(cd "$work" && ./wiki serve pages --port 0 --quiet > served.txt & echo $! > "$work/pid")
for _ in 1 2 3 4 5 6 7 8 9 10; do grep -q Serving "$work/served.txt" 2>/dev/null && break; sleep 0.2; done
port=$(sed -n 's/.*127.0.0.1:\([0-9]*\).*/\1/p' "$work/served.txt")

for target in /wiki/Home /style.css /api/pages/Home; do
    for connections in 1 4 16; do
        best=0
        for _ in 1 2 3; do
            rate=$("$work/load" "$port" "$target" "$connections" $((20000 / connections)) | sed 's/.*: \([0-9]*\) a second/\1/')
            [ "$rate" -gt "$best" ] && best=$rate
        done
        echo "$target, $connections connections: $best a second"
    done
done
