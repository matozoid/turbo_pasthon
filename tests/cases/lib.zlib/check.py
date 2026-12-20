"""Compares Zlib (through Pack.pst, built as ./pack) with the system's zlib, which
Python's zlib module and gzip/gunzip use, in both directions. Prints one line per data
set and check; a mismatch says what differs."""

import gzip
import os
import random
import struct
import subprocess
import sys
import zlib

PACK = "./pack"
WBITS = {"zlib": 15, "gzip": 31, "raw": -15}


def pack(*args):
    r = subprocess.run([PACK, *map(str, args)], capture_output=True, text=True)
    return r.returncode, r.stdout.strip()


def write(name, data):
    with open(name, "wb") as f:
        f.write(data)


def read(name):
    with open(name, "rb") as f:
        return f.read()


def ours_compress(data, level, fmt, piece=None):
    write("in", data)
    args = ["c", level, fmt, "in", "out"] + ([piece] if piece else [])
    code, out = pack(*args)
    assert code == 0, out
    return read("out")


def ours_decompress(data, fmt, piece=None, most=None):
    """The data decompressed, or the error's text."""
    write("in", data)
    args = ["d", fmt, "in", "out"]
    if piece or most:
        args.append(piece or len(data) + 1)
    if most:
        args.append(most)
    code, out = pack(*args)
    if code != 0:
        return out
    return read("out")


def text(n):
    rng = random.Random(1951)
    words = ("deflate inflate block stored fixed dynamic Huffman code length distance "
             "literal window match chain hash level zlib gzip member header trailer "
             "the a of to in and is that it for on with as").split()
    out = []
    size = 0
    while size < n:
        w = rng.choice(words) + rng.choice(" " * 12 + ",.\n")
        out.append(w)
        size += len(w)
    return "".join(out).encode()[:n]


def mixed(n):
    """Text, random runs, repeats and zeros, in turns: all kinds of blocks."""
    rng = random.Random(1950)
    out = bytearray()
    while len(out) < n:
        kind = rng.randrange(4)
        k = rng.randrange(100, 40000)
        if kind == 0:
            out += text(k)
        elif kind == 1:
            out += rng.randbytes(k)
        elif kind == 2:
            out += bytes([rng.randrange(256)]) * k
        else:
            start = rng.randrange(max(1, len(out)))
            out += (out[start:start + 300] or b"x") * (k // 300 + 1)
    return bytes(out[:n])


def fixed_block(literals, match):
    """A last block with the fixed codes (RFC 1951 §3.2.6): the literals, then the
    match (length 3 to 10, distance 1 to 4), then the end of the block."""
    bits = [1, 1, 0]

    def code(c, n):
        bits.extend((c >> i) & 1 for i in range(n - 1, -1, -1))
    for b in literals:
        code(0x30 + b, 8)
    length, distance = match
    code(length - 2, 7)
    code(distance - 1, 5)
    code(0, 7)
    bits.extend([0] * (-len(bits) % 8))
    return bytes(sum(b << k for k, b in enumerate(bits[i:i + 8])) for i in range(0, len(bits), 8))


rng = random.Random(1952)
SETS = [
    ("empty", b""),
    ("one byte", b"a"),
    ("few high bytes", bytes(range(130, 250, 6))),
    ("text", text(20000)),
    ("random", rng.randbytes(50000)),
    ("long repeat", b"abc" * 100000),
    ("zeros", bytes(300000)),
    ("over 64 KiB", mixed(70000)),
    ("over 1 MiB", mixed(1100000)),
]

failures = 0


def report(name, what, ok, detail=""):
    global failures
    if not ok:
        failures += 1
    print(f"{name}: {what}: {'ok' if ok else 'MISMATCH ' + detail}")


for name, data in SETS:
    big = len(data) > 100000
    # Ours compressed, the system's zlib decompressing it.
    good = True
    levels = [0, 1, 3, 4, 6, 9] if big else range(10)
    for fmt in ("zlib", "gzip", "raw"):
        for level in levels:
            packed = ours_compress(data, level, fmt)
            try:
                back = zlib.decompress(packed, WBITS[fmt])
            except zlib.error as e:
                report(name, f"ours at level {level}, {fmt}, read by zlib", False, str(e))
                good = False
                continue
            if back != data:
                report(name, f"ours at level {level}, {fmt}, read by zlib", False)
                good = False
    for piece in [7, 5000] if not big else [65536]:
        packed = ours_compress(data, 6, "gzip", piece)
        if zlib.decompress(packed, 31) != data:
            report(name, f"ours in pieces of {piece}", False)
            good = False
    report(name, "compressed by Zlib, decompressed by zlib", good)
    # The system's zlib compressing, ours decompressing.
    good = True
    variants = [(level, zlib.Z_DEFAULT_STRATEGY, 15) for level in (0, 1, 6, 9)]
    variants += [(6, zlib.Z_HUFFMAN_ONLY, 15), (6, zlib.Z_RLE, 15), (6, zlib.Z_FIXED, 15),
                 (9, zlib.Z_DEFAULT_STRATEGY, 9), (9, zlib.Z_FILTERED, 12)]
    for level, strategy, window in variants:
        for fmt in ("zlib", "gzip", "raw"):
            wbits = {"zlib": window, "gzip": window + 16, "raw": -window}[fmt]
            c = zlib.compressobj(level, zlib.DEFLATED, wbits, 8, strategy)
            packed = c.compress(data) + c.flush()
            for how in (fmt, "detect") if fmt != "raw" else (fmt,):
                back = ours_decompress(packed, how)
                if back != data:
                    report(name, f"zlib's level {level}, strategy {strategy}, window {window}, {fmt}, read as {how}", False, str(back)[:80])
                    good = False
    c = zlib.compressobj(6, zlib.DEFLATED, 15)
    packed = c.compress(data) + c.flush()
    for piece in ([1, 13, 1000] if len(data) < 30000 else [1000] if not big else [65536]):
        back = ours_decompress(packed, "zlib", piece)
        if back != data:
            report(name, f"read in pieces of {piece}", False, str(back)[:80])
            good = False
    # Flushes inside the stream: empty stored blocks and byte boundaries.
    c = zlib.compressobj(6, zlib.DEFLATED, 15)
    packed = b""
    for k in range(0, len(data), 30001):
        packed += c.compress(data[k:k + 30001]) + c.flush(zlib.Z_SYNC_FLUSH)
    packed += c.compress(b"") + c.flush(zlib.Z_FULL_FLUSH) + c.flush()
    if ours_decompress(packed, "zlib") != data:
        report(name, "zlib's flushed stream", False)
        good = False
    report(name, "compressed by zlib, decompressed by Zlib", good)

# Errors: corrupt, truncated and oversized data.
data = mixed(200000)
packed = zlib.compress(data, 6)
print("truncated:", ours_decompress(packed[:-10], "zlib"))
print("no trailer:", ours_decompress(packed[:-4], "zlib"))
print("cut header:", ours_decompress(packed[:1], "zlib"))
bad = bytearray(packed)
bad[-2] ^= 1
print("check:", ours_decompress(bytes(bad), "zlib"))
print("header:", ours_decompress(b"\x78\x9d" + packed[2:], "zlib"))
print("method:", ours_decompress(b"\x79\x18" + packed[2:], "zlib"))
print("window:", ours_decompress(b"\x88\x98" + packed[2:], "zlib"))
print("dictionary:", ours_decompress(b"\x78\xbb" + packed[2:], "zlib"))
print("block type:", ours_decompress(b"\x78\x9c\x07\x00", "zlib"))
print("stored lengths:", ours_decompress(b"\x78\x9c\x01\x05\x00\xfa\xfe" + b"x" * 5, "zlib"))
print("too far:", ours_decompress(fixed_block([0x61], (3, 2)), "raw"))
print("trailing:", ours_decompress(packed + b"xyz", "zlib"))
print("too large:", ours_decompress(packed, "zlib", most=100000))
print("just fits:", len(ours_decompress(packed, "zlib", most=200000)))
g = gzip.compress(data, mtime=0)
bad = bytearray(g)
bad[-1] ^= 1
print("gzip length:", ours_decompress(bytes(bad), "gzip"))
bad = bytearray(g)
bad[-6] ^= 1
print("gzip crc:", ours_decompress(bytes(bad), "gzip"))
print("gzip flags:", ours_decompress(g[:3] + b"\xe0" + g[4:], "gzip"))
print("gzip trailing garbage:", ours_decompress(g + b"junk", "gzip"))
corrupt = 0
for seed in range(40):
    r = random.Random(seed)
    bad = bytearray(packed)
    for _ in range(3):
        bad[r.randrange(2, len(bad))] = r.randrange(256)
    back = ours_decompress(bytes(bad), "zlib")
    if not (isinstance(back, str) and back.startswith("error: ")):
        corrupt += 1
print("random corruptions not found:", corrupt)

# gzip headers with every field (RFC 1952 §2.3), and members one after the other.
body = zlib.compressobj(9, zlib.DEFLATED, -15)
deflated = body.compress(b"fields") + body.flush()
header = b"\x1f\x8b\x08" + bytes([4 | 8 | 16 | 2]) + b"\0\0\0\0\0\3"
header += struct.pack("<H", 5) + b"extra" + b"name.txt\0" + b"a comment\0"
header += struct.pack("<H", zlib.crc32(header) & 0xFFFF)
member = header + deflated + struct.pack("<II", zlib.crc32(b"fields"), 6)
print("all fields:", ours_decompress(member, "gzip"))
print("header crc:", ours_decompress(member[:-len(deflated) - 10] + b"\0\0" + member[-len(deflated) - 8:], "gzip"))
print("two members:", ours_decompress(member + gzip.compress(b" and more"), "detect"))
print("two members in pieces:", ours_decompress(member + gzip.compress(b" and more"), "gzip", piece=3))

# gzip files: written by `gzip -9` and read back, written by Zlib and read by gunzip.
for name, data in SETS:
    write("file", data)
    subprocess.run(["gzip", "-9", "-f", "-k", "file"], check=True)
    code, out = pack("gunz", "file.gz", "back")
    a = code == 0 and read("back") == data
    code, out = pack("gunzParts", "file.gz", "back")
    b = code == 0 and read("back") == data
    for level in (1, 6, 9):
        code, out = pack("gz", level, "file", "ours.gz")
        r = subprocess.run(["gunzip", "-c", "ours.gz"], capture_output=True)
        b = b and code == 0 and r.returncode == 0 and r.stdout == data
    report(name, "gzip -9 read by Zlib, Zlib's files read by gunzip", a and b)
os.remove("file.gz")
write("plain", b"not gzip at all")
print("plain file:", pack("gunz", "plain", "back"), read("back"))
subprocess.run("gzip -c file > two.gz; gzip -c plain >> two.gz; printf garbage >> two.gz", shell=True, check=True)
code, out = pack("gunz", "two.gz", "back")
print("members and garbage:", code, read("back") == SETS[-1][1] + b"not gzip at all")
subprocess.run("gzip -c plain > long.gz; head -c 200000 file >> long.gz", shell=True, check=True)
code, out = pack("gunz", "long.gz", "back")
print("long garbage:", code, read("back") == b"not gzip at all")
write("short.gz", read("two.gz")[:5000])
print("short file:", pack("gunz", "short.gz", "back"))
print("missing file:", pack("gunz", "missing.gz", "back"))
sys.exit(1 if failures else 0)
