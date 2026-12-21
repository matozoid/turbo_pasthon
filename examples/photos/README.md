# Photos

A photo catalogue: the Exif of JPEG files in a SQLite database, a GTK window with a grid of
thumbnails by the time they were taken, and contact sheets in PDF. It is a sample of how a
Pasthon program of some size is written (#388 in `docs/issues.md`): about 2,000 lines in thirteen
units, a quarter of them tests.

## Running it

From this directory, with `pst` for `build/pst` of the repository:

```
pst release Photos.pst -o photos
pst run MakePhotos.pst -- library 200      # 200 small photos with Exif, if you have none

./photos import library
./photos list camera:canon from:2023-03
./photos show
./photos sheet --out sheet.pdf beach from:2024
```

- `photos import DIRECTORY` walks the directory tree and brings each JPEG into the catalogue:
  when it was taken, the camera, the size, the orientation and the place, from its Exif (with
  gexiv2), and a SHA-256 hash of its bytes. A second import reads only the files whose size or
  time changed, and finds a moved or renamed file by its hash: the row follows the file. A file
  with the bytes of another that is still there is a duplicate. It says what it did:

  ```
  40 photos: 0 new, 1 changed, 37 unchanged, 1 moved, 1 duplicates
  moved: 2023-01/IMG_0001.jpg -> older/first.jpg
  duplicate: copy.jpg of 2023-01/IMG_0002.jpg
  missing: 2023-01/IMG_0004.jpg
  ```

- `photos list [QUERY]` writes what a query finds, a photo a line; `photos duplicates` the
  photos that are there more than once.
- `photos show [QUERY]` opens the window: a search box, the grid, and beside it what the selected
  photo's Exif says. The arrows, Page Up and Down, Home and End move; a click selects; `/` or
  Ctrl+F goes to the search box, Enter back to the grid; Ctrl+Q closes. `--timing` closes it
  once every thumbnail is shown, and says how long that took.
- `photos sheet --out FILE [QUERY]` writes a contact sheet: twenty thumbnails to an A4 page,
  with their names, dates and cameras.
- `--catalog FILE` (`-c`) names the catalogue; it is `photos.db` in the current directory without
  it.

A query is words that the file's name holds, and keys: `camera:TEXT` (the maker or the model
holds it), `from:DATE` and `to:DATE`, a date being a year, a month or a day (`2024`, `2024-05`,
`2024-05-17`). Words in double quotes go together: `camera:"EOS 80D"`.

What it doesn't do: other formats than JPEG (Exiv2 reads them, but the size comes from the JPEG
frame header), editing tags, albums, and a larger view of a photo.

## Where to look for what

| What | Where |
|---|---|
| `Gtk`: a window of a search entry, a canvas and labels; its events, keys of the window and of the canvas | `Browser.pst` (`browser`, `handle`, `keyPressed`) |
| a worker beside the window: thumbnails asked for with `send`, read with `ready()`, and `wait` on the window's source and the worker's | `Browser.pst` (`load`, `turn`, `takeThumbnails`), `Thumbnails.pst` (`makeThumbnails`) |
| `Cairo`: the grid drawn on a surface and presented in the canvas; the pages of a PDF file | `Browser.pst` (`draw`), `Sheets.pst` (`writeSheet`, `drawPage`) |
| jobs, one per core, for the thumbnails of a page, and four at once for reading files to import | `Sheets.pst` (`thumbnailsOf`), `Catalogs.pst` (`importDirectory`) |
| `Sqlite`: a schema with its version in `user_version`, parameters, a transaction, `LIKE` with `ESCAPE` | `Catalogs.pst` |
| `Gexiv2`: the tags of a photo read from bytes | `Exif.pst` (`readFacts`) |
| `Files`' `walk` through a directory tree | `Catalogs.pst` (`jpegsBelow`) |
| `Hashes`: SHA-256 to find moved files and duplicates | `Catalogs.pst` (`hashAndFacts`, `store`) |
| `Binary`: a JPEG's frame header read, and an Exif segment written (a TIFF header and three directories of tags) | `Exif.pst` (`frameSize`), `SamplePhotos.pst` (`tiff`, `directory`) |
| `Time`: dates of a query, the time a photo was taken, written in several patterns | `Queries.pst` (`dayOf`), `Browser.pst` (`select`), `Captions.pst` |
| error unions in a union, and nested patterns that take them apart: `Err(FileError(e))`, `Err(CatalogError(e))` | `Catalogs.pst` (`ImportError`, `importDirectory`) |
| a union of errors of a parser, each a record, with its own `toString` | `Queries.pst` (`QueryError`) |
| typed constants: a `Map` from keys to moves, a `Set` of extensions, a `BitSet[Byte]`, bytes | `Grids.pst` (`Moves`), `Catalogs.pst` (`Extensions`), `Exif.pst` |
| `compare` of `System` on dates | `Queries.pst` (`Query.parse`) |
| an enum with fields: Exif's orientations, with their turns and a label | `Exif.pst` (`Orientation`), `Thumbnails.pst` (`upright`) |
| `external` C functions of a library that a lib unit lacks, a resource record that frees them | `SamplePhotos.pst` |
| `Args` with subcommands and an option of the program after them | `Photos.pst` |
| pure layout apart from the window, tested without one | `Grids.pst` |

## Tests

`xvfb-run -a pst test .` runs the tests of the units: the catalogue (its schema, an import, a
second one that finds nothing new, moved, copied, changed and removed files, queries), the Exif of
photos that the tests make (`SamplePhotos.pst`, with GdkPixbuf for the pixels and the Exif written
by hand), the query parser, the turning of thumbnails, a contact sheet of 25 photos, and the
window: it opens, shows the grid as the thumbnails come, selects by key and by mouse, searches and
closes. Without an X display the window's test has nothing to check. The case `examples.photos` of
`tests/cases` also runs the program on forty photos that it makes.

## Speed

`bench.sh` makes 1,000 photos of 96 by 64 pixels (900 bytes each) and times a release build on
them, on an i5-6500, best of three:

| What | ms |
|---|---|
| making the 1,000 photos (`MakePhotos`) | 170 |
| `import` into a new catalogue | 110 |
| `import` again, nothing changed | 30 |
| `show`: the first thumbnails drawn, from the window's start | 80 |
| `show`: all 1,000 thumbnails made and drawn | 500 |
| `sheet` of 50 pages | 1,500 |

The window's worker makes the thumbnails one after another; the first screen is there after the
first twenty or so. A contact sheet is drawn straight into the PDF file, its text as text and the
thumbnails as pictures: 50 pages are 690 kB. Most of its time is making the 1,000 thumbnails and
compressing them.
