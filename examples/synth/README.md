# Synth

A synthesizer for the command line: it reads a score, a text file of notes, and renders it to a
WAV file through libsndfile. It is a sample of how a Pasthon program of some size is written
(#388 in `docs/issues.md`): about 2,450 lines in ten units, a quarter of them tests.

```
; four notes and a chord
tempo 96
master 0.5

instrument lead
    wave saw 0.6
    wave square 0.3 detune 7
    envelope 0.01 0.1 0.7 0.3
    filter lowpass 1800

pattern up  c4/8 e4 g4 c5

track lead pan -0.25
    up*2 [c4 e4 g4]/2

effect echo 0.25 0.4 0.3
effect reverb 0.6 0.2
```

## Running it

From this directory, with `pst` for `build/pst` of the repository:

```
pst release Synth.pst -o synth

./synth scores/evening.txt -o evening.wav
./synth scores/evening.txt -o evening.wav --rate 48000 --format pcm24 --seed 7
./synth check scores/evening.txt
./synth info evening.wav
```

- `synth SCORE` renders the score to a WAV file with two channels: `-o FILE` names it, and without
  it it is the score's name with `.wav`. `--rate HZ` is the sample rate, 44100 without it, and
  `--format` how a sample is stored: `pcm16`, `pcm24` or `float`. `--seed N` chooses the noise.
  The same score, rate and seed give the same file, byte for byte.
- It says how long the sound is and how loud its loudest sample. What is louder than a file
  holds is cut off, and it says how many samples were, and which `master` would fit.
- `synth check SCORE` reads the score and says what is in it.
- `synth info FILE...` says what a sound file is, as libsndfile reads it: its format, its length,
  its loudest sample, the chunks of a WAV file and its SHA-256.
- A mistake in a score is said with its place, `tune.txt:3:14: no instrument 'bass'`, and the
  status is 1.

It needs libsndfile to run (`libsndfile1`; the header that `Sndfile.pst` follows comes with
`libsndfile1-dev`), and is for Linux only: `Sndfile.pst` names no library for Windows.

## The score

A score is words, numbers and a few signs; line ends and indentation mean nothing, and `;` starts
a comment. Its parts, in any order:

| Part | Is |
|---|---|
| `tempo 96` | quarter notes in a minute, from 20 to 400; 120 without it |
| `master 0.5` | how loud the whole is, from 0 to 2 |
| `instrument NAME` and settings | a sound that tracks can play |
| `pattern NAME` and items | items under a name, for tracks and later patterns |
| `track INSTRUMENT` and items | one voice of the music; `pan -1` to `pan 1` puts it from left to right, `volume 0.8` makes it softer |
| `effect echo DELAY FEEDBACK MIX` | the whole again after DELAY seconds, FEEDBACK times as loud each time |
| `effect reverb SIZE MIX` | the whole in a room, from size 0 to 1 |

The effects work in the order in which they stand, each on what the one before it gives: an echo
after a reverb echoes the room too.

The settings of an instrument:

| Setting | Is |
|---|---|
| `wave saw 0.6 detune 7` | an oscillator: `sine`, `triangle`, `saw`, `square` or `noise`, its level, and how many cents beside the note it is; one or more |
| `envelope 0.01 0.1 0.7 0.3` | seconds to full level, seconds down to the sustain level, that level, and seconds to die away after the note |
| `filter lowpass 1800` | lets through what is below 1800 Hz; `highpass` what is above |
| `volume 0.8` | how loud the instrument is |

The items of a track or a pattern:

| Item | Is |
|---|---|
| `c4`, `f#3`, `eb5` | a note: its letter, `#` or `b`, and its octave; `c4` is middle C |
| `[c4 e4 g4]` | a chord |
| `r` | a rest |
| `/8`, `/4.` after one of those | its length: an eighth, a quarter and a half more. Without one it is as long as the item before, and a quarter at first |
| `up` | the items of the pattern `up` |
| `*3` after any item | three times |

## Testing it

```
pst test .
```

runs the `test` blocks of the units. The one in `Commands.pst` runs every file of `golden/`: scores
with command lines, `^^^`, the output that is expected, and `vvv`. A file without expectations gets
them written, and `REGENERATE_EXPECTATIONS=1 pst test Commands.pst` writes them all again. The
case `examples.synth` in `tests/cases` builds the program and runs it.

`./bench.sh` renders a minute of music and says how long that took; `./bench.sh --profile` says
where the time went. On an i5-6500 the minute takes 2.4 s.

## Where to look for what

| What | Where |
|---|---|
| an `external` block with `symbol`, C records (`SF_INFO`, `SF_FORMAT_INFO`) | `Sndfile.pst` |
| a C record of callbacks (`SF_VIRTUAL_IO`), C calling Pasthon, `handle` and `ofHandle` for its user data | `Sndfile.pst` (`onWrite`, `onSeek`, `createSoundInMemory`) |
| `unsafe` routines kept small and private: `addr`, `deref`, `cast`, memory from `malloc` | `Sndfile.pst` (`write`, `read`, `formatName`) |
| a resource record with a destroy hook, and a `close` beside it | `Sndfile.pst` (`SoundFile`) |
| an enum with fields, and finding a member by one | `Scores.pst` (`Waveform`, `Waveform.parse`), `Sndfile.pst` (`Encoding`) |
| a distinct type with a `toString` | `Scores.pst` (`Pitch`) |
| records with defaults, a union of records | `Scores.pst` (`Instrument`, `Item`) |
| a trait with fields, and a generic function that asks for it | `Tokens.pst` (`Located`, `failure`) |
| an iterator that can fail, read with `try for` | `Tokens.pst` (`next`), `Parsing.pst` (`parse`) |
| a recursive descent parser: `try`, procedures with `Err`, arms that leave, errors with line and column | `Parsing.pst` |
| own iterators, generic over where their items come from | `Generators.pst` (`Mixed[S]`, `Enveloped[S]`, `Filtered[S]`), `Effects.pst` |
| iterators put together with the dot, and the type that this gives | `Mixing.pst` (`Voice`, `voice`), `Rendering.pst` (`Rendition`, `rendition`) |
| `requires` for what a caller must have right | `Generators.pst` (`oscillator`, `at`), `Effects.pst`, `Sndfile.pst` (`write`) |
| `Math` (`sin`, `exp`, `ln`, `power`, `log10`), `Random` with a seed | `Generators.pst`, `Effects.pst`, `Scores.pst` (`frequency`), `Mixing.pst` |
| records in a list changed in place | `Effects.pst` (`Tank`), `Mixing.pst` (`next`) |
| a union of records with state, each changed where it is with `var` in the label | `Effects.pst` (`Sounding`, `process`) |
| an iterator whose counts are read after it, so a `while` and no `for` | `Rendering.pst` (`Blocks[S]`, `render`) |
| `Real32` for the samples of a file, `Real` for the sums | `Rendering.pst` (`sample`), `Sndfile.pst` |
| `Hashes`: a rendered file compared by its SHA-256 | `Rendering.pst` (the tests), `Commands.pst` (`describe`) |
| `Binary`: a reader for the chunks of a RIFF file, a writer in its test | `Riff.pst` |
| patterns in patterns: `Ok(Some(token))`, `Ok(None)` | `Tokens.pst` (the tests) |
| `Args` with arguments and subcommands in one command, `Snippets` for golden files | `Commands.pst`, `golden/` |
| tests against values worked out by hand | `Generators.pst`, `Effects.pst`, `Mixing.pst` |
