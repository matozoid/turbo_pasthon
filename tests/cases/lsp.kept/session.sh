helper() { printf 'unit Helper\n\nexport function given(): %s\n    return %s\n' "$2" "$3" > $1; }
part() { sed "s|DIR|$PWD|g" part$1.jsonl | ./frames; sleep 0.5; }
part 1; helper Helper.pst Integer 1; part 2; helper Helper.pst Boolean true; part 3; part 4
