# Lumen

A path tracer: it renders a scene, described in a JSON file, to a PNG file. It is a sample of how a
Pasthon program that computes is written (#388 in `docs/issues.md`): about 1,650 lines in eleven
units and the program, with their tests, 590 more that `tools/Reflect` generated, and a twin in C to compare with.

A scene has a camera, materials by name, and shapes that name their material:

```json
{
    "camera": {"position": [0, 1.2, 5], "target": [0, 0.8, 0], "field_of_view": 45},
    "sky": [0.55, 0.7, 0.95],
    "materials": {
        "ground": {"Diffuse": {"color": [0.5, 0.5, 0.45]}},
        "steel": {"Metal": {"color": [0.8, 0.8, 0.85], "roughness": 0.1}},
        "glass": {"Glass": {"index": 1.5}},
        "lamp": {"Light": {"emission": [6, 6, 5]}}
    },
    "shapes": [
        {"Box": {"low": [-20, -1, -20], "high": [20, 0, 20], "material": "ground"}},
        {"Sphere": {"center": [0, 0.8, 0], "radius": 0.8, "material": "glass"}},
        {"Triangle": {"a": [-1.5, 3, -1], "b": [1.5, 3, -1], "c": [0, 3, 1], "material": "lamp"}}
    ]
}
```

## Running it

From this directory, with `pst` for `build/pst` of the repository:

```
pst release Lumen.pst -o lumen

./lumen scenes/tiny.json -o tiny.png
./lumen scenes/room.json -o room.png --size 640x480 --samples 256 --time
./lumen scenes/room.json -o room.png --seed 7 --jobs 2
./lumen --help
```

- `--samples N` is the number of paths of light that are followed for each pixel. A picture with
  few is grainy; four times as many halve the grain and take four times as long. `room.json` is lit
  by one small lamp, the hardest case: it wants hundreds.
- `--seed N` chooses the random numbers. The picture is rendered in tiles of 16 by 16 pixels, each a
  job with random numbers of its own, so a seed, a size and a number of samples always give the same
  pixels, whatever `--jobs` is. The program prints their SHA-256.
- `--budget MS` stops after that many milliseconds, with the tiles that are done by then.
- `--compare FILE` says how the picture differs from another PNG file of the same size.

It needs no library: the PNG file is written by `Png.pst`, with `Zlib` of `lib`, which is Pasthon too.

## Testing it

```
pst test .
```

runs the `test` blocks of the units. The case `examples.lumen` in `tests/cases` builds the program
and renders a small picture with one job and with several, in a debug and a release build: the
SHA-256 of the pixels is the same each time, and is what the case expects.

After a change of `Scenes.pst`, write `ScenesReflect.pst` again:

```
pst run ../../tools/Reflect.pst -- --pst ../../build/pst Scenes.pst
```

## The twin in C

`c/lumen.c` is the same program in C99: one file, one thread, each part named after the unit that
it follows. It does every sum in the same order, with the same random numbers, so it gives the same
pixels, bit for bit. Nothing had to be bent for that: `Real` is C's `double`, `Math` calls the same
libm, and `Random`'s generator (xoshiro256**) is ten lines of C. The C program is built with
`-ffp-contract=off`, so that gcc doesn't merge a product and a sum into one instruction that rounds
once.

```
./bench.sh [SCENE] [SIZE] [SAMPLES]
```

builds both, times them (the best of three runs) and compares the pictures. On an Intel i5-6500
(4 cores), 2026-12-20:

| | `room.json`, 320x240, 16 samples | `tiny.json`, 320x240, 16 samples |
|---|---|---|
| C, `gcc -O1` | 9,396 ms | 1,277 ms |
| Pasthon, `pst release`, 1 job | 16,844 ms | 2,262 ms |
| Pasthon, 4 jobs | 4,244 ms | 577 ms |

One job takes 1.8 times as long as C, and four jobs are 4.0 times as fast as one. Where the time of
one job goes (`pst release --profile`, then `perf record`): 29% in `span` of `Geometry.pst`, the
test of a ray against a block, which is what the C program spends most of its time on too; and 39%
in the runtime that counts, allocates and frees the small records of each step: the `Span` that
`span` gives, a `Ray`, a `Hit`, a `Bounce`, an `Option[Real]`. C has these on the stack. #400 in
`docs/issues.md` has the numbers.

## Where to look for what

| What | Where |
|---|---|
| a record with operators: `plus`, `minus`, `times` (three of them), `divide`, `negate` | `Vectors.pst` |
| an enum that a `for` goes over, and a `case` expression on it | `Vectors.pst` (`Axis`, `along`), `Geometry.pst` (`span`) |
| constant type parameters: `Matrix[Rows, Cols]`, `Array[T, N]`, `N` as a value | `Matrices.pst` |
| `elementAt` and `setElementAt` with two keys: `m[row, column]`, `image[x, y]` | `Matrices.pst`, `Images.pst` |
| generic operators whose types must fit: `Matrix[R, K] * Matrix[K, C]` | `Matrices.pst`, used in `Cameras.pst` (`lens`) |
| an alias for an array type, array literals | `Cameras.pst` (`Vec4`) |
| `requires` | `Matrices.pst`, `Geometry.pst` (`facet`), `Images.pst`, `Cameras.pst` |
| a union of shapes, taken apart with `case`; a private field so that only a maker makes the record | `Geometry.pst` (`Solid`, `Facet`) |
| an `if` expression without `else`, which gives an `Option` | `Geometry.pst` (`distanceAlong`), `Bvh.pst` (`nearest`) |
| a tree as a list of nodes that name each other by index, a `var` parameter in a recursion | `Bvh.pst` |
| `for` expressions with a condition | `Bvh.pst` (`grow`) |
| JSON read into records by `JsonCodec` and `Reflect`: unions, a map, defaults, `jsonKey`, an own `decode` for a distinct type | `Scenes.pst`, read in `Worlds.pst` (`parseWorld`) |
| a file's form turned into a checked value, with a `Result`; a `case` whose arm leaves; a procedure that can fail | `Worlds.pst` (`world`, `check`) |
| `Real32` | `Images.pst` (`Pixel`) |
| `Random`: a generator as a `var` parameter, a stream of its own for each tile | `Images.pst` (`tiles`), `Tracer.pst` |
| `Math` | `Tracer.pst`, `Cameras.pst`, `Images.pst` (`toByte`) |
| `stopping()` in a job that computes | `Tracer.pst` (`render`) |
| `jobs(atOnce:)`, a `sendable` parameter of an own routine, `wait` on jobs and a time, `stop()` | `Rendering.pst` (`renderTiles`) |
| `frozen let`, `coreCount()`, `Clock`, `Args`, `Hashes` (SHA-256) | `Lumen.pst` |
| `Binary` (big-endian numbers), `Hashes` (CRC-32), `Zlib`, an enum as a number in a file | `Png.pst` |

## What it had to work around

Each is a comment where it happens, with the number of its entry in `docs/issues.md`:

- a constant type argument can't be an expression, so a matrix holds an array of rows and not one
  `Array[Real, Rows * Cols]`; a field doesn't tell `filled` its length; an array whose length is a
  parameter has no text (#396): `Matrices.pst`;
- a trait that asks for `plus` and `times` can't be met by `Real` (#386), so a `Matrix` holds reals
  and not any `T`: `Matrices.pst`;
- `tools/Reflect` can't take a type of another unit with a `decode` of its own, or a default that
  names something of another unit (#398): `Triple` and the `Option`s in `Scenes.pst`;
- a constant can't say its type (#392): `bytes` in `Png.pst`;
- a list has no `slice` (#399): `part` in the tests of `Png.pst`.
