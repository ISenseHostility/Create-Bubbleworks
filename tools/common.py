"""What the two test scripts share: the jars there are, and a Minecraft server that can be talked to."""

import json
import os
import re
import subprocess
import threading
import time
import tomllib
import urllib.parse
import urllib.request
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
WORK = ROOT / "build" / "test"
AGENT = {"User-Agent": "minecraft-mod-tests"}


class Target:
    """One jar on one loader. `since` is the first release that had this jar."""

    def __init__(self, name, folder, mc, loader, java, build, jar, client, server, create, api=False, since="1.2.0"):
        self.name, self.folder, self.mc, self.loader, self.java = name, folder, mc, loader, java
        self.build, self.jar, self.client, self.server = build, jar, client, server
        self.create, self.api, self.since = create, api, since

    def jar_path(self, root, version):
        return root / self.folder / (self.jar + f"-{version}.jar")


def fabric_26(label, mc):
    pmc = f"-Pmc={mc}"
    return Target(f"fabric-{label}", "26.x", label, "fabric", 25, [":fabric:build", pmc],
                  f"fabric/build/libs/create-bubbleworks-fabric-{label}", [":fabric:runClient", pmc],
                  [":fabric:runServer", pmc], "create-fly", api=True)


def neoforge_26(label, mc):
    pmc = f"-Pmc={mc}"
    return Target(f"neoforge-{label}", "26.x", label, "neoforge", 25, [":neoforge:build", pmc],
                  f"neoforge/build/libs/create-bubbleworks-neoforge-{label}", [":neoforge:runClient", pmc],
                  [":neoforge:runServer", pmc], "create-adapted", since="1.4.0")


TARGETS = [
    fabric_26("26.3", "26.3"),
    fabric_26("26.2", "26.2"),
    fabric_26("26.1.2", "26.1"),
    neoforge_26("26.3", "26.3"),
    neoforge_26("26.2", "26.2"),
    neoforge_26("26.1.2", "26.1"),
    Target("neoforge-1.21.1", "1.21.1", "1.21.1", "neoforge", 21, [":neoforge:build"],
           "neoforge/build/libs/create-bubbleworks-neoforge-1.21.1", [":neoforge:runClient"], [":neoforge:runServer"],
           "create"),
    Target("fabric-1.21.1", "1.21.1", "1.21.1", "fabric", 21, [":fabric:build"],
           "fabric/build/libs/create-bubbleworks-fabric-1.21.1", [":fabric:runClient"], [":fabric:runServer"],
           "create-refabricated", api=True, since="1.3.0"),
    Target("forge-1.20.1", "1.20.1", "1.20.1", "forge", 17, [":forge:build"],
           "forge/build/libs/create-bubbleworks-forge-1.20.1", [":forge:runClient"], [":forge:runServer"], "create"),
    # The same jar as the one above
    Target("neoforge-1.20.1", "1.20.1", "1.20.1", "neoforge", 17, [":forge:build"],
           "forge/build/libs/create-bubbleworks-forge-1.20.1", [":forge:runClient", "-Pneoforge"],
           [":forge:runServer", "-Pneoforge"], "create"),
    Target("fabric-1.20.1", "1.20.1", "1.20.1", "fabric", 17, [":fabric:build"],
           "fabric/build/libs/create-bubbleworks-fabric-1.20.1", [":fabric:runClient"], [":fabric:runServer"],
           "create-fabric", api=True),
]


def pick_targets(only):
    if not only:
        return TARGETS
    known = {target.name: target for target in TARGETS}
    unknown = [name for name in only if name not in known]
    if unknown:
        raise SystemExit(f"Unknown: {', '.join(unknown)}. Pick from: {', '.join(known)}")
    return [known[name] for name in only]


def mod_version(root=ROOT):
    return re.search(r"^mod_version=(.+)$", (root / "mod.properties").read_text(), re.M)[1].strip()


def version_key(version):
    return tuple(int(n) for n in re.findall(r"\d+", version))


def java_home(version):
    for home in sorted(Path("/usr/lib/jvm").glob(f"*{version}*")):
        if (home / "bin" / "javac").exists():
            return home
    raise SystemExit(f"Java {version} isn't installed in /usr/lib/jvm")


def gradle_env(target):
    # 1.20.1 is compiled for Java 17, but Gradle itself needs a newer one
    return {**os.environ, "JAVA_HOME": str(java_home(25 if target.java == 25 else 21))}


# Downloads

def fetch(url, tries=4):
    for attempt in range(tries):
        try:
            with urllib.request.urlopen(urllib.request.Request(url, headers=AGENT), timeout=120) as response:
                return response.read()
        except OSError:
            if attempt == tries - 1:
                raise
            time.sleep(60 * (attempt + 1))


def download(url, path):
    if not path.exists():
        path.parent.mkdir(parents=True, exist_ok=True)
        part = path.with_name(path.name + ".part")
        part.write_bytes(fetch(url))
        part.rename(path)
    return path


def modrinth(project, target):
    """The files of a mod for this Minecraft version and loader, newest first."""
    query = urllib.parse.urlencode({"game_versions": json.dumps([target.mc]), "loaders": json.dumps([target.loader])})
    versions = json.loads(fetch(f"https://api.modrinth.com/v2/project/{project}/version?{query}"))
    for version in sorted(versions, key=lambda v: v["date_published"], reverse=True):
        file = next((f for f in version["files"] if f["primary"]), version["files"][0])
        yield download(file["url"], WORK / "downloads" / f"{target.mc}-{file['filename']}")


def refabricated(target):
    """Create Refabricated is only on GitHub, with a tag for every release."""
    address = "https://github.com/The-Refabricators/Create"
    tags = subprocess.run(["git", "ls-remote", "--tags", address], capture_output=True, text=True, check=True).stdout
    versions = set(re.findall(rf"refs/tags/v{re.escape(target.mc)}-([\d.]+)", tags))
    for version in sorted(versions, key=version_key, reverse=True):
        name = f"create-fabric-{target.mc}-{version}+mc{target.mc}.jar"
        yield download(f"{address}/releases/download/v{target.mc}-{version}/{name}", WORK / "downloads" / name)


def adapted(target):
    """Create: Adapted is only on CurseForge."""
    address = "https://www.curseforge.com/api/v1/mods/1651484/files"
    files = json.loads(fetch(f"{address}?pageIndex=0&pageSize=50&sort=dateCreated&sortDescending=true"
                             "&removeAlphas=false"))["data"]
    for file in files:
        if {target.mc, "NeoForge"} <= set(file["gameVersions"]):
            yield download(f"{address}/{file['id']}/download", WORK / "downloads" / file["fileName"])


def metadata(jar):
    """The mod ID, the version, and which versions of Create a jar accepts."""
    with zipfile.ZipFile(jar) as archive:
        names = archive.namelist()
        if "fabric.mod.json" in names:
            data = json.loads(archive.read("fabric.mod.json"), strict=False)
            return data["id"], data["version"], data.get("depends", {}).get("create")
        name = next(n for n in ("META-INF/neoforge.mods.toml", "META-INF/mods.toml") if n in names)
        data = tomllib.loads(archive.read(name).decode())
        mod = data["mods"][0]
        version = mod["version"]
        if version.startswith("$"):
            version = re.search(r"Implementation-Version: (\S+)", archive.read("META-INF/MANIFEST.MF").decode())[1]
        needs = [d for d in data.get("dependencies", {}).get(mod["modId"], []) if d["modId"] == "create"]
        return mod["modId"], version, needs[0]["versionRange"] if needs else None


def accepts(wanted, version):
    """Knows the ways that ranges are written in this mod: '>=6.0.9- <6.1', '[6.0.10,6.1.0)', and one with a suffix, as
    in '[6.0.11-adapted-1.31,6.1)'."""
    number = version_key(re.sub(r"[-+].*", "", version))
    maven = re.fullmatch(r"\[([^,]+),([^)]*)\)", wanted)
    if maven:
        low, high = maven.groups()
    else:
        low = re.search(r">=(\S+)", wanted)[1]
        high = re.search(r"<(\d\S*)", wanted)[1]
    return number >= version_key(re.sub(r"[-+].*", "", low)) and (not high or number < version_key(high))


def newest_create(target, jar):
    """The newest version of Create (or its port) that the jar accepts, because that's what players have."""
    wanted = metadata(jar)[2]
    sources = {"create-refabricated": refabricated, "create-adapted": adapted}
    source = sources.get(target.create, lambda t: modrinth(t.create, t))
    for candidate in source(target):
        version = metadata(candidate)[1]
        if accepts(wanted, version):
            return candidate, version
    raise RuntimeError(f"No version of {target.create} for {target.name} is in {wanted}")


# Values as the commands of the game print them

SNBT = re.compile(r"""\s*(?:([{}\[\]:,;])|"((?:\\.|[^"\\])*)"|'((?:\\.|[^'\\])*)'|([^\s{}\[\]:,;"']+))""")


def parse_snbt(text):
    tokens, at = [], 0
    while at < len(text.rstrip()):
        match = SNBT.match(text, at)
        punctuation, double, single, bare = match.groups()
        if punctuation:
            tokens.append(("mark", punctuation))
        elif bare is not None:
            tokens.append(("bare", bare))
        else:
            tokens.append(("text", double if double is not None else single))
        at = match.end()
    position = 0

    def value():
        nonlocal position
        kind, token = tokens[position]
        position += 1
        if kind == "text":
            return token
        if kind == "bare":
            number = re.fullmatch(r"(-?[\d.]+(?:[eE][-+]?\d+)?)[bBsSlLfFdD]?", token)
            if number:
                return float(number[1]) if re.search(r"[.eE]", number[1]) else int(number[1])
            return {"true": 1, "false": 0}.get(token, token)
        if token == "{":
            result = {}
            while tokens[position] != ("mark", "}"):
                key = tokens[position][1]
                position += 2
                result[key] = value()
                if tokens[position] == ("mark", ","):
                    position += 1
            position += 1
            return result
        result = []
        if tokens[position][0] == "bare" and tokens[position + 1] == ("mark", ";"):
            position += 2
        while tokens[position] != ("mark", "]"):
            result.append(value())
            if tokens[position] == ("mark", ","):
                position += 1
        position += 1
        return result

    return value()


# The server

class Failure(Exception):
    pass


class Server:
    """Runs a server, and types commands into its console."""

    running = []

    def __init__(self, command, folder, env, log):
        self.lines, self.marks, self.log = [], 0, log
        log.parent.mkdir(parents=True, exist_ok=True)
        self.process = subprocess.Popen(command, cwd=folder, env=env, stdin=subprocess.PIPE, stdout=subprocess.PIPE,
                                        stderr=subprocess.STDOUT, text=True, errors="replace", bufsize=1)
        Server.running.append(self)
        threading.Thread(target=self._read, daemon=True).start()

    def _read(self):
        with self.log.open("w") as log:
            for line in self.process.stdout:
                line = re.sub(r"\x1b\[[0-9;]*m", "", line.rstrip("\n"))
                log.write(line + "\n")
                log.flush()
                self.lines.append(line)

    def wait_for(self, pattern, limit, start=0):
        until = time.time() + limit
        while True:
            for index in range(start, len(self.lines)):
                if re.search(pattern, self.lines[index]):
                    return index
                start = index + 1
            if self.process.poll() is not None:
                time.sleep(1)
                if not any(re.search(pattern, line) for line in self.lines[start:]):
                    raise Failure(f"the server stopped, see {self.log}")
            if time.time() > until:
                raise Failure(f"waited {limit} seconds for {pattern!r}, see {self.log}")
            time.sleep(0.05)

    def wait_until_started(self, limit=900):
        self.wait_for(r"Done \([\d.,]+s\)!", limit)

    def run(self, *commands):
        """Runs commands, all in the same tick if possible, and returns what the server said."""
        self.marks += 1
        mark = f"finished-{self.marks}-"
        start = len(self.lines)
        self.process.stdin.write("".join(f"{command}\n" for command in commands) + f"say {mark}\n")
        self.process.stdin.flush()
        end = self.wait_for(re.escape(mark), 180, start)
        answer = self.lines[start:end]
        for line in answer:
            if "<--[HERE]" in line:
                raise Failure(f"the server doesn't understand a command: {line}")
        return [re.sub(r"^.*?(?:INFO|WARN|ERROR)\]?(?: \[[^\]]*\])?:? ?(?:\([^)]*\) )?(?:\[[^\]]*\]: ?)?", "", line)
                for line in answer]

    def try_run(self, *commands):
        """For commands that only some versions know."""
        for command in commands:
            try:
                self.run(command)
            except Failure as failure:
                if "understand" not in str(failure):
                    raise

    def data(self, what):
        """The data of a `block <x> <y> <z>` or `entity <selector>`, or None if there is none."""
        for line in self.run(f"data get {what}"):
            match = re.search(r"has the following (?:block|entity) data: (.*)$", line)
            if match:
                return parse_snbt(match[1])
        return None

    def count(self, selector):
        for line in self.run(f"execute if entity {selector}"):
            match = re.search(r"Test passed[.,]? [Cc]ount: (\d+)", line)
            if match:
                return int(match[1])
        return 0

    def is_block(self, pos, block):
        return any("Test passed" in line for line in self.run(f"execute if block {at(pos)} {block}"))

    def time(self):
        for line in self.run("time query gametime"):
            match = re.search(r"(\d+)", line.split("time is")[-1]) if "time is" in line else None
            if match:
                return int(match[1])
        raise Failure("the server doesn't tell the time")

    def until(self, what, check, limit=240):
        """Waits until the check gives something, and returns that. The limit is generous, for slow machines."""
        end = time.time() + limit
        while True:
            result = check()
            if result:
                return result
            if time.time() > end:
                raise Failure(f"waited {limit} seconds, but still not: {what}")
            time.sleep(0.25)

    def stop(self):
        if self.process.poll() is None:
            try:
                self.process.stdin.write("stop\n")
                self.process.stdin.flush()
                self.process.wait(300)
            except (OSError, subprocess.TimeoutExpired):
                self.kill()
                raise Failure(f"the server didn't stop, see {self.log}")

    def kill(self):
        if self.process.poll() is None:
            self.process.kill()
            self.process.wait()

    def complaints(self):
        """Errors and warnings about the mod, and crashes that it is a part of."""
        found = []
        for index, line in enumerate(self.lines):
            # The folder of the repository has the same name
            if re.search(r"\b(WARN|ERROR|FATAL)\b", line) and "bubbleworks" in line.replace(str(ROOT), "").lower():
                found.append(line)
            elif re.match(r"\s+at .*dev\.bubbleworks", line):
                found.append(self.lines[max(0, index - 1)].strip() + " <- " + line.strip())
        return found


def kill_all():
    """For a test that is stopped halfway."""
    for server in Server.running:
        server.kill()


def at(pos):
    return " ".join(str(n) for n in pos)


def server_files(folder, port):
    """The settings for a flat, empty world that keeps running without players."""
    folder.mkdir(parents=True, exist_ok=True)
    (folder / "eula.txt").write_text("eula=true\n")
    (folder / "server.properties").write_text("\n".join([
        f"server-port={port}", "online-mode=false", "enforce-secure-profile=false", "spawn-protection=0",
        "white-list=false", "pause-when-empty-seconds=0", "level-type=minecraft\\:flat", "generate-structures=false",
        "spawn-monsters=false",
        "difficulty=easy", "gamemode=survival", "view-distance=6",
        "simulation-distance=6", "max-tick-time=-1", "sync-chunk-writes=false", "allow-flight=true", ""]))


def calm_world(server, size=95):
    """No weather, night or animals, and everything near the middle stays loaded."""
    server.try_run("gamerule doMobSpawning false", "gamerule doDaylightCycle false", "gamerule doWeatherCycle false",
                   "gamerule minecraft:spawn_mobs false", "gamerule minecraft:advance_time false",
                   "gamerule minecraft:advance_weather false")
    server.run("time set 6000", "weather clear", f"forceload add 0 0 {size} {size}")


# Reading a Bubbler, whichever version saved it

def soap(data, droplets):
    """Millibuckets of Soap in the data of a Bubbler."""
    amounts = []

    def look(value):
        if isinstance(value, dict):
            for key, inner in value.items():
                if key.lower() == "amount" and isinstance(inner, (int, float)):
                    amounts.append(inner)
                else:
                    look(inner)
        elif isinstance(value, list):
            for inner in value:
                look(inner)

    look({key: value for key, value in data.items() if "tank" in key.lower()})
    return max(amounts, default=0) // (81 if droplets else 1)


def stacks(data):
    """Every stack of items in there, as {item: number}."""
    found = {}

    def look(value):
        if isinstance(value, dict):
            count = value.get("count", value.get("Count", 1 if "Slot" in value else None))
            if isinstance(value.get("id"), str) and count is not None and "amount" not in value:
                # 1.20.1 saves an empty slot as 0 air
                if count:
                    found[value["id"]] = found.get(value["id"], 0) + count
                return
            for inner in value.values():
                look(inner)
        elif isinstance(value, list):
            for inner in value:
                look(inner)

    look(data or {})
    return found
