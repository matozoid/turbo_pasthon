#!/bin/sh
# Builds the programs of tests/cases/build.windows and the compiler for Windows into
# directory $1, for the CI job that runs them on Windows itself (#34, step 5): run.sh
# runs them there.
set -e
out=$1
mkdir -p "$out"
here=$(dirname "$0")
cases=$here/../cases/build.windows
for p in Hello Ext Divide Deep Std Child Proc FilesTest Bytes Clocks Zones Wait; do
    build/pst build "$cases/$p.pst" --target windows -o "$out/$(echo "$p" | tr 'A-Z' 'a-z').exe" 2>/dev/null
done
# Threads, and messages between them (#355).
build/pst build "$cases/../build.threads/Main.pst" --target windows -o "$out/threads.exe" 2>/dev/null
build/pst build "$cases/../build.threads/Ends.pst" --target windows -o "$out/ends.exe" 2>/dev/null
build/pst build "$cases/../build.messages/Windows.pst" --target windows -o "$out/messages.exe" 2>/dev/null
# A connection in two threads (#355).
build/pst build "$cases/../build.duplicate/Server.pst" --target windows -o "$out/server.exe" 2>/dev/null
for p in Jobs Messages Waits Ends Stuck Long; do
    build/pst build "$cases/../build.workers/$p.pst" --target windows -o "$out/workers-$(echo "$p" | tr 'A-Z' 'a-z').exe" 2>/dev/null
done
# A panic that `calm` catches, and what runs as a program ends (#493).
for p in Back Hooks Many; do
    build/pst release "$cases/../build.calm/$p.pst" --target windows -o "$out/calm-$(echo "$p" | tr 'A-Z' 'a-z').exe" 2>/dev/null
done
# What only Windows itself runs as it should (Wine doesn't): its own programs here.
for p in Overflow Calm; do
    build/pst build "$here/$p.pst" --target windows -o "$out/$(echo "$p" | tr 'A-Z' 'a-z').exe" 2>/dev/null
done
# The compiler for Windows, with what it needs beside it, and its own source to build.
build/pst release compiler/Pst.pst --target windows -o "$out/pst.exe"
rm -rf "$out/units" "$out/lib" "$out/compiler"
cp -RL build/units "$out/units"
cp -RL lib "$out/lib"
cp -R compiler "$out/compiler"
mkdir -p "$out/std"
cp std/version "$out/std/"  # the compiler embeds it (#518)
cp "$cases/Hello.pst" "$out/"
cp "$here/run.sh" "$here/expected.out" "$out/"
