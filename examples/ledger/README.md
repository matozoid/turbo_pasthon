# Ledger

Double-entry bookkeeping in a text file, for the command line. It is a sample of how a Pasthon
program of some size is written (#388 in `docs/issues.md`): about 1,800 lines in ten units, with
their tests, and 620 more that `tools/Reflect` generated.

A journal holds dated entries, whose postings add up to nothing:

```
2026-01-05 * Corner Grocer
    Expenses:Food          23.40 EUR
    Assets:Checking
```

## Running it

From this directory, with `pst` for `build/pst` of the repository:

```
pst release Ledger.pst -o ledger

./ledger balance samples/household.journal --depth 1
./ledger register samples/household.journal Expenses --locale nl
./ledger import samples/statement.csv --rules samples/rules.toml
./ledger import samples/statement.xml --rules samples/rules.toml >> my.journal
./ledger help
```

- `balance FILE` shows what every account holds, and `register FILE [ACCOUNT]` the postings with a
  running total. Both take `--from DATE`, `--to DATE` and `--borders box|rounded|ascii|spaces`.
- `import STATEMENT --rules RULES.toml` reads a bank statement, a `.csv` file or a CAMT.053 `.xml`
  file, and writes an entry for each line. The account of the other side is that of the first rule
  whose regular expression matches. For a line that no rule matches you are asked at a terminal, or
  with `--ask`; otherwise it goes to `Expenses:Unknown`.
- `help` describes the journal and the rules file, and `--help` the command line.

It needs PCRE2's archive `libpcre2-8.a` to build (`libpcre2-dev`), and ICU 74 (`libicu74`) to run.
Nobody in `samples/` exists.

## Testing it

```
pst test .
```

runs the `test` blocks of the units. The one in `Commands.pst` runs every file of `golden/`: a
command line, `^^^`, the output that is expected, and `vvv`. A file without expectations gets them
written, and `REGENERATE_EXPECTATIONS=1 pst test Commands.pst` writes them all again. The case
`examples.ledger` in `tests/cases` builds the program and runs it.

After a change of `Camt.pst`, write `CamtReflect.pst` again:

```
pst run ../../tools/Reflect.pst -- Camt.pst
```

## Where to look for what

| What | Where |
|---|---|
| `BitSet[Byte]` constants with ranges, a lexer as an iterator that can fail (`try for`) | `Lexer.pst` |
| a distinct type with its own order and hash, a maker that checks (`parseAccount`) | `Accounts.pst` |
| a record with operators: `plus`, `minus`, `negate`, `compare`, `hash` | `Money.pst` |
| `Decimal` of `Numbers`, `SortedMap` in a record with a private field and a default | `Money.pst` (`Balance`) |
| a private field without a default, so that only a maker makes the record | `Journal.pst` (`Transaction`, `transaction`) |
| an enum with a field, and finding a member by it | `Journal.pst` (`Status`, `parseHeader`) |
| errors of several types in unions, converted by `try`; a union as a variant of another | `Journal.pst` (`EntryError`, `JournalError`, `LoadError`) |
| a procedure that can fail (`Err[...]`) | `Journal.pst` (`close`), `Commands.pst` (`mustBeAccount`) |
| `case` and `if` as expressions, with branches that leave | everywhere; `parseHeader` and `parseDraft` in `Journal.pst` |
| format widths (`{p.account:-AccountWidth}`), text blocks | `Journal.pst` (`toString`, the tests) |
| `Time`: dates read by ISO 8601 and by a pattern, compared | `Journal.pst`, `Statements.pst` (`csvLine`) |
| `SortedMap` and `SortedSet` | `Reports.pst` (`balances`), `Journal.pst` (`accounts`) |
| `Display` tables | `Reports.pst` |
| `Icu`: dates as a language writes them | `Reports.pst` (`dateText`) |
| `Toml`, `Pcre2` with a `BitSet` of flags, a `ref Regex` in a record | `Rules.pst` |
| `Csv`, a failing iterator in `try for` | `Statements.pst` (`parseCsvStatement`) |
| `XmlCodec` with `Reflect`: records for a document, `xmlName`, an own `decode` and `encode` | `Camt.pst`, read in `Statements.pst` (`parseCamtStatement`) |
| a function as a parameter, with a default | `Import.pst` (`Asker`, `importLines`) |
| `Args` with subcommands, `embed`, `Prompts`, `Terminal` | `Commands.pst` |
| `Snippets` for golden files | `Commands.pst` (`golden`), `golden/` |
| `linkStatic`, `halt` | `Ledger.pst` |

## What it had to work around

Each is a comment where it happens, with the number of its entry in `docs/issues.md`:

- the order of two texts has no routine that an own `compare` can pass on to (#389): `Accounts.pst`,
  `Money.pst`;
- a constant can't say that its value is a `BitSet` (#392): `bytes` in `Lexer.pst`;
- `XmlCodec` can't read an element with an attribute and text, the `<Amt Ccy="EUR">` of CAMT (#390):
  the currency is that of the account, in `Statements.pst`;
- a pattern can't hold a pattern (#348): `textAt` in `Rules.pst`.
