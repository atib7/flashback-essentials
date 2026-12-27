"""Dump Flashback's members for one Minecraft version; on 1.21.11 also decompile the add-on."""
import json, os, pathlib, re, subprocess, urllib.parse, urllib.request, zipfile

mc = os.environ["MC"]
out = pathlib.Path("out") / mc
out.mkdir(parents=True, exist_ok=True)

def get(url):
    request = urllib.request.Request(url, headers={"User-Agent": "atib7/flashback-essentials-port"})
    with urllib.request.urlopen(request) as response:
        return response.read()

yarn = json.loads(get(f"https://meta.fabricmc.net/v2/versions/yarn/{mc}"))[0]["version"]
listing = get("https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/maven-metadata.xml").decode()
fabric_api = [v for v in re.findall(r"<version>([^<]+)</version>", listing) if v.endswith("+" + mc)][-1]
query = urllib.parse.urlencode({"game_versions": json.dumps([mc]), "loaders": '["fabric"]'})
releases = json.loads(get(f"https://api.modrinth.com/v2/project/flashback/version?{query}"))
flashback = max(releases, key=lambda r: r["date_published"])
(out / "versions.txt").write_text(f"yarn={yarn}\nfabricApi={fabric_api}\nflashback={flashback['id']} ({flashback['version_number']})\n")

decompile = mc == "1.21.11"
args = [f"-Pmc={mc}", f"-Pyarn={yarn}", f"-PfabricApi={fabric_api}", f"-Pflashback={flashback['id']}"]
if decompile:
    args.append("-Pdecompile=true")
result = subprocess.run(["bash", "./gradlew", "printClasspath", "--no-daemon", "--console=plain", *args],
                        capture_output=True, text=True)
(out / "gradle.log").write_text(result.stdout + result.stderr)
result.check_returncode()
classpath = [line[3:] for line in result.stdout.splitlines() if line.startswith("CP ")]
(out / "classpath.txt").write_text("\n".join(pathlib.Path(p).name for p in classpath))

def find(word):
    hits = [p for p in classpath if word in pathlib.Path(p).name.lower() and p.endswith(".jar")]
    if len(hits) != 1:
        raise SystemExit(f"expected one {word} jar, got {hits}")
    return hits[0]

addon = find("essentials") if decompile else None
remapped = [p for p in classpath if "flashback" in pathlib.Path(p).name.lower() and p != addon]
if len(remapped) != 1:
    raise SystemExit(f"expected one Flashback jar, got {remapped}")
with zipfile.ZipFile(remapped[0]) as jar:
    classes = sorted(n[:-6] for n in jar.namelist() if n.startswith("com/moulberry/flashback/") and n.endswith(".class"))
    nested = [n for n in jar.namelist() if n.endswith(".jar")]
    (out / "nested.txt").write_text("\n".join(nested))
dump = subprocess.run(["javap", "-p", "-s", "-cp", remapped[0], *classes], capture_output=True, text=True, check=True)
(out / "flashback-api.txt").write_text(dump.stdout)

if decompile:
    pathlib.Path("vineflower.jar").write_bytes(get(
        "https://repo1.maven.org/maven2/org/vineflower/vineflower/1.11.1/vineflower-1.11.1.jar"))
    libs = [f"-e={p}" for p in classpath if p != addon and p.endswith(".jar")]
    subprocess.run(["java", "-jar", "vineflower.jar", *libs, addon, str(out / "src")], check=True,
                   stdout=subprocess.DEVNULL)
