#!/usr/bin/env python3
"""Puts the finished jars on real servers, together with the newest Create that they accept, and checks through the
console that a bubble line works, that nothing gets lost in a restart, and that worlds of the last release still work.

    python3 tools/test_jars.py --accept-eula                       every jar in build/libs
    python3 tools/test_jars.py --accept-eula --only fabric-26.3    only this one

Build the jars first. Downloads, worlds and logs are kept in build/test.
"""

import argparse
import concurrent.futures
import json
import os
import re
import shutil
import signal
import socket
import subprocess
import sys
import threading
import traceback

from common import (ROOT, TARGETS, WORK, Failure, Server, at, calm_world, download, fetch, gradle_env, java_home,
                    kill_all, metadata, mod_version, modrinth, newest_create, parse_snbt, pick_targets, server_files,
                    soap, stacks, version_key)

G = -60  # the first layer of air in a flat world
BUBBLER = "bubbleworks:mechanical_bubbler[axis=x]"
GLASS, STONE = "minecraft:glass", "minecraft:stone"
SWORD = "minecraft:wooden_sword"
LOAD = {"minecraft:cobblestone": 16, "minecraft:iron_ingot": 16, "minecraft:ender_pearl": 16}
KEPT_ITEM, KEPT_COUNT = "minecraft:emerald", 13
FLOATING_ITEM, FLOATING_COUNT = "minecraft:diamond", 21


# With two servers at a time, every line says which one it is about
CURRENT = threading.local()
BUILDING = threading.Lock()


def say(text):
    print(f"{CURRENT.name:16} {text}", flush=True)


# Setting up a server

def newest(url, pattern):
    versions = re.findall(r"<version>([^<]+)</version>", fetch(url).decode())
    return max((v for v in versions if re.fullmatch(pattern, v)), key=version_key)


def loader_command(target, folder):
    """Installs the newest loader and returns the command that starts it."""
    java = str(java_home(target.java) / "bin" / "java")
    if target.loader == "fabric":
        loaders = json.loads(fetch("https://meta.fabricmc.net/v2/versions/loader"))
        installers = json.loads(fetch("https://meta.fabricmc.net/v2/versions/installer"))
        loader = next(v["version"] for v in loaders if v["stable"])
        installer = next(v["version"] for v in installers if v["stable"])
        jar = download(f"https://meta.fabricmc.net/v2/versions/loader/{target.mc}/{loader}/{installer}/server/jar",
                       WORK / "downloads" / f"fabric-server-{target.mc}-{loader}.jar")
        shutil.copy(jar, folder / "server.jar")
        return [java, "-Xmx2G", "-jar", "server.jar", "nogui"], f"Fabric Loader {loader}"

    if target.name == "neoforge-1.20.1":
        base, version = "https://maven.neoforged.net/releases/net/neoforged/forge", "1.20.1-47.1.106"
    elif target.loader == "forge":
        base = "https://maven.minecraftforge.net/net/minecraftforge/forge"
        version = newest(f"{base}/maven-metadata.xml", re.escape(target.mc) + r"-[\d.]+")
    else:
        base = "https://maven.neoforged.net/releases/net/neoforged/neoforge"
        short = target.mc.removeprefix("1.") if target.mc.startswith("1.") else target.mc
        version = newest(f"{base}/maven-metadata.xml", re.escape(short) + r"\.[\d.]+(-beta)?")
    name = base.rsplit("/", 1)[1]
    installer = download(f"{base}/{version}/{name}-{version}-installer.jar",
                         WORK / "downloads" / f"{target.loader}-{version}-installer.jar")
    done = folder / f"installed-{version}"
    if not done.exists():
        for attempt in range(4):
            result = subprocess.run([java, "-jar", str(installer), "--installServer"], cwd=folder,
                                    capture_output=True, text=True)
            if result.returncode == 0:
                break
        else:
            raise Failure(f"could not install {target.loader} {version}:\n{result.stdout[-2000:]}")
        done.touch()
    arguments = next(path for path in folder.glob("libraries/**/unix_args.txt") if version in str(path))
    return [java, "-Xmx2G", f"@{arguments.relative_to(folder)}", "nogui"], f"{target.loader} {version}"


def free_port():
    with socket.socket() as s:
        s.bind(("127.0.0.1", 0))
        return s.getsockname()[1]


class Setup:
    def __init__(self, target, jar):
        self.target = target
        self.folder = WORK / "servers" / target.name
        self.folder.mkdir(parents=True, exist_ok=True)
        self.command, loader = loader_command(target, self.folder)
        create, version = newest_create(target, jar)
        self.mods = [create]
        if target.api:
            self.mods.append(next(modrinth("fabric-api", target)))
        self.droplets = target.loader == "fabric"
        self.starts = 0
        say(f"{loader}, Create {version}" + (f", {self.mods[1].name}" if target.api else ""))
        shutil.rmtree(self.folder / "world", ignore_errors=True)

    def start(self, jar):
        mods = self.folder / "mods"
        shutil.rmtree(mods, ignore_errors=True)
        mods.mkdir()
        for mod in [*self.mods, jar]:
            shutil.copy(mod, mods)
        server_files(self.folder, free_port())
        self.starts += 1
        server = Server(self.command, self.folder, os.environ, WORK / "logs" / f"{self.target.name}-{self.starts}.log")
        try:
            server.wait_until_started()
        except Failure:
            server.kill()
            raise
        return server


# Building things

def motor(server, x, y, z, rpm):
    """A creative motor west of a machine."""
    server.run(f"setblock {x} {y} {z} create:creative_motor[facing=east]{{ScrollValue:{rpm}}}")


def tank(server, setup, pos):
    return soap(server.data(f"block {at(pos)}") or {}, setup.droplets)


def full_bubbler(server, setup, pos):
    """A Bubbler that a Mechanical Pump fills from a pool of Soap."""
    x, y, z = pos
    pool = (x, y, z + 3)
    server.run(f"setblock {at(pos)} {BUBBLER}",
               f"fill {x - 1} {y} {z + 2} {x + 1} {y + 1} {z + 4} {STONE}",
               f"setblock {x} {y} {z + 1} create:mechanical_pump[facing=north]",
               f"setblock {x} {y} {z + 2} create:glass_fluid_pipe[axis=z]",
               f"setblock {at(pool)} bubbleworks:soap",
               f"setblock {x + 1} {y} {z + 1} create:cogwheel[axis=z]",
               f"fill {x + 1} {y} {z + 2} {x + 1} {y} {z + 2} minecraft:air",
               f"setblock {x + 1} {y} {z + 2} create:creative_motor[facing=north]{{ScrollValue:128}}")

    def filled():
        if not server.is_block(pool, "bubbleworks:soap[level=0]"):
            server.run(f"setblock {at(pool)} bubbleworks:soap")
        return tank(server, setup, pos) == 2000

    server.until("the pump fills the Bubbler", filled)
    server.run(f"fill {x - 1} {y} {z + 1} {x + 1} {y + 1} {z + 4} minecraft:air")


def feed(server, pos, items):
    """Puts items in a chest above a hopper, which points into the north side of the Bubbler."""
    x, y, z = pos
    server.run(f"setblock {x} {y} {z - 1} minecraft:hopper[facing=south]",
               f"setblock {x} {y + 1} {z - 1} minecraft:chest",
               *(f"item replace block {x} {y + 1} {z - 1} container.{slot} with {item} {count}"
                 for slot, (item, count) in enumerate(items)))


def spin_up(server, pos):
    """Starts the Bubbler and waits until it is ready, so that a mob gets its bubble before it walks away."""
    motor(server, pos[0] - 1, pos[1], pos[2], 64)
    server.until("the Bubbler is ready", lambda: server.data(f"block {at(pos)}")["Work"] >= 1280)


def bubbles(tag_box):
    x, y, z, dx, dy, dz = tag_box
    return f"@e[type=bubbleworks:bubble,x={x},y={y},z={z},dx={dx},dy={dy},dz={dz}]"


# The checks

def check(name, good, detail=""):
    if good:
        say(f"ok      {name}")
    if not good:
        raise Failure(f"{name}: {detail}")


def factory(server, setup):
    """Hopper, Bubbler, a glass roof with a fan, a stone wall, and a hopper with a chest under it."""
    x, z = 8, 8
    bubbler, comparator = (x, G, z), (x + 1, G, z)
    server.run(f"setblock {at(comparator)} minecraft:comparator[facing=west]")
    full_bubbler(server, setup, bubbler)
    check("a Mechanical Pump fills the tank with 2 buckets of Soap", tank(server, setup, bubbler) == 2000)
    def signal():
        return (server.data(f"block {at(comparator)}") or {}).get("OutputSignal")

    server.until("a comparator gives 15 next to a full tank", lambda: signal() == 15)
    end = x + 5
    chest = (end, G, z)
    server.run(f"fill {x} {G + 2} {z - 1} {end} {G + 4} {z - 1} {GLASS}",
               f"fill {x} {G + 2} {z + 1} {end} {G + 4} {z + 1} {GLASS}",
               f"fill {x} {G + 5} {z} {end} {G + 5} {z} {GLASS}",
               f"fill {end + 1} {G + 1} {z} {end + 1} {G + 5} {z} {STONE}",
               f"setblock {at(chest)} minecraft:chest",
               f"setblock {end} {G + 1} {z} minecraft:hopper[facing=down]",
               f"setblock {x - 1} {G + 4} {z} create:encased_fan[facing=east]")
    motor(server, x - 2, G + 4, z, 128)

    # One sword per bubble, because they don't stack
    swords = 12
    feed(server, bubbler, [(SWORD, 1)] * swords)
    motor(server, x - 1, G, z, 64)

    def arrived():
        # Not the hopper too: an item could move on between the two answers
        return stacks(server.data(f"block {at(chest)}"))

    samples = []

    def swords_there():
        # Both answers are from the same tick
        ticks, left = server.time(), tank(server, setup, bubbler)
        samples.append((ticks, (2000 - left) // 50))
        return arrived().get(SWORD, 0) >= swords

    server.until("all swords arrive", swords_there)
    check("every bubble along the glass roof arrives", arrived() == {SWORD: swords}, arrived())
    used = 2000 - tank(server, setup, bubbler)
    check("a bubble of items uses 50 mB of Soap", used == 50 * swords, f"{used} mB for {swords} bubbles")
    first = {}
    for ticks, made in samples:
        first.setdefault(made, ticks)
    early, late = first.get(2) or min(first.values()), first[max(first)]
    made = max(first) - next(count for count, ticks in first.items() if ticks == early)
    seconds = (late - early) / 20
    check("one bubble per second at 64 RPM", made >= 6 and abs(seconds - made) <= 1.5,
          f"{made} bubbles in {seconds} seconds")

    feed(server, bubbler, list(LOAD.items()))
    want = {SWORD: swords, **LOAD}
    server.until("all stacks arrive", lambda: sum(arrived().values()) >= sum(want.values()))
    check("every item arrives, none lost or copied", arrived() == want, arrived())
    left = [line for line in server.run("execute as @e[type=minecraft:item] run data get entity @s Item",
                                        "execute as @e[type=bubbleworks:bubble] run data get entity @s Item")
            if "entity data" in line]
    check("nothing is left behind", not left, left)
    used = 2000 - tank(server, setup, bubbler)
    check("Soap is used per bubble", used % 50 == 0 and used <= 2000, f"{used} mB")
    want = 1 + 14 * (2000 - used) // 2000 if used <= 1950 else 0
    server.until(f"the comparator gives {want} with {2000 - used} mB left", lambda: signal() == want)
    check("a comparator shows how much Soap is left", True)
    server.run(f"setblock {x - 1} {G} {z} minecraft:air", f"setblock {x - 2} {G + 4} {z} minecraft:air")


def washing(server):
    """A fan that blows through Soap, which a sign keeps in its place."""
    x, z = 24, 8
    server.run(f"fill {x} {G} {z - 1} {x + 5} {G} {z + 1} {GLASS}", f"fill {x + 1} {G} {z} {x + 4} {G} {z} minecraft:air",
               f"setblock {x + 2} {G} {z} minecraft:oak_wall_sign[facing=south]",
               f"setblock {x + 1} {G} {z} bubbleworks:soap",
               f"setblock {x} {G} {z} create:encased_fan[facing=east]")
    motor(server, x - 1, G, z, 64)
    # 1.20.1 reads the one count, newer versions the other
    server.run(f'summon minecraft:item {x + 3.5} {G + .2} {z + .5} {{Item:{{id:"minecraft:ice",count:3,Count:3b}}}}')
    server.until("Soap washes ice", lambda: "minecraft:packed_ice" in " ".join(
        server.run("execute as @e[type=minecraft:item] run data get entity @s Item")))
    check("a fan that blows through Soap washes items", True)
    server.run(f"fill {x - 1} {G} {z - 1} {x + 5} {G} {z + 1} minecraft:air", "kill @e[type=minecraft:item]")


def catching(server, setup):
    """The same kind of bubble line, but into a Bubble Catcher in front of a chest. Nothing may ever fall."""
    x, z = 40, 8
    bubbler, end = (x, G, z), x + 5
    chest = (end + 1, G + 4, z)
    full_bubbler(server, setup, bubbler)
    server.run(f"fill {x} {G + 2} {z - 1} {end} {G + 4} {z - 1} {GLASS}",
               f"fill {x} {G + 2} {z + 1} {end} {G + 4} {z + 1} {GLASS}",
               f"fill {x} {G + 5} {z} {end} {G + 5} {z} {GLASS}",
               f"setblock {at(chest)} minecraft:chest",
               f"setblock {end} {G + 4} {z} bubbleworks:bubble_catcher[facing=west]",
               f"setblock {x - 1} {G + 4} {z} create:encased_fan[facing=east]")
    motor(server, x - 2, G + 4, z, 128)
    want = {SWORD: 4, **LOAD}
    feed(server, bubbler, [(SWORD, 1)] * 4 + list(LOAD.items()))
    motor(server, x - 1, G, z, 64)
    dropped = []

    def arrived():
        dropped.extend(line for line in server.run("execute as @e[type=minecraft:item] run data get entity @s Item")
                       if "entity data" in line)
        return stacks(server.data(f"block {at(chest)}"))

    server.until("all stacks are in the chest", lambda: sum(arrived().values()) >= sum(want.values()))
    check("a Bubble Catcher puts every item into the chest", arrived() == want, arrived())
    check("and drops nothing", not dropped, dropped)
    check("no bubble is left", server.count("@e[type=bubbleworks:bubble]") == 0)
    server.run(f"setblock {x - 1} {G} {z} minecraft:air", f"setblock {x - 2} {G + 4} {z} minecraft:air")


WAITING = (60, G + 1, 8)  # a Bubble Catcher


def leave_waiting(server):
    """A bubble at a Bubble Catcher with only a stone behind it."""
    x, y, z = WAITING
    server.run(f"fill {x - 4} {y + 1} {z} {x} {y + 1} {z} {GLASS}", f"setblock {x + 1} {y} {z} {STONE}",
               f"setblock {x} {y} {z} bubbleworks:bubble_catcher[facing=west]",
               f"summon bubbleworks:bubble {x - 1} {y} {z + .5} {{Size:0.75f,Motion:[0.3d,0.0d,0.0d],"
               f'Item:{{id:"{FLOATING_ITEM}",count:{FLOATING_COUNT},Count:{FLOATING_COUNT}b}}}}')
    server.until("the bubble is at the net", lambda: waiting_bubble(server).get("Pos", [0])[0] > x + .3)


def waiting_bubble(server):
    x, y, z = WAITING
    return server.data(f"entity {bubbles((x - 1, y, z, 2, 1, 1))[:-1]},limit=1]") or {}


def check_waiting(server):
    x, y, z = WAITING
    bubble = server.until("the waiting bubble is loaded", lambda: waiting_bubble(server))
    check("after a restart, a bubble still waits at its Bubble Catcher",
          stacks({"Item": bubble["Item"]}) == {FLOATING_ITEM: FLOATING_COUNT} and bubble["Pos"][0] > x + .3, bubble)
    server.run(f"setblock {x + 1} {y} {z} minecraft:barrel")
    server.until("the barrel gets the items", lambda: stacks(server.data(f"block {x + 1} {y} {z}")) == {
        FLOATING_ITEM: FLOATING_COUNT})
    check("and lets go of its items once there is space", not waiting_bubble(server))


DYED = (70, G, 28)


def dyeing(server, setup):
    """A Deployer colors a Bubbler, which then blows a bubble in that color, and keeps it under a glass roof."""
    x, y, z = DYED
    full_bubbler(server, setup, DYED)
    server.run(f"setblock {x} {y + 2} {z} create:deployer[facing=down,axis_along_first=true]",
               f"setblock {x} {y + 3} {z} minecraft:hopper[facing=down]",
               f"item replace block {x} {y + 3} {z} container.0 with minecraft:blue_dye 3")
    motor(server, x - 1, y + 2, z, 64)
    server.until("the Deployer dyes the Bubbler", lambda: server.data(f"block {at(DYED)}").get("Color") == "blue")
    # It keeps trying, which may not use up more dye
    server.until("the hopper is empty", lambda: not stacks(server.data(f"block {x} {y + 3} {z}")))
    start = server.time()
    server.until("the Deployer tries again", lambda: server.time() > start + 100)
    # It saves what it holds as a part of its inventory too, which would count twice
    left = stacks({"HeldItem": server.data(f"block {x} {y + 2} {z}").get("HeldItem")}).get("minecraft:blue_dye")
    check("a Deployer dyes a Bubbler, and uses one dye", left == 2, f"{left} of 3 left")
    server.run(f"fill {x - 1} {y + 2} {z} {x} {y + 3} {z} minecraft:air", "kill @e[type=minecraft:item]",
               f"setblock {x} {y + 4} {z} {GLASS}")
    feed(server, DYED, [(FLOATING_ITEM, FLOATING_COUNT)])
    server.until("the hopper fills the Bubbler", lambda: stacks(server.data(f"block {at(DYED)}")) == {
        FLOATING_ITEM: FLOATING_COUNT})
    motor(server, x - 1, y, z, 64)
    server.until("the bubble floats", lambda: dyed_bubble(server))
    server.run(f"setblock {x - 1} {y} {z} minecraft:air")
    check_dyed(server, "at first")


def dyed_bubble(server):
    x, y, z = DYED
    return server.data(f"entity {bubbles((x - 1, y + 1, z - 1, 2, 4, 2))[:-1]},limit=1]") or {}


def check_dyed(server, when):
    bubble = server.until("the dyed bubble is loaded", lambda: dyed_bubble(server))
    check(f"{when}, a dyed Bubbler and its bubble are blue", bubble.get("Color") == "blue"
          and stacks({"Item": bubble["Item"]}) == {FLOATING_ITEM: FLOATING_COUNT}
          and server.data(f"block {at(DYED)}").get("Color") == "blue", bubble)


def through_a_portal(server):
    """A bubble that a fan blows into a Nether portal comes out on the other side, with everything in it."""
    x, z = 72, 60
    nether = "execute in minecraft:the_nether run"
    # Only players make a new portal on the other side in Minecraft 1.20.1, so there already is one
    server.run(f"{nether} forceload add 0 0 15 15")
    server.until("the Nether is loaded", lambda: not any("not loaded" in line for line in server.run(
        f"{nether} execute if block 9 70 7 minecraft:air", f"{nether} setblock 9 70 7 minecraft:stone")))
    server.run(f"{nether} fill 5 68 3 13 75 11 minecraft:air",
               f"{nether} fill 9 69 6 9 73 9 minecraft:obsidian",
               f"{nether} fill 9 70 7 9 72 8 minecraft:nether_portal[axis=z]",
               f"fill {x} {G - 1} {z - 1} {x} {G + 3} {z + 2} minecraft:obsidian",
               f"fill {x} {G} {z} {x} {G + 2} {z + 1} minecraft:nether_portal[axis=z]",
               f"summon bubbleworks:bubble {x - 2} {G + .5} {z + 1} {{Size:0.75f,Motion:[0.3d,0.0d,0.0d],"
               f'Item:{{id:"{FLOATING_ITEM}",count:{FLOATING_COUNT},Count:{FLOATING_COUNT}b}}}}')

    def there():
        found = {}
        for kind in ("bubbleworks:bubble", "minecraft:item"):
            # Only entities in the Nether count
            for line in server.run(f"{nether} execute as @e[type={kind},x=0,y=0,z=0,distance=0..] run "
                                   "data get entity @s Item"):
                if "entity data" in line:
                    for item, count in stacks({"Item": parse_snbt(line.split("entity data: ", 1)[1])}).items():
                        found[item] = found.get(item, 0) + count
        return found

    server.until("the bubble is in the Nether", lambda: there().get(FLOATING_ITEM))
    check("a bubble goes through a Nether portal, with its whole stack",
          there().get(FLOATING_ITEM) == FLOATING_COUNT, there())
    check("and isn't in the Overworld any more", server.count(
        f"@e[type=bubbleworks:bubble,x={x},y={G},z={z},distance=..30]") == 0)
    server.run(f"{nether} kill @e[type=bubbleworks:bubble]", f"{nether} kill @e[type=minecraft:item]",
               f"fill {x} {G} {z} {x} {G + 2} {z + 1} minecraft:air")


def on_a_contraption(server, setup):
    """A Mechanical Piston moves a Bubbler with everything in it by one block."""
    x, z = 40, 28
    start, end = (x, G, z), (x + 1, G, z)
    full_bubbler(server, setup, start)
    feed(server, start, [(KEPT_ITEM, KEPT_COUNT)])
    server.until("the hopper fills the Bubbler", lambda: stacks(server.data(f"block {at(start)}")) == {
        KEPT_ITEM: KEPT_COUNT})
    server.run(f"fill {x} {G} {z - 1} {x} {G + 1} {z - 1} minecraft:air",
               f"setblock {x - 2} {G} {z} create:piston_extension_pole[facing=east]",
               f"setblock {x - 1} {G} {z} create:mechanical_piston[facing=east,axis_along_first=false,state=retracted]",
               f"setblock {x - 1} {G} {z + 1} create:creative_motor[facing=north]{{ScrollValue:16}}",
               f"setblock {x - 1} {G} {z - 1} create:creative_motor[facing=south]{{ScrollValue:-16}}")

    def moved():
        return server.is_block(end, "bubbleworks:mechanical_bubbler")

    try:
        server.until("the Mechanical Piston moves the Bubbler", moved, 60)
    except Failure:
        server.run(f"setblock {x - 1} {G} {z + 1} create:creative_motor[facing=north]{{ScrollValue:-16}}",
                   f"setblock {x - 1} {G} {z - 1} minecraft:air")
        server.until("the Mechanical Piston moves the Bubbler", moved, 60)
    data = server.data(f"block {at(end)}")
    check("a Bubbler keeps its Soap and items on a contraption", tank(server, setup, end) == 2000 and stacks(
        {key: value for key, value in data.items() if "tank" not in key.lower()}) == {KEPT_ITEM: KEPT_COUNT}, data)
    server.run(f"fill {x - 3} {G} {z - 2} {x + 3} {G + 1} {z + 2} minecraft:air", "kill @e[type=minecraft:item]")


def flying_sheep(server, setup):
    x, z = 8, 28
    bubbler = (x, G, z)
    full_bubbler(server, setup, bubbler)
    # A room of 5x5 with a floor around the Bubbler, and a stone ceiling that is too low for a fall that hurts
    server.run(f"fill {x - 3} {G + 1} {z - 3} {x + 3} {G + 4} {z + 3} {GLASS}",
               f"fill {x - 2} {G + 1} {z - 2} {x + 2} {G + 4} {z + 2} minecraft:air",
               f"fill {x - 3} {G + 5} {z - 3} {x + 3} {G + 5} {z + 3} {STONE}",
               f"fill {x - 3} {G} {z - 3} {x + 3} {G} {z + 3} {GLASS} keep")
    server.run(f"setblock {x - 1} {G} {z} minecraft:air")
    spin_up(server, bubbler)
    server.run(f'summon minecraft:sheep {x + .5} {G + 1} {z + .5} {{Tags:["pilot"]}}')
    pilot = "@e[type=minecraft:sheep,tag=pilot,limit=1]"
    in_bubble = f"{bubbles((x - 3, G + 1, z - 3, 6, 6, 6))[:-1]},limit=1]"
    server.until("the sheep gets a bubble", lambda: (server.data(f"entity {in_bubble}") or {}).get("Passengers"))
    server.run(f"setblock {x - 1} {G} {z} {GLASS}")
    highest = [G]

    def landed():
        data = server.data(f"entity {pilot}")
        if data is None:
            raise Failure("the sheep is gone")
        highest[0] = max(highest[0], data["Pos"][1])
        return data if data.get("OnGround") and not server.count(in_bubble) else None

    sheep = server.until("the sheep lands", landed)
    check("a sheep goes up in a bubble", highest[0] > G + 2, f"no higher than {highest[0]}")
    check("and lands unharmed", sheep["Health"] == 8, sheep["Health"])
    left = tank(server, setup, bubbler)
    check("a bubble with a mob uses 200 mB of Soap", left == 1800, f"{left} mB left")
    server.run(f"kill {pilot}")


def leave_things(server, setup):
    """Things that have to be the same after a restart, or with a newer version of the mod."""
    x, z = 8, 48
    waiting, items, mob = (x, G, z), (x + 10, G, z), (x + 22, G, z)
    server.run("kill @e[type=minecraft:item]", f"fill {x - 3} {G} {z - 6} {x + 40} {G + 8} {z + 8} minecraft:air")

    server.run(f"fill {x + 32} {G - 1} {z - 1} {x + 34} {G - 1} {z + 1} bubbleworks:soap",
               f"setblock {x + 38} {G} {z} minecraft:chest",
               f"item replace block {x + 38} {G} {z} container.0 with bubbleworks:mechanical_bubbler 5",
               f"item replace block {x + 38} {G} {z} container.1 with bubbleworks:soap_bucket 1")

    for pos in (waiting, items, mob):
        full_bubbler(server, setup, pos)
    feed(server, waiting, [(KEPT_ITEM, KEPT_COUNT)])
    feed(server, items, [(FLOATING_ITEM, FLOATING_COUNT)])
    for pos, item, count in ((waiting, KEPT_ITEM, KEPT_COUNT), (items, FLOATING_ITEM, FLOATING_COUNT)):
        server.until("the hopper fills the Bubbler", lambda: stacks(server.data(f"block {at(pos)}")) == {item: count})
        server.run(f"fill {pos[0]} {G} {z - 1} {pos[0]} {G + 1} {z - 1} minecraft:air")

    # Glass roofs, so that these bubbles stay around
    server.run(f"fill {items[0] - 1} {G + 1} {z - 1} {items[0] + 1} {G + 4} {z + 1} {GLASS}",
               f"fill {items[0]} {G + 1} {z} {items[0]} {G + 3} {z} minecraft:air",
               f"fill {mob[0] - 3} {G + 1} {z - 3} {mob[0] + 3} {G + 5} {z + 3} {GLASS}",
               f"fill {mob[0] - 2} {G + 1} {z - 2} {mob[0] + 2} {G + 4} {z + 2} minecraft:air")
    spin_up(server, mob)
    motor(server, items[0] - 1, G, z, 64)
    server.run(f'summon minecraft:sheep {mob[0] + .5} {G + 1} {z + .5} {{Tags:["guest"],Color:6b,Health:5f}}')
    server.until("both bubbles float", lambda: all(kept(server, setup)[name] for name in ("bubble", "guest")))
    server.run(f"setblock {items[0] - 1} {G} {z} minecraft:air", f"setblock {mob[0] - 1} {G} {z} minecraft:air")
    before = kept(server, setup)
    server.run("save-all flush")
    return before


def kept(server, setup):
    x, z = 8, 48
    waiting = server.data(f"block {x} {G} {z}")
    chest = server.data(f"block {x + 38} {G} {z}")
    bubble = server.data(f"entity {bubbles((x + 9, G + 1, z - 1, 2, 5, 2))[:-1]},limit=1]") or {}
    guest = server.data(f"entity {bubbles((x + 19, G + 1, z - 3, 6, 6, 6))[:-1]},limit=1]") or {}
    sheep = (guest.get("Passengers") or [{}])[0]
    return {
        "waiting items": stacks({k: v for k, v in (waiting or {}).items() if "tank" not in k.lower()}),
        "soap": tank(server, setup, (x, G, z)),
        "bubble": stacks({"Item": bubble.get("Item")}),
        "guest": {key: sheep.get(key) for key in ("id", "Color", "Health", "Tags", "UUID")} if sheep else None,
        "sizes": (bubble.get("Size"), guest.get("Size")),
        "ages": (bubble.get("Age", 0), guest.get("Age", 0)),
        "pool": sum(server.is_block((x + dx, G - 1, z + dz), "bubbleworks:soap[level=0]")
                    for dx in (32, 33, 34) for dz in (-1, 0, 1)),
        "chest": stacks(chest),
    }


def check_kept(server, setup, before, when):
    # A server loads its entities a moment after the blocks
    try:
        server.until("both bubbles are loaded", lambda: all(kept(server, setup)[name] for name in ("bubble", "guest")), 20)
    except Failure:
        pass
    after = kept(server, setup)
    check(f"{when}, a Bubbler still has its Soap and waiting items",
          after["soap"] == before["soap"] == 2000 and after["waiting items"] == before["waiting items"] == {
              KEPT_ITEM: KEPT_COUNT}, after)
    check(f"{when}, a bubble still has its stack",
          after["bubble"] == before["bubble"] == {FLOATING_ITEM: FLOATING_COUNT}, after)
    check(f"{when}, a bubble still has its mob",
          after["guest"] and after["guest"] == before["guest"] and after["guest"]["Health"] == 5, after)
    check(f"{when}, bubbles are as big and as old as before", after["sizes"] == before["sizes"] and all(
        0 <= new - old < 1200 for new, old in zip(after["ages"], before["ages"])), after)
    check(f"{when}, pools of Soap and items in chests are still there",
          after["pool"] == 9 and after["chest"] == before["chest"] == {
              "bubbleworks:mechanical_bubbler": 5, "bubbleworks:soap_bucket": 1}, after)


def check_log(server, name):
    complaints = server.complaints()
    check(f"no errors or warnings about bubbleworks ({name})", not complaints, "\n        ".join(complaints[:5]))


# The last release

def last_release():
    releases = json.loads((ROOT / "releases.json").read_text())
    done = [version for version, release in releases.items() if release["status"] == "published"]
    version = max(done, key=version_key)
    return version, releases[version]["commit"]


def build_release(target, source, version, commit):
    if not source.exists():
        subprocess.run(["git", "worktree", "prune"], cwd=ROOT, check=True)
        subprocess.run(["git", "worktree", "add", "--detach", str(source), commit], cwd=ROOT, check=True,
                       capture_output=True)
    say(f"building {version} from {commit[:7]}")
    log = WORK / "logs" / f"{target.name}-build-{version}.log"
    log.parent.mkdir(parents=True, exist_ok=True)
    with log.open("w") as out:
        build = ["build", *(argument for argument in target.build if argument.startswith("-P"))]
        subprocess.run(["./gradlew", *build], cwd=source / target.folder, env=gradle_env(target), stdout=out,
                       stderr=out, check=True)


def find_jar(target, source, version):
    """Older releases may have had other folders, so this goes by the name of the file."""
    return next(source.glob(f"{target.folder}/**/build/libs/{target.jar_path(source, version).name}"), None)


def last_jar(target):
    """The jar of the last release, built from its commit. None if this jar is new."""
    version, commit = last_release()
    if version_key(version) < version_key(target.since):
        return None
    source = WORK / "last-release" / version
    with BUILDING:
        jar = find_jar(target, source, version)
        if not jar:
            build_release(target, source, version, commit)
            jar = find_jar(target, source, version)
    return jar


def test(target):
    """Whether everything is right."""
    CURRENT.name = target.name
    try:
        test_jar(target)
        return True
    except Exception as error:
        if not isinstance(error, Failure):
            traceback.print_exc()
        say(f"FAILED  {error}")
        return False


def test_jar(target):
    jar = target.jar_path(ROOT, mod_version())
    if not jar.exists():
        raise Failure(f"build {jar.relative_to(ROOT)} first")
    old = last_jar(target)
    setup = Setup(target, jar)
    server, before = None, None
    try:
        if old:
            server = setup.start(old)
            calm_world(server)
            before = leave_things(server, setup)
            server.stop()

        server = setup.start(jar)
        check("the mod is there", metadata(jar)[1] == mod_version())
        calm_world(server)
        if old:
            check_kept(server, setup, before, f"in a world made with {last_release()[0]}")
            # The sheep drops things, so items go last
            server.run("kill @e[type=!minecraft:player,type=!minecraft:item]")
            server.run("kill @e[type=minecraft:item]")
        factory(server, setup)
        catching(server, setup)
        washing(server)
        through_a_portal(server)
        on_a_contraption(server, setup)
        flying_sheep(server, setup)
        before = leave_things(server, setup)
        leave_waiting(server)
        dyeing(server, setup)
        server.run("save-all flush")
        server.stop()
        check_log(server, "playing")

        server = setup.start(jar)
        check_kept(server, setup, before, "after a restart")
        check_waiting(server)
        check_dyed(server, "after a restart")
        server.stop()
        check_log(server, "after a restart")
    finally:
        if server:
            server.kill()


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--accept-eula", action="store_true", help="accept https://aka.ms/MinecraftEULA")
    parser.add_argument("--only", action="append", metavar="NAME", help=", ".join(t.name for t in TARGETS))
    parser.add_argument("--jobs", type=int, default=2, help="how many servers run at the same time (default: 2)")
    options = parser.parse_args()
    if not options.accept_eula:
        parser.error("the servers need --accept-eula, see https://aka.ms/MinecraftEULA")

    signal.signal(signal.SIGTERM, lambda *_: (kill_all(), os._exit(1)))
    targets = pick_targets(options.only)
    with concurrent.futures.ThreadPoolExecutor(options.jobs) as pool:
        failed = [target.name for target, good in zip(targets, pool.map(test, targets)) if not good]
    print(f"FAILED: {', '.join(failed)}" if failed else "All jars passed")
    sys.exit(bool(failed))


if __name__ == "__main__":
    main()
