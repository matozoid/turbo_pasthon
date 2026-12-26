# r1.sh SEED N STEP: wraps, builds in debug and release, runs with failing checks
i=$1; T=${4:-8}; P=../calm/build/pst; d=rp
[ -f $d/Random$i.pst ] || timeout 10 ./rnd /bin/false $i 1 $d </dev/null >/dev/null 2>&1
python3 wrap.py $d/Random$i.pst $d/W$i.pst $2 2>/dev/null || { echo "$i skipped"; exit; }
for m in release build; do
o=$d/W$i.$m
PST_CALM_STEP=$3 PST_CALM=faults $P $m $d/W$i.pst -o $o </dev/null >/dev/null 2>$o.log || { echo "$i $m NOT BUILT: $(head -c 200 $o.log)"; continue; }
timeout $T $o >$o.out 2>$o.err </dev/null; e=$?
echo "$i $m exit $e; $(grep -a -m1 '^caught' $o.err) | $(grep -a -v '^caught' $o.err | grep -a -v '^$' | head -3 | tr '\n' ' ' | cut -c1-200)"
rm -f $o.out
done
