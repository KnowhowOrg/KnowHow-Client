"""Downloads the bundled mods for 26.3 from Modrinth into ./mods"""
import hashlib, json, sys, urllib.parse, urllib.request
from pathlib import Path

MODS = ["fabric-api", "sodium", "lithium", "ferrite-core", "entityculling",
        "immediatelyfast", "badoptimizations", "modmenu", "spatial-gui",
        "S1v2ASLQ",   # Freelook (hold Z)
        "4KS1JH7I"]   # Low Static Fire

def get(url):
    req = urllib.request.Request(url, headers={"User-Agent": "knowhow/1.0"})
    with urllib.request.urlopen(req) as r:
        return r.read()

out = Path("mods")
out.mkdir(exist_ok=True)
query = urllib.parse.urlencode(
    {"game_versions": '["26.3"]', "loaders": '["fabric"]'})
# Skip mods by name: python get_mods.py sodium 4KS1JH7I
todo, done = [m for m in MODS if m not in sys.argv[1:]], set()
while todo:
    mod = todo.pop(0)
    try:
        found = json.loads(get(
            f"https://api.modrinth.com/v2/project/{mod}/version?{query}"))
        if not found:
            print("No 26.3 build:", mod)
            continue
        v = next((x for x in found if x["version_type"] == "release"), found[0])
        if v["project_id"] in done:
            continue
        done.add(v["project_id"])
        f = next((x for x in v["files"] if x["primary"]), v["files"][0])
        data = get(f["url"])
        if hashlib.sha512(data).hexdigest() != f["hashes"]["sha512"]:
            print("Bad download, skipped:", mod)
            continue
        (out / f["filename"]).write_bytes(data)
        print("Got", f["filename"])
        todo += [d["project_id"] for d in v["dependencies"]
                 if d["dependency_type"] == "required" and d["project_id"]]
    except Exception as e:
        print("Failed:", mod, e)
