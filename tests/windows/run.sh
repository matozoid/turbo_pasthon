#!/bin/bash
# Runs the programs build.sh made, in the directory they are in: on Windows by CI's
# Git Bash, or elsewhere with RUN=wine. Prints what they write, for expected.out.
# Under Wine, start `wineserver -p` first: without a lasting wineserver every program
# takes seconds to start, and the wineserver the first one starts keeps the output
# pipe open, so a caller waiting for its end (Python's subprocess.run) hangs.
cd "$(dirname "$0")"
run() { $RUN "$@"; }
export LC_ALL=C.UTF-8
run ./hello.exe "two words" é; echo "exit $?"
run ./ext.exe; echo "exit $?"
run ./divide.exe; echo "exit $?"
run ./deep.exe 2>&1; echo "exit $?"
echo "Zoë" | PST_TEST_VAR="ünï" run ./std.exe; echo "exit $?"
printf 'first line\nsecond\n' > in.txt; PST_TEST_VAR=old run ./proc.exe; echo "exit $?"
for f in out.txt out2.txt err.txt cd.txt; do echo "$f:"; tr -d '\r' < $f; done
run ./filestest.exe; echo "exit $?"
printf 'a\0b\377\376\nend' | run ./bytes.exe copy | od -An -tx1
run ./bytes.exe mixed 2>&1 | od -An -c
printf 'head\n\0\377xyzw' | run ./bytes.exe lines 2>&1; echo "exit $?"
run ./clocks.exe; echo "exit $?"
run ./zones.exe; echo "exit $?"
run ./wait.exe; echo "exit $?"
# What Wine gets wrong: a stack overflow is the panic P0013, also in a thread.
run ./overflow.exe 2>&1; echo "exit $?"
run ./ends.exe overflow 2>&1; echo "exit $?"
run ./calm.exe 2>&1; echo "exit $?"
# Threads: what they share, how they end the program, and messages.
run ./threads.exe; echo "exit $?"
for how in panic leak foreign fine never each; do run ./ends.exe $how 2>&1; echo "exit $?"; done
run ./messages.exe; echo "exit $?"
# A server whose clients go to a worker, and a connection in two threads.
run ./server.exe 2>&1; echo "exit $?"
# Jobs and workers.
run ./workers-jobs.exe 2>&1; echo "exit $?"
run ./workers-messages.exe 2>&1; echo "exit $?"
run ./workers-waits.exe 2>&1; echo "exit $?"
for how in end halt panic inside job several "inner halt" sleep; do run ./workers-ends.exe "$how" 2>&1; echo "exit $?"; done
for how in close read ring last job constant fine; do run ./workers-stuck.exe $how 2>&1; echo "exit $?"; done
for seed in 1 2 3 4 5; do run ./workers-long.exe $seed 10 2>&1; echo "exit $?"; done
# `calm`, `defer` and `destroy`.
for how in inside caught halts; do WHAT=$how run ./calm-back.exe 2>&1; echo "exit $?"; done
for how in halt job panic; do WHAT=$how run ./calm-hooks.exe 2>&1; echo "exit $?"; done
run ./calm-many.exe 2>&1; echo "exit $?"
# The compiler on Windows: a program built and run, and the compiler built by itself,
# which must be the compiler that Linux built for Windows, byte for byte.
run ./pst.exe build Hello.pst 2>/dev/null; echo "build exit $?"
run ./Hello.exe x; echo "exit $?"
run ./pst.exe release compiler/Pst.pst -o pst2.exe; echo "self build exit $?"
cmp pst.exe pst2.exe && echo "pst.exe builds itself"
