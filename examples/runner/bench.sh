#!/bin/sh
# Times what the runner itself costs: 300 tasks that do nothing (`true`), in 10 layers of 30,
# each needing two tasks of the layer before, against `make` on a Makefile of the same graph,
# with one job and with four. Best of five, in milliseconds. The files are made in a temporary
# directory and taken away at the end.
#
# `$PST` is the compiler, else ../../build/pst.
set -eu
here=$(cd "$(dirname "$0")" && pwd)
pst=${PST:-$here/../../build/pst}
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT

"$pst" release "$here/Runner.pst" -o "$work/runner"

python3 - "$work" <<'PY'
import sys
work = sys.argv[1]
toml, make = [], ['.PHONY: all', 'all: ' + ' '.join(f't9_{i}' for i in range(30))]
for layer in range(10):
    for i in range(30):
        needs = [f't{layer - 1}_{i}', f't{layer - 1}_{(i + 1) % 30}'] if layer else []
        toml.append(f'[tasks.t{layer}_{i}]\nrun = "true"\nneeds = [{", ".join(chr(34) + n + chr(34) for n in needs)}]\n')
        make.append(f'.PHONY: t{layer}_{i}\nt{layer}_{i}: {" ".join(needs)}\n\t@true')
open(f'{work}/runner.toml', 'w').write('\n'.join(toml))
open(f'{work}/Makefile', 'w').write('\n'.join(make) + '\n')
# the same with a recipe that needs a shell, as the runner always starts one
open(f'{work}/Makefile.sh', 'w').write('\n'.join(make).replace('@true', '@true;') + '\n')
PY

cd "$work"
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
for jobs in 1 4; do
    echo "$jobs at once: runner $(best ./runner --jobs "$jobs") ms," \
        "make $(best make -j"$jobs") ms," \
        "make with a shell for each recipe $(best make -j"$jobs" -f Makefile.sh) ms"
done
echo "runner --dry-run: $(best ./runner --dry-run) ms, runner list: $(best ./runner list) ms"
