"""Compile the add-on for one Minecraft version and keep the log."""
import json, os, re, shutil, subprocess, sys, urllib.parse, urllib.request

mc = os.environ["MC"]

def get(url):
    request = urllib.request.Request(url, headers={"User-Agent": "atib7/flashback-essentials-port"})
    with urllib.request.urlopen(request) as response:
        return response.read().decode()

yarn = json.loads(get(f"https://meta.fabricmc.net/v2/versions/yarn/{mc}"))[0]["version"]
listing = get("https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/maven-metadata.xml")
fabric_api = [v for v in re.findall(r"<version>([^<]+)</version>", listing) if v.endswith("+" + mc)][-1]
query = urllib.parse.urlencode({"game_versions": json.dumps([mc]), "loaders": '["fabric"]'})
flashback = max(json.loads(get(f"https://api.modrinth.com/v2/project/flashback/version?{query}")),
                key=lambda r: r["date_published"])["id"]
if mc != "1.21.11":
    subprocess.check_call([sys.executable, "ci/port.py", mc])
# Each jar is for exactly one release.
meta = "src/main/resources/fabric.mod.json"
with open(meta) as file:
    data = json.load(file)
data["depends"]["minecraft"] = mc
with open(meta, "w") as file:
    json.dump(data, file, indent=2)
args = [f"-Pmc={mc}", f"-Pyarn={yarn}", f"-PfabricApi={fabric_api}", f"-Pflashback={flashback}"]
with open("gradle-args.txt", "w") as file:
    file.write(" ".join(args))
sys.exit(subprocess.call(["bash", "./gradlew", "build", "--no-daemon", "--console=plain", *args]))
