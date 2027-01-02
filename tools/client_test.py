#!/usr/bin/env python3
"""Plays the real game: starts a server and a client from Gradle, builds a few bubble lines, and uses the mouse and the
keyboard like a player would. Needs Xvfb, xdotool and ImageMagick, but no screen.

    python3 tools/client_test.py --accept-eula --only fabric-26.3

It checks what the player did through the server's console. The screenshots are for people: look at every one of them,
in build/test/screenshots/<name>.
"""

import argparse
import math
import os
import re
import shutil
import signal
import subprocess
import sys
import tempfile
import time
import traceback
from pathlib import Path

from common import (ROOT, TARGETS, WORK, Failure, Server, at, calm_world, gradle_env, modrinth, parse_snbt, pick_targets,
                    server_files, soap, stacks)
from test_jars import free_port

G = -60
WIDTH, HEIGHT, SCALE = 1280, 720, 2
BUBBLER = "bubbleworks:mechanical_bubbler"
CATCHER = "bubbleworks:bubble_catcher"
GLASS, STONE = "minecraft:glass", "minecraft:stone"

OPTIONS = {
    "pauseOnLostFocus": "false", "onboardAccessibility": "false", "tutorialStep": "none", "joinedFirstServer": "true",
    "skipMultiplayerWarning": "true", "guiScale": SCALE, "renderDistance": 6, "simulationDistance": 6, "maxFps": 60,
    "enableVsync": "false", "soundCategory_master": "0.0", "fullscreen": "false", "narrator": 0, "bobView": "false",
    "autoJump": "false", "fov": "0.0", "chatVisibility": 2,
}

# Runs in Gradle. --args would drop arguments that the game needs, and they have to come after those of the loader
INIT = """
gradle.taskGraph.whenReady { graph ->
    graph.allTasks.findAll { it.name == 'runClient' || it.name == 'runServer' }.each { task ->
        task.standardInput = System.in
        if (task.name == 'runClient')
            task.argumentProviders.add({
                ['--quickPlayMultiplayer', '127.0.0.1:%d', '--width', '%d', '--height', '%d']
            } as CommandLineArgumentProvider)
    }
}
"""


def run_folder(target, side):
    """The folder that the build file gives to runServer or runClient."""
    run = ROOT / target.folder / target.client[0].split(":")[1] / "run"
    return run / target.client[1].removeprefix("-Pmc=") / side if target.folder == "26.x" else run / side


def prepare_adapted(folder):
    """Create: Adapted takes its textures and sounds from the official jar for 1.21.1, which players add themselves."""
    official = next(target for target in TARGETS if target.name == "neoforge-1.21.1")
    jar = next(file for file in modrinth("create", official) if file.name.endswith("-6.0.10.jar"))
    assets = folder / "config" / "create-adapted" / "external-assets"
    assets.mkdir(parents=True, exist_ok=True)
    shutil.copy(jar, assets / jar.name.removeprefix("1.21.1-"))
    # Otherwise it waits for a click
    (folder / "config" / "neoforge-client.toml").write_text("showLoadWarnings = false\n")


def kill_in(folder):
    """Ends what is still running in a folder. Gradle leaves the game behind when it is stopped itself."""
    for process in Path("/proc").glob("[0-9]*"):
        try:
            if Path(os.readlink(process / "cwd")) == folder:
                os.kill(int(process.name), signal.SIGKILL)
        except OSError:
            pass


class Game:
    """The client, on a screen of its own."""

    def __init__(self, target, init, pictures):
        self.pictures, self.number = pictures, 0
        self.folder = run_folder(target, "client")
        self.folder.mkdir(parents=True, exist_ok=True)
        (self.folder / "options.txt").write_text("".join(f"{key}:{value}\n" for key, value in OPTIONS.items()))
        if target.create == "create-adapted":
            prepare_adapted(self.folder)
        read, write = os.pipe()
        self.screen = subprocess.Popen(["Xvfb", "-displayfd", str(write), "-screen", "0", f"{WIDTH}x{HEIGHT}x24"],
                                       pass_fds=[write], stderr=subprocess.DEVNULL)
        os.close(write)
        with os.fdopen(read) as pipe:
            display = ":" + pipe.readline().strip()
        self.runtime = tempfile.mkdtemp()
        self.env = {**gradle_env(target), "DISPLAY": display, "LIBGL_ALWAYS_SOFTWARE": "1", "SDL_VIDEO_FORCE_EGL": "1",
                    "SDL_VIDEO_X11_FORCE_EGL": "1", "XDG_RUNTIME_DIR": self.runtime}
        self.env.pop("WAYLAND_DISPLAY", None)
        # The console of a client says as much as that of a server
        self.log = Server(["./gradlew", "-I", str(init), *target.client], ROOT / target.folder, self.env,
                          WORK / "logs" / f"{target.name}-client.log")

    def input(self, *arguments):
        subprocess.run(["xdotool", *map(str, arguments)], env=self.env, check=True, capture_output=True)

    def focus(self):
        subprocess.run("xdotool search --onlyvisible --name Minecraft windowfocus", shell=True, env=self.env,
                       capture_output=True)

    def key(self, key, seconds=0.1):
        self.input("keydown", key)
        time.sleep(seconds)
        self.input("keyup", key)
        time.sleep(0.2)

    def click(self, button, seconds=0.1):
        self.input("mousedown", button)
        time.sleep(seconds)
        self.input("mouseup", button)
        time.sleep(0.3)

    def point(self, x, y):
        """Moves the mouse inside a menu, to a place in the pixels of the game."""
        self.input("mousemove", x * SCALE + 3, y * SCALE + 3)
        self.input("mousemove", x * SCALE, y * SCALE)
        time.sleep(0.3)

    def picture(self, name):
        self.number += 1
        path = self.pictures / f"{self.number:02}-{name}.png"
        subprocess.run(["import", "-window", "root", str(path)], env=self.env, check=True, capture_output=True)

    def color(self, x, y):
        """The color on the screen, at a place in the pixels of the game."""
        return subprocess.run(["import", "-window", "root", "-crop", f"1x1+{x * SCALE}+{y * SCALE}", "-depth", "8",
                               "txt:-"], env=self.env, check=True, capture_output=True, text=True).stdout.split("#")[-1]

    def running(self):
        return self.log.process.poll() is None

    def close(self):
        kill_in(self.folder)
        self.log.kill()
        self.screen.kill()
        self.screen.wait()
        shutil.rmtree(self.runtime, ignore_errors=True)


class Play:
    def __init__(self, target, server, game, player):
        self.server, self.game, self.player = server, game, player
        self.droplets = target.loader == "fabric"
        self.old = target.mc == "1.20.1"
        self.failed = 0

    def check(self, name, happens, limit=30):
        """Waits for something to happen, because the game can be slow."""
        try:
            self.server.until(name, happens, limit)
            print(f"    ok      {name}", flush=True)
        except Failure as failure:
            if not self.game.running():
                raise Failure(f"the game stopped, see {self.game.log.log}")
            self.failed += 1
            self.game.picture("FAILED")
            print(f"    FAILED  {name}: {failure}", flush=True)

    def stand(self, feet, target, settle=1.2):
        """Puts the player somewhere, looking at something."""
        dx, dy, dz = target[0] - feet[0], target[1] - feet[1] - 1.62, target[2] - feet[2]
        yaw, pitch = math.degrees(math.atan2(-dx, dz)), -math.degrees(math.atan2(dy, math.hypot(dx, dz)))
        self.server.run(f"tp {self.player} {feet[0]} {feet[1]} {feet[2]} {yaw:.2f} {pitch:.2f}")
        time.sleep(settle)

    def hold(self, item, count=1):
        self.server.run(f"clear {self.player}")
        if item:
            self.server.run(f"item replace entity {self.player} hotbar.0 with {item} {count}")
        self.game.key("1")
        time.sleep(0.5)

    def close_menus(self):
        """Presses Escape until the player can drop something again, as that goes straight back to the game on some
        versions, and through the inventory on others."""
        for _ in range(4):
            self.game.key("Escape")
            self.server.run(f"clear {self.player}",
                            f"item replace entity {self.player} hotbar.0 with minecraft:stick")
            time.sleep(1)
            self.game.key("q")
            time.sleep(1)
            if not self.inventory():
                self.server.run("kill @e[type=minecraft:item]")
                return
        raise Failure("the menus don't close")

    def inventory(self):
        return stacks({"Inventory": (self.server.data(f"entity {self.player}") or {}).get("Inventory")})

    def soap(self, pos):
        return soap(self.server.data(f"block {at(pos)}") or {}, self.droplets)

    def waiting(self, pos):
        data = self.server.data(f"block {at(pos)}") or {}
        return stacks({key: value for key, value in data.items() if "tank" not in key.lower()})

    def motor(self, pos, rpm):
        block = f"create:creative_motor[facing=east]{{ScrollValue:{rpm}}}" if rpm else "minecraft:air"
        self.server.run(f"setblock {pos[0] - 1} {pos[1]} {pos[2]} {block}")

    def bubbler(self, pos, buckets=2):
        """A Bubbler, filled by hand."""
        # Setting the same block again would empty it on Minecraft 1.20.1
        if not self.server.is_block(pos, BUBBLER):
            self.server.run(f"setblock {at(pos)} {BUBBLER}[axis=x]")
        for _ in range(buckets):
            before = self.soap(pos)
            self.hold("bubbleworks:soap_bucket")
            self.stand((pos[0] + .5, pos[1], pos[2] - 1.5), (pos[0] + .5, pos[1] + .5, pos[2]))
            self.game.click(3)
            self.server.until("the bucket is emptied", lambda: self.soap(pos) == before + 1000, 30)

    def throw(self, pos, item, count):
        """Stands above the Bubbler's edge and throws a stack onto it."""
        x, y, z = pos
        self.server.run(f"setblock {x} {y} {z - 1} {STONE}")
        self.hold(item, count)
        self.stand((x + .5, y + 1, z - .35), (x + .5, y + 1, z + .3))
        self.game.input("keydown", "ctrl")
        time.sleep(0.3)
        self.game.key("q")
        self.game.input("keyup", "ctrl")


# What the player does

def tank_and_items(play):
    pos = (8, G, 8)
    play.server.run(f"setblock {at(pos)} {BUBBLER}[axis=x]")
    play.stand((8.5, G, 5.5), (8.5, G + .5, 8.5))
    play.hold(None)
    play.game.picture("bubbler-empty")

    play.hold("bubbleworks:soap_bucket")
    play.stand((8.5, G, 6.5), (8.5, G + .5, 8))
    play.game.click(3)
    play.check("a Soap Bucket fills half of the tank", lambda: play.soap(pos) == 1000)
    play.check("and leaves an empty bucket", lambda: play.inventory() == {"minecraft:bucket": 1})
    play.game.picture("bubbler-filled")
    play.game.click(3)
    play.check("the empty bucket takes the Soap back out", lambda: play.soap(pos) == 0
               and play.inventory() == {"bubbleworks:soap_bucket": 1})
    play.game.click(3)
    play.check("and it goes back in", lambda: play.soap(pos) == 1000)

    play.hold("minecraft:bread", 5)
    # Over the edge, at the grate
    play.stand((8.5, G, 6.5), (8.5, G + 1, 8.4))
    play.game.click(3)
    play.check("a click on the grate puts the items in", lambda: play.waiting(pos) == {"minecraft:bread": 5}
               and play.inventory() == {})
    play.game.click(3)
    play.check("and another one takes them out", lambda: play.waiting(pos) == {}
               and play.inventory() == {"minecraft:bread": 5})
    play.hold(None)

    play.throw(pos, "minecraft:apple", 5)
    play.check("thrown items fall into the Bubbler", lambda: play.waiting(pos) == {"minecraft:apple": 5})
    play.hold(None)
    play.game.click(3)
    play.check("an empty hand takes them out", lambda: play.waiting(pos) == {}
               and play.inventory() == {"minecraft:apple": 5})

    play.throw(pos, "minecraft:apple", 7)
    play.server.until("the items are in", lambda: play.waiting(pos) == {"minecraft:apple": 7})
    play.server.run(f"setblock 8 {G} 7 minecraft:air")
    play.hold("minecraft:diamond_pickaxe")
    play.stand((8.5, G, 6.3), (8.5, G + .5, 8))
    play.game.click(1, 2.5)
    play.check("breaking a full Bubbler gives everything back", lambda: play.server.is_block(pos, "minecraft:air")
               and {**play.inventory(), **loose(play)}.get(BUBBLER) == 1
               and play.inventory().get("minecraft:apple", 0) + loose(play).get("minecraft:apple", 0) == 7)


def loose(play):
    found = {}
    for line in play.server.run("execute as @e[type=minecraft:item] run data get entity @s Item"):
        if "entity data" in line:
            for item, count in stacks({"Item": parse_snbt(line.split("entity data: ", 1)[1])}).items():
                found[item] = found.get(item, 0) + count
    return found


def bubbles_in_the_air(play):
    server, game = play.server, play.game
    pos = (20, G, 8)
    play.bubbler(pos)
    server.run(f"kill @e[type=minecraft:item]",
               f"fill 20 {G + 4} 8 30 {G + 4} 8 {GLASS}",
               f"setblock 31 {G + 3} 8 {GLASS}")
    play.throw(pos, "minecraft:diamond", 9)
    server.until("the items are in", lambda: play.waiting(pos) == {"minecraft:diamond": 9})
    play.hold(None)
    server.run(f"setblock 20 {G} 7 minecraft:air")
    play.motor(pos, 64)
    play.stand((20.5, G, 4.5), (20.5, G + 1.5, 8.5), 0.6)
    game.picture("bubbler-spinning")
    bubble = "@e[type=bubbleworks:bubble,limit=1]"
    play.check("the Bubbler blows a bubble around the stack", lambda: stacks(
        {"Item": (server.data(f"entity {bubble}") or {}).get("Item")}) == {"minecraft:diamond": 9})
    server.until("the bubble is at the glass", lambda: server.data(f"entity {bubble}")["Pos"][1] > G + 3.2)
    play.stand((20.5, G + 1, 6), (20.5, G + 3.6, 8.5))
    game.picture("item-bubble-under-glass")
    play.motor(pos, 0)
    server.run(f"setblock 20 {G + 1} 5 {STONE}")
    play.stand((20.5, G + 2, 5.9), (20.5, G + 3.62, 8.5))
    game.click(1)
    # The Bubbler is right below, so the items may fall back into it
    play.check("hitting a bubble pops it, and the items drop", lambda: server.count(
        "@e[type=bubbleworks:bubble]") == 0 and {**loose(play), **play.waiting(pos)} == {"minecraft:diamond": 9})
    server.run(f"setblock 20 {G + 1} 5 minecraft:air", "kill @e[type=minecraft:item]")


def float_bubble(play, x, y, z, item, color=None):
    """A bubble straight from the console, held in place by a glass roof."""
    count = "Count:1b" if play.old else "count:1"
    dye = f',Color:"{color}"' if color else ""
    play.server.run(f'summon bubbleworks:bubble {x} {y} {z} {{Size:0.75f,Item:{{id:"{item}",{count}}}{dye}}}')


def views(play):
    server, game = play.server, play.game
    play.hold(None)
    # A low roof of glass, so that the bubbles under it are right in front of the eyes
    z = 24
    server.run(f"fill 8 {G + 2} {z} 29 {G + 2} {z + 8} {GLASS}")
    for depth, item in enumerate(("diamond", "apple", "bookshelf", "golden_sword")):
        float_bubble(play, 10.5 + depth * .35, G + 1, z + .5 + depth * 1.3, f"minecraft:{item}")
    play.stand((10.2, G, z - 2), (11, G + 1.6, z + 3), 1.5)
    game.picture("bubbles-behind-each-other")

    server.run(f"fill 16 {G} {z + 3} 18 {G + 1} {z + 3} minecraft:light_blue_stained_glass",
               f"fill 20 {G} {z + 3} 24 {G + 1} {z + 5} {GLASS}", f"fill 21 {G} {z + 4} 23 {G + 1} {z + 4} minecraft:water",
               f"fill 25 {G} {z + 3} 29 {G + 1} {z + 5} {GLASS}",
               f"fill 26 {G} {z + 4} 28 {G + 1} {z + 4} bubbleworks:soap")
    for x, what in ((17.5, "glass"), (22.5, "water"), (27.5, "soap")):
        float_bubble(play, x, G + 1, z + 1.5, "minecraft:emerald")
        play.stand((x, G, z - 1), (x, G + 1.6, z + 3), 1.5)
        game.picture(f"bubble-in-front-of-{what}")

    server.run(f"kill @e[type=bubbleworks:bubble]", "kill @e[type=minecraft:item]",
               f"fill 32 {G + 4} {z - 2} 40 {G + 4} {z + 8} {GLASS}")
    mobs = {"sheep": 1.64, "pig": 1.64, "chicken": .9, "wolf": 1.16}
    for index, (mob, size) in enumerate(mobs.items()):
        server.run(f"summon bubbleworks:bubble {33 + index * 2} {G + 2} {z + 3} "
                   f'{{Size:{size}f,Passengers:[{{id:"minecraft:{mob}"}}]}}')
    play.stand((36, G, z - 2), (36, G + 3, z + 3), 2)
    game.picture("mob-bubbles")
    play.check("mobs stay in their bubbles", lambda: server.count("@e[type=bubbleworks:bubble]") == len(mobs))
    server.run("kill @e[type=bubbleworks:bubble]", "kill @e[type=!minecraft:player,type=!minecraft:item]",
               "kill @e[type=minecraft:item]")


def dyes(play):
    """Colors a Bubbler, looks at bubbles in every color, and washes the color off again."""
    server, game = play.server, play.game
    pos = (20, G, 50)
    color = lambda: server.data(f"block {at(pos)}").get("Color")
    play.bubbler(pos, 1)
    play.hold("minecraft:magenta_dye", 2)
    play.stand((20.5, G, 48.5), (20.5, G + .5, 50))
    game.click(3)
    play.check("a dye colors a Bubbler, and is used up", lambda: color() == "magenta"
               and play.inventory() == {"minecraft:magenta_dye": 1})
    play.hold(None)
    server.run(f"item replace entity {play.player} armor.head with create:goggles")
    play.stand((20.5, G, 47.5), (20.5, G + .6, 50))
    game.picture("goggles-dyed")
    play.motor(pos, 64)
    server.until("the Bubbler is ready", lambda: server.data(f"block {at(pos)}")["Work"] >= 1280)
    server.run(f"fill 20 {G + 3} 50 20 {G + 3} 50 {GLASS}", f"summon minecraft:chicken 20.5 {G + 1} 50.5")
    play.check("its bubbles have that color", lambda: (server.data("entity @e[type=bubbleworks:bubble,limit=1]")
                                                       or {}).get("Color") == "magenta")
    play.stand((20.5, G, 46.5), (20.5, G + 1.5, 50))
    game.picture("dyed-mob-bubble")
    play.motor(pos, 0)
    server.run("kill @e[type=bubbleworks:bubble]", "kill @e[type=minecraft:chicken]", "kill @e[type=minecraft:item]")
    play.hold("minecraft:water_bucket")
    play.stand((20.5, G, 48.5), (20.5, G + .5, 50))
    game.click(3)
    play.check("a Water Bucket washes it off, and stays full", lambda: color() is None
               and play.inventory() == {"minecraft:water_bucket": 1})
    play.hold(None)

    # Every color, and ordinary soap in the middle of both rows
    z = 56
    names = ["white", "light_gray", "gray", "black", None, "brown", "red", "orange", "yellow",
             "lime", "green", "cyan", "light_blue", None, "blue", "purple", "magenta", "pink"]
    server.run(f"fill 8 {G + 3} {z - 2} 20 {G + 3} {z + 2} {GLASS}", f"fill 8 {G + 2} {z + 2} 20 {G + 2} {z + 2} {GLASS}")
    for index, name in enumerate(names):  # from 10 to 18, in the middle of the picture
        top = G + 2 if index < 9 else G + .6
        float_bubble(play, 10 + index % 9, top, z + (.5 if index < 9 else 2.5), "minecraft:paper", name)
    play.stand((14, G, z - 5), (14, G + 1.9, z + 1), 1.5)
    game.picture("dyed-bubbles")
    server.run("kill @e[type=bubbleworks:bubble]", "kill @e[type=minecraft:item]")
    # Ordinary and dyed bubbles in turn, seen through each other
    for depth, name in enumerate((None, "red", None, "lime", "blue")):
        float_bubble(play, 12.5 + depth * .3, G + 2.1, z - 1.5 + depth * .9, "minecraft:diamond", name)
    play.stand((12, G + 1, z - 4.2), (12.7, G + 2.5, z), 1.5)
    game.picture("dyed-bubbles-behind-each-other")
    server.run("kill @e[type=bubbleworks:bubble]", "kill @e[type=minecraft:item]")


def mob_ride(play):
    pos = (50, G, 8)
    play.bubbler(pos)
    play.server.run(f"fill 46 {G + 5} 5 54 {G + 5} 11 {STONE}")
    play.hold(None)
    play.motor(pos, 64)
    play.server.until("the Bubbler is ready", lambda: play.server.data(f"block {at(pos)}")["Work"] >= 1280)
    play.stand((50.5, G, 3.5), (50.5, G + 2.5, 8.5))
    play.server.run(f"summon minecraft:sheep 50.5 {G + 1} 8.5")
    play.check("a sheep on the Bubbler gets a bubble", lambda: (
        play.server.data("entity @e[type=bubbleworks:bubble,limit=1]") or {}).get("Passengers"))
    play.game.picture("sheep-takes-off")
    play.motor(pos, 0)
    play.check("and lands unharmed", lambda: play.server.count("@e[type=bubbleworks:bubble]") == 0 and (
        play.server.data("entity @e[type=minecraft:sheep,limit=1]") or {}).get("Health") == 8)
    play.server.run("kill @e[type=minecraft:sheep]", "kill @e[type=minecraft:item]")


def pool(play):
    server, game = play.server, play.game
    server.run(f"fill 60 {G - 3} 20 66 {G - 1} 26 bubbleworks:soap")
    play.hold(None)
    play.stand((63.5, G, 17.5), (63.5, G - 1, 22))
    game.picture("pool-from-above")
    play.stand((63.5, G - 3, 21.5), (63.5, G - 1.4, 26))
    game.picture("pool-from-inside")
    game.input("keydown", "space")
    play.check("a player swims up in Soap", lambda: server.data(f"entity {play.player}")["Pos"][1] > G - 1.5)
    game.picture("swimming")
    game.input("keyup", "space")
    server.run(f"tp {play.player} 63.5 {G + 15} 23.5")
    time.sleep(3)
    play.check("Soap breaks a fall", lambda: server.data(f"entity {play.player}")["Health"] == 20)
    play.stand((60, G, 12), (63.5, G, 23))


def goggles_help(play):
    """What goggles say about a Bubbler that has something to do, but can't."""
    server, game = play.server, play.game
    pos = (80, G, 8)
    server.run(f"setblock {at(pos)} {BUBBLER}[axis=x]")
    play.throw(pos, "minecraft:apple", 5)
    server.until("the items are in", lambda: play.waiting(pos) == {"minecraft:apple": 5})
    server.run(f"setblock 80 {G} 7 minecraft:air", f"setblock 80 {G + 1} 8 {GLASS}")

    def look(name):
        server.run(f"item replace entity {play.player} armor.head with create:goggles")
        play.stand((80.5, G, 5.5), (80.5, G + .6, 8))
        game.picture(f"goggles-{name}")

    play.hold(None)
    look("needs-rotation")
    play.motor(pos, 64)
    look("needs-soap")
    play.bubbler(pos, 1)
    look("needs-room")
    play.check("the Bubbler keeps its items while something is missing",
               lambda: play.waiting(pos) == {"minecraft:apple": 5})
    server.run(f"setblock 80 {G + 1} 8 minecraft:air")
    play.check("the Bubbler goes on once nothing is missing", lambda: play.waiting(pos) == {})
    play.motor(pos, 0)


def goggles_and_tooltips(play):
    server, game = play.server, play.game
    pos = (70, G, 8)
    server.run(f"setblock {at(pos)} {BUBBLER}[axis=x]")
    play.hold(None)
    server.run(f"item replace entity {play.player} armor.head with create:goggles")
    play.stand((70.5, G, 5.5), (70.5, G + .6, 8))
    game.picture("goggles-empty")
    play.bubbler(pos, 1)
    play.motor(pos, 64)
    server.run(f"item replace entity {play.player} armor.head with create:goggles")
    play.stand((70.5, G, 5.5), (70.5, G + .6, 8))
    game.picture("goggles")
    tooltips(play, BUBBLER, "")
    tooltips(play, CATCHER, "catcher-")


def tooltips(play, item, name):
    """The tooltips of a block and of a Soap Bucket in the inventory, and the Ponder scene of the block."""
    server, game = play.server, play.game
    play.hold(item)
    server.run(f"item replace entity {play.player} hotbar.1 with bubbleworks:soap_bucket")
    game.key("e")
    time.sleep(1)
    # The first slot of the hotbar, in an inventory of 176 x 166 in the middle of the screen
    left, top = (WIDTH // SCALE - 176) // 2, (HEIGHT // SCALE - 166) // 2
    if not name:
        game.point(left + 34, top + 150)
        game.picture("tooltip-soap-bucket")
    game.point(left + 16, top + 150)
    game.picture(f"{name}tooltip")
    game.input("keydown", "shift")
    time.sleep(0.5)
    game.picture(f"{name}tooltip-shift")
    game.input("keyup", "shift")

    # Holding W opens Ponder, which plays by itself. Until then, the edge of the inventory is light grey
    panel = game.color(left + 5, top + 80)
    game.input("keydown", "w")
    play.check(f"holding W opens the Ponder scene of {item}", lambda: game.color(left + 5, top + 80) != panel, 60)
    game.input("keyup", "w")
    time.sleep(1)
    game.point(WIDTH // SCALE // 2, HEIGHT // SCALE - 6)
    for step in range(13 if not name else 11):
        game.picture(f"{name}ponder-{step:02}")
        time.sleep(3)
    play.close_menus()


def catcher(play):
    """Places a Bubble Catcher against a chest, and sees what it does with a bubble."""
    server, game = play.server, play.game
    chest, net = (90, G + 1, 10), (90, G + 1, 9)
    contents = lambda: stacks(server.data(f"block {at(chest)}"))
    # The last one that goggles_help made may still float around
    server.run("kill @e[type=bubbleworks:bubble]", f"setblock 90 {G} 10 {STONE}", f"setblock {at(chest)} minecraft:chest[facing=east]",
               f"fill 90 {G + 2} 5 90 {G + 2} 9 {GLASS}")
    play.hold(CATCHER)
    play.stand((90.5, G, 7.5), (90.5, G + 1.5, 10))
    game.input("keydown", "shift")
    time.sleep(0.3)
    game.click(3)
    game.input("keyup", "shift")
    play.check("a Bubble Catcher goes on the side of a chest", lambda: server.is_block(net, CATCHER + "[facing=north]")
               and play.inventory() == {})

    def look(name):
        server.run(f"item replace entity {play.player} armor.head with create:goggles")
        # At the frame, because a bubble can be in front of the net
        play.stand((89.5, G, 6.8), (90.5, G + 1.06, 9.65))
        game.picture(f"catcher-{name}")

    def bubble():
        count = "Count:9b" if play.old else "count:9"
        server.run(f'summon bubbleworks:bubble 90.5 {G + 1} 7.5 '
                   f'{{Size:0.75f,Motion:[0.0d,0.0d,0.2d],Item:{{id:"minecraft:diamond",{count}}}}}')

    play.hold(None)
    look("fills")
    bubble()
    play.check("it puts what is in a bubble into the chest", lambda: contents() == {"minecraft:diamond": 9})
    server.run(f"setblock {at(chest)} minecraft:air", f"setblock {at(chest)} minecraft:chiseled_stone_bricks",
               "kill @e[type=minecraft:item]")
    time.sleep(1)
    bubble()
    time.sleep(2)
    look("needs-target")
    server.run(f"setblock {at(chest)} minecraft:hopper",
               *(f"item replace block {at(chest)} container.{slot} with minecraft:dirt 64" for slot in range(5)))
    time.sleep(1)
    look("needs-space")
    play.check("a bubble waits at the net while there is no space", lambda: server.count(
        "@e[type=bubbleworks:bubble]") == 1)
    server.run(f"item replace block {at(chest)} container.2 with minecraft:air")
    play.check("and goes in once there is", lambda: contents().get("minecraft:diamond") == 9
               and server.count("@e[type=bubbleworks:bubble]") == 0)

    play.hold("create:wrench")
    play.stand((90.5, G, 7.3), (90.5, G + 1.5, 9.8))
    game.input("keydown", "shift")
    time.sleep(0.3)
    game.click(3)
    game.input("keyup", "shift")
    play.check("a wrench picks it up", lambda: server.is_block(net, "minecraft:air")
               and play.inventory().get(CATCHER) == 1)

    for index, facing in enumerate(("north", "south", "east", "west", "up", "down")):
        server.run(f"setblock {84 + index * 2} {G + 1} 20 {CATCHER}[facing={facing}]")
    play.hold(None)
    play.stand((90, G + 1, 16.5), (89.5, G + 1.5, 20))
    game.picture("catchers-all-ways")


STEPS = [tank_and_items, bubbles_in_the_air, views, dyes, mob_ride, pool, goggles_help, catcher, goggles_and_tooltips]


def test(target):
    pictures = WORK / "screenshots" / target.name
    shutil.rmtree(pictures, ignore_errors=True)
    pictures.mkdir(parents=True)
    folder, port = run_folder(target, "server"), free_port()
    server_files(folder, port)
    shutil.rmtree(folder / "world", ignore_errors=True)
    init = WORK / f"client-{target.name}.gradle"
    init.write_text(INIT % (port, WIDTH, HEIGHT))

    server, game = None, None
    try:
        server = Server(["./gradlew", "-I", str(init), *target.server], ROOT / target.folder, gradle_env(target),
                        WORK / "logs" / f"{target.name}-client-server.log")
        server.wait_until_started()
        calm_world(server)
        game = Game(target, init, pictures)
        pattern, seen = r"\S+ (joined the game|lost connection)", len(server.lines)
        until = time.time() + 900
        while not any(re.search(pattern, line) for line in server.lines[seen:]):
            if not game.running() or time.time() > until:
                raise Failure(f"the game doesn't join, see {game.log.log}")
            time.sleep(0.5)
        joined = server.lines[server.wait_for(pattern, 5, seen)]
        if "lost connection" in joined:
            raise Failure(joined)
        print("    ok      the game starts and joins", flush=True)
        player = joined.split(" joined the game")[0].split()[-1]
        server.run(f"gamemode survival {player}")
        play = Play(target, server, game, player)
        play.stand((8.5, G, 4.5), (8.5, G, 9))
        time.sleep(8)
        game.focus()
        for step in STEPS:
            server.run(f"clear {player}", "kill @e[type=minecraft:item]")
            step(play)
        if not game.running():
            raise Failure(f"the game stopped, see {game.log.log}")
        for side in (game.log, server):
            complaints = side.complaints()
            if complaints:
                play.failed += 1
                print("    FAILED  errors about bubbleworks:\n        " + "\n        ".join(complaints[:5]), flush=True)
        if not play.failed:
            print("    ok      no errors about bubbleworks", flush=True)
        server.stop()
        return not play.failed
    finally:
        if game:
            game.close()
        if server:
            kill_in(folder)
            server.kill()


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--accept-eula", action="store_true", help="accept https://aka.ms/MinecraftEULA")
    parser.add_argument("--only", action="append", metavar="NAME", help=", ".join(t.name for t in TARGETS))
    options = parser.parse_args()
    if not options.accept_eula:
        parser.error("the server needs --accept-eula, see https://aka.ms/MinecraftEULA")
    # So that a test that is stopped halfway doesn't leave the game running
    signal.signal(signal.SIGTERM, lambda *_: sys.exit(1))
    failed = []
    for target in pick_targets(options.only):
        print(target.name, flush=True)
        good = False
        try:
            good = test(target)
        except Exception as error:
            if not isinstance(error, Failure):
                traceback.print_exc()
            print(f"    FAILED  {error}", flush=True)
        if not good:
            failed.append(target.name)
    print(f"FAILED: {', '.join(failed)}" if failed else "Everything passed. Now look at build/test/screenshots")
    sys.exit(bool(failed))


if __name__ == "__main__":
    main()
