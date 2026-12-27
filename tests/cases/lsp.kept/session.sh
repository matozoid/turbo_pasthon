# Each file is written only when the server has answered what came before it.
helper() { printf 'unit Helper\n\nexport function given(): %s\n    return %s\n' "$2" "$3" > $1; }
part() { sed "s|DIR|$PWD|g" part$1.jsonl | ./frames; }
answered() { until grep -q "\"id\":$1," out; do sleep 0.05; done; }
part 1; answered 3; helper Helper.pst Integer 1; part 2; answered 5; helper Helper.pst Boolean true; part 3; answered 6; part 4
