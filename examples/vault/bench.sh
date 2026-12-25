#!/bin/sh
# Times a backup of a tree of 300 MB that it makes: with one job and with a job for each
# core, then the same tree again, a check and a restore. The tree and the repositories are
# made in a temporary directory and taken away at the end.
#
# `$PST` is the compiler, else ../../build/pst.
set -eu
here=$(cd "$(dirname "$0")" && pwd)
pst=${PST:-$here/../../build/pst}
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT

"$pst" release "$here/Vault.pst" -o "$work/vault"

# 120 MB of bytes that don't compress, 120 MB of text in large files, 60 MB in 4000 small ones.
python3 - "$work/tree" "$here/../../docs/spec.md" <<'PY'
import os, random, sys
root, spec = sys.argv[1], open(sys.argv[2], 'rb').read()
rnd = random.Random(7)
for name in ('random', 'text', 'small'):
    os.makedirs(f'{root}/{name}')
for i in range(12):
    open(f'{root}/random/{i:02}.bin', 'wb').write(rnd.randbytes(10_000_000))
for i in range(12):
    with open(f'{root}/text/{i:02}.txt', 'wb') as f:
        n = 0
        while n < 10_000_000:
            a = rnd.randrange(len(spec) - 20000)
            piece = spec[a:a + rnd.randrange(2000, 20000)]
            f.write(piece)
            n += len(piece)
for i in range(4000):
    d = f'{root}/small/{i % 40:02}'
    os.makedirs(d, exist_ok=True)
    a = rnd.randrange(len(spec) - 15000)
    open(f'{d}/{i:04}.txt', 'wb').write(spec[a:a + 15000])
PY

cd "$work"
timed() {
    label=$1
    shift
    /usr/bin/time -f "$label: %e s elapsed, %U s user, %S s system, %M KB" "$@" > /dev/null
}
./vault init one > /dev/null
timed "backup, 1 job" ./vault backup one tree --name first --jobs 1
timed "the same tree again, 1 job" ./vault backup one tree --name second --jobs 1
./vault init all > /dev/null
timed "backup, $(nproc) jobs" ./vault backup all tree --name first
timed "verify" ./vault verify all
timed "restore" ./vault restore all first back
diff -r tree back && echo "the restored tree is the same"
timed "tar | gzip -6, for scale" sh -c 'tar cf - tree | gzip -6'
