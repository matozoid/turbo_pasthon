#!/bin/sh
# Packs build/pst and the standard units into build/pst-linux-x86_64.tar.gz, which
# unpacks to `pst`, `version`, `units/`, `lib/` and `docs/writing-pasthon.md`, and the
# compiler built for Windows with the same files into build/pst-windows-x86_64.zip
# (`pst.exe`).

set -eu
cd "$(dirname "$0")/.."

rm -rf build/package build/pst-linux-x86_64.tar.gz build/pst-windows-x86_64.zip
mkdir -p build/package/units build/package/docs
cp build/pst build/package/pst
cp build/version build/package/version
cp std/*.pst std/version build/package/units/
cp -R lib build/package/lib
cp docs/writing-pasthon.md build/package/docs/
tar -czf build/pst-linux-x86_64.tar.gz -C build/package pst version units lib docs
echo "packed build/pst-linux-x86_64.tar.gz"

build/pst release compiler/Pst.pst --target windows -o build/package/pst.exe
(cd build/package && zip -qr ../pst-windows-x86_64.zip pst.exe version units lib docs)
echo "packed build/pst-windows-x86_64.zip"
