"""The symbols `pst index` gives for Decls.pst, one per line, without locations."""
import json
import sys

for s in json.load(sys.stdin)["symbols"]:
    if s.get("location", {}).get("file") == "Decls.pst":
        del s["location"]
        del s["id"]
        print(json.dumps(s, separators=(",", ":")))
