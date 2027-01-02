<div align="center">

<img src="branding/banner.gif" alt="Create: Bubbleworks. Items and small mobs, wrapped in soap bubbles and sent floating!" width="100%">

[![Minecraft LTS: 1.20.1, 1.21.1, 26.1.2, 26.2, 26.3](https://img.shields.io/badge/Minecraft%20LTS-1.20.1%20%7C%201.21.1%20%7C%2026.1.2%20%7C%2026.2%20%7C%2026.3-7fe0ea?style=for-the-badge&labelColor=0f2436)](#supported-versions)
[![Tests](https://img.shields.io/github/actions/workflow/status/ISenseHostility/Create-Bubbleworks/build.yml?branch=main&style=for-the-badge&label=Tests&labelColor=0f2436)](https://github.com/ISenseHostility/Create-Bubbleworks/actions/workflows/build.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-f29ad0?style=for-the-badge&labelColor=0f2436)](LICENSE)

<a href="https://www.curseforge.com/minecraft/mc-mods/create-bubbleworks"><img src="branding/badges/curseforge.png" alt="Download on CurseForge" height="40"></a>
<a href="https://www.curseforge.com/minecraft/mc-mods/create"><img src="branding/badges/requires-create.png" alt="Requires Create" height="40"></a>
<br>
<a href="https://fabricmc.net/use/"><img src="branding/badges/fabric.png" alt="Runs on Fabric" height="40"></a>
<a href="https://files.minecraftforge.net/"><img src="branding/badges/forge.png" alt="Runs on Forge" height="40"></a>
<a href="https://neoforged.net/"><img src="branding/badges/neoforge.png" alt="Runs on NeoForge" height="40"></a>
<br>
<a href="#supported-versions"><img src="branding/badges/lts-1.20.1.png" alt="Minecraft 1.20.1, long-term support" height="40"></a>
<a href="#supported-versions"><img src="branding/badges/lts-1.21.1.png" alt="Minecraft 1.21.1, long-term support" height="40"></a>
<a href="#supported-versions"><img src="branding/badges/lts-26.x.png" alt="Minecraft 26.1.2 to 26.3, long-term support" height="40"></a>

[Features](#features) · [How it works](#how-it-works) · [Recipes](#recipes) · [Installation](#installation) · [Supported versions](#supported-versions) · [Compatibility](#compatibility) · [FAQ](#faq) · [Building](#building) · [Publishing](#publishing) · [Support](#support)

</div>

<a name="about"></a>
<img src="branding/headers/about.gif" alt="About" width="100%">

**Create: Bubbleworks** is a small addon for [Create](https://www.curseforge.com/minecraft/mc-mods/create) that moves your things by bubble. The **Mechanical Bubbler** wraps every stack of items you give it in a soap bubble, which floats up and away. Blow it along with a fan, guide it with glass, and catch it with a net in front of your chest. Small mobs get a ride too.

<div align="center">
<img src="branding/in-game/overview.png" alt="In the game: one Bubbler sends items along a glass roof to a brick wall, another sends pigs into the sky" width="640">
</div>

<a name="features"></a>
<img src="branding/headers/features.gif" alt="Features" width="100%">

- **🫧 A bubble for every stack:** feed the Bubbler by belt, funnel or hand, or just drop items on top. Each stack gets a bubble of its own.
- **🐑 Mobs can fly:** a sheep, pig, chicken or any other mob of up to 1.5 blocks that stands on the Bubbler is wrapped up as well. It lands unharmed when its bubble pops, as long as it doesn't fall far.
- **🌬️ Steer with air:** Encased Fans push bubbles along, just like they push you.
- **🪟 Glass is safe:** bubbles slide along glass, so you can build roofs, tubes and shafts for them. Any other block pops them, and what's inside drops.
- **🥅 Nothing on the floor:** the **Bubble Catcher** is a net that empties bubbles into the chest, belt or Depot behind it. Without space for the items, it holds on to the bubble until there is some.
- **🧼 Real soap:** a new fluid from slime, bone meal and water. Pump it, bucket it, or fill a pool with it. A fan that blows through it washes items, just like with water.
- **🎨 Bubbles in every color:** use a dye on the Bubbler, and its bubbles come out in that color, so that you can tell your lines apart. A Water Bucket washes it off again.
- **⚙️ Runs on rotation:** the faster the shaft turns, the more bubbles you get.
- **🥽 At home in Create:** Ponder scenes, goggle readouts, stress and Create's own item tooltips. Goggles also show what the next bubble is for, and what it's still waiting for, or where a Bubble Catcher puts its items. A comparator shows how much Soap is left.

<a name="how-it-works"></a>
<img src="branding/headers/how-it-works.gif" alt="How it works" width="100%">

<img src="branding/how-it-works.gif" alt="Soap it with a bucket, spin it with a shaft, load it with items or a mob, steer it with fans and glass" width="100%">

1. **Soap it.** Right-click the Bubbler with a Soap Bucket, or pump Soap in with pipes. The tank holds 2 buckets.
2. **Spin it.** A shaft goes in on either end. At 64 RPM, it blows one bubble per second.
3. **Load it.** Items can come from a belt, a funnel, your hand or the sky. Right-click the top of the Bubbler to put in what you hold. An empty hand takes waiting items back out.
4. **Steer it.** Aim a fan at the bubble, and lead it along glass. Any other block pops it, and the items drop.
5. **Catch it.** Sneak and right-click a chest, a belt or a Depot with a Bubble Catcher, and lead the bubble into the net. What was inside goes straight in.

| | Item bubble | Mob bubble |
| --- | --- | --- |
| **Soap** | 50 mB, so 20 per bucket | 200 mB, so 5 per bucket |
| **Carries** | One stack | One mob of up to 1.5 blocks |
| **Pops** | On touching a block that isn't glass, when hit, or after a minute | The same |
| **At a Bubble Catcher** | The items go into the block behind it | Pops, and the mob gets off in front of it |

<div align="center">
<img src="branding/in-game/goggles.png" alt="In the game: Engineer's Goggles show the stress and the soap in the tank" width="560">
</div>

> [!TIP]
> Hold **W** while hovering over the Mechanical Bubbler or the Bubble Catcher in your inventory to Ponder it.

<div align="center">
<img src="branding/in-game/ponder.png" alt="In the game: the Ponder scene, with a sheep in a bubble" width="560">
</div>

<a name="recipes"></a>
<img src="branding/headers/recipes.gif" alt="Recipes" width="100%">

<img src="branding/recipes.gif" alt="Mechanical Bubbler: a shaft over a basin, with a copper sheet on either side of the basin. Soap: a slime ball, bone meal and a bucket of water, mixed in a basin. Bubble Catcher: three string above a copper sheet, an Andesite Funnel and another copper sheet." width="100%">

- **Mechanical Bubbler:** a shaft above a basin, with a copper sheet on either side of the basin.
- **Bubble Catcher:** three string above an Andesite Funnel, with a copper sheet on either side of the funnel.
- **Soap:** a slime ball, bone meal and 1 bucket of water in a basin under a Mechanical Mixer make 1 bucket of Soap.

<a name="installation"></a>
<img src="branding/headers/installation.gif" alt="Installation" width="100%">

Download the file for your Minecraft version and loader from [CurseForge](https://www.curseforge.com/minecraft/mc-mods/create-bubbleworks) and put it in your `mods` folder, together with what it needs:

| Minecraft | Loader | Also needs |
| --- | --- | --- |
| 26.1.2, 26.2, 26.3 | [Fabric](https://fabricmc.net/use/) | [Create Fly](https://www.curseforge.com/minecraft/mc-mods/create-fly), [Fabric API](https://www.curseforge.com/minecraft/mc-mods/fabric-api) |
| 26.1.2, 26.2, 26.3 | [NeoForge](https://neoforged.net/) | [Create: Adapted](https://www.curseforge.com/minecraft/mc-mods/create-adapted) 1.31 or newer, with [Create 6.0.10 for 1.21.1](https://www.curseforge.com/minecraft/mc-mods/create/files/all?version=1.21.1) for its textures, see below |
| 1.21.1 | [NeoForge](https://neoforged.net/) | [Create](https://www.curseforge.com/minecraft/mc-mods/create) 6.0.10 or newer |
| 1.21.1 | [Fabric](https://fabricmc.net/use/) | [Create Refabricated](https://github.com/The-Refabricators/Create/releases) 6.0.0.0 or newer, [Fabric API](https://www.curseforge.com/minecraft/mc-mods/fabric-api) |
| 1.20.1 | [Forge](https://files.minecraftforge.net/) or [NeoForge](https://neoforged.net/) | [Create](https://www.curseforge.com/minecraft/mc-mods/create) 6.0.8 or newer |
| 1.20.1 | [Fabric](https://fabricmc.net/use/) | [Create Fabric](https://www.curseforge.com/minecraft/mc-mods/create-fabric) 6.0.8.1 or newer, [Fabric API](https://www.curseforge.com/minecraft/mc-mods/fabric-api) |

Create Refabricated isn't on CurseForge, so launchers can't install it for you: download `create-fabric-1.21.1-….jar` from [its page on GitHub](https://github.com/The-Refabricators/Create/releases) and put it in your `mods` folder yourself. "Create Refab" on CurseForge is a different mod.

Create: Adapted comes without Create's textures and sounds, so on NeoForge 26.x you have to add those once:

1. Put Create: Adapted and Bubbleworks in your `mods` folder, and start the game. That makes the folder `config/create-adapted/external-assets`.
2. Download [`create-1.21.1-6.0.10.jar`](https://www.curseforge.com/minecraft/mc-mods/create/files/all?version=1.21.1), and put it in that folder. **Not** in `mods`, even though it's a mod.
3. Start the game again.

A server doesn't need that second jar.

In multiplayer, both the server and the players need it, just like Create.

<a name="supported-versions"></a>
<img src="branding/headers/supported-versions.gif" alt="Supported versions" width="100%">

Every version below is a long-term support (**LTS**) version: they all get new features and bug fixes.

| Minecraft | Folder | Fabric | Forge | NeoForge | Support |
| --- | --- | :---: | :---: | :---: | --- |
| 26.3 | [`26.x`](26.x) | ✅ |  | ✅ | Latest, LTS |
| 26.2 | [`26.x`](26.x) | ✅ |  | ✅ | LTS |
| 26.1.2 | [`26.x`](26.x) | ✅ |  | ✅ | LTS |
| 1.21.1 | [`1.21.1`](1.21.1) | ✅ |  | ✅ | LTS |
| 1.20.1 | [`1.20.1`](1.20.1) | ✅ | ✅ | ✅ | LTS |

There is no official Create for Minecraft 26.x yet, nor for Fabric 1.21.1, so those files are for unofficial ports: [Create Fly](https://www.curseforge.com/minecraft/mc-mods/create-fly) by ZurrTum on Fabric 26.x, [Create: Adapted](https://www.curseforge.com/minecraft/mc-mods/create-adapted) by AlexSensey on NeoForge 26.x, and [Create Refabricated](https://github.com/The-Refabricators/Create/releases) by The Refabricators on Fabric 1.21.1. They can have bugs of their own, so please don't report those to the Create team. Create: Adapted calls itself early and experimental, so make a backup of your world before you add it. Create stopped at 1.20.1 on Forge.

<a name="compatibility"></a>
<img src="branding/headers/compatibility.gif" alt="Compatibility" width="100%">

Modpacks and other mods can change what bubbles do with these tags:

| Tag | What it does |
| --- | --- |
| Block tag `bubbleworks:bubble_safe` | Bubbles slide along these blocks. Contains glass, glass panes and Create's framed glass |
| Entity type tag `bubbleworks:bubble_immune` | These mobs are never wrapped in a bubble. Contains bosses, and mobs that other mods mark as impossible to capture |
| Fluid tag `bubbleworks:soap` | Fluids that the Bubbler accepts |

<a name="faq"></a>
<img src="branding/headers/faq.gif" alt="FAQ" width="100%">

**My Bubbler spins, but there are no bubbles.**<br>
Look at it with goggles on: below *Next Bubble*, they show the stack or the mob that waits, and what's missing. It needs at least 50 mB of Soap for items and 200 mB for a mob, and the space above it has to be free of blocks. If no stack and no mob is listed there, it has nothing to wrap.

**My bubbles pop right away.**<br>
Something touches them. An item bubble is ¾ of a block wide, so it fits through a shaft of one block, but the walls have to be glass. Bubbles don't mind each other.

**Which mobs fit?**<br>
Any mob that is no wider and no taller than 1.5 blocks, such as sheep, pigs, chickens, wolves, spiders and baby zombies. Players and bosses don't.

**My bubble hangs at the net of a Bubble Catcher.**<br>
Its items don't fit into the block behind the net, or there is nothing that takes items. Look at the frame around the net with goggles on, and they tell which of the two. It goes in as soon as it can, but like any other bubble, it pops after a minute and drops what's left.

**What can go behind a Bubble Catcher?**<br>
Anything that a hopper or a funnel can put items into: chests, barrels, Item Vaults, belts, Depots, basins, and even another Bubbler.

**Do I lose the items when a bubble pops?**<br>
No. They drop where the bubble was. A bubble that touches nothing pops by itself after a minute.

**Can I pop a bubble myself?**<br>
Yes, hit it. Of course you can.

**How do I color my bubbles?**<br>
Right-click the Bubbler with any dye, or let a Deployer do it. That uses up one dye, and colors every bubble from then on. Goggles show the color. Right-click it with a Water Bucket to get ordinary bubbles back: the bucket stays full, but the dye is gone, just like when you pick the Bubbler up.

**How much stress does it use?**<br>
2 SU for every RPM, so 128 SU at 64 RPM.

**Can redstone tell when the Soap runs out?**<br>
Yes, with a comparator next to the Bubbler. It gives 15 for a full tank, and 0 when there is less than 50 mB left, which is too little for a bubble of items.

**Can a dispenser use Soap Buckets?**<br>
Yes. It pours the Soap out in front of it.

<a name="building"></a>
<img src="branding/headers/building.gif" alt="Building from source" width="100%">

Each generation of Minecraft has a folder with its own Gradle build. Textures, models, texts and the Ponder schematic are the same everywhere, and live in [`shared/`](shared). The version and other details of the mod are in [`mod.properties`](mod.properties).

| Folder | Java | Build | Jars end up in |
| --- | --- | --- | --- |
| [`26.x`](26.x) | 25 | `./gradlew build -Pmc=26.3` (or `26.2`, `26.1`) | `26.x/fabric/build/libs`, `26.x/neoforge/build/libs` |
| [`1.21.1`](1.21.1) | 21 | `./gradlew build` | `1.21.1/neoforge/build/libs`, `1.21.1/fabric/build/libs` |
| [`1.20.1`](1.20.1) | 21 and 17 | `./gradlew build` | `1.20.1/forge/build/libs`, `1.20.1/fabric/build/libs` |

These work in every folder. Put `:fabric:`, `:neoforge:` (26.x and 1.21.1) or `:forge:` (1.20.1) in front, and for 26.x, add `-Pmc=…` as well:

| Command | What it does |
| --- | --- |
| `./gradlew runClient` | Starts the game with Create and the mod |
| `./gradlew runGameTestServer` | Runs the in-game tests |
| `./gradlew curseforge` | Uploads the jar, see [Publishing](#publishing) |

Almost everything is in `common/`, and each loader has a small folder of its own. In `26.x`, each Minecraft version also has a file in [`versions/`](26.x/versions), and the code that differs between them is in the `src/before_…` and `src/from_…` folders. Create Fly has its classes in other packages than Create, so there, the build for Fabric changes the imports of `common/` with the list in [`create-fly-names.properties`](26.x/fabric/create-fly-names.properties). The Forge jar runs on NeoForge 1.20.1 too: add `-Pneoforge` to test it there.

**Tests with the finished jars:** [`tools/`](tools) has two scripts, for Linux. They download Minecraft servers, so they ask you to accept its [EULA](https://aka.ms/MinecraftEULA) with `--accept-eula`. Add `--only fabric-26.3` to try a single file.

| Command | What it does |
| --- | --- |
| `python3 tools/test_jars.py` | Puts the jars on real servers with the newest Create, runs a bubble line, and opens a world of the last release |
| `python3 tools/client_test.py` | Plays the game with mouse and keyboard, on a screen that isn't there, and takes screenshots |

**Branding:** the images are drawn in code as well. See [`branding/`](branding).

<a name="publishing"></a>
<img src="branding/headers/publishing.gif" alt="Publishing" width="100%">

The [publish-curseforge](https://github.com/ISenseHostility/Create-Bubbleworks/actions/workflows/publish-curseforge.yml) workflow builds and tests each version, then uploads the files to CurseForge. It only runs when somebody starts it. It needs two things, once, under *Settings → Secrets and variables → Actions*:

| Kind | Name | Value |
| --- | --- | --- |
| Secret | `CURSEFORGE_TOKEN` | A [CurseForge API token](https://legacy.curseforge.com/account/api-tokens) |
| Variable | `CURSEFORGE_PROJECT_ID` | The number under *Project ID* on the CurseForge page |

For a new release:

1. Raise `mod_version` in [`mod.properties`](mod.properties), and describe the changes in [`CHANGELOG.md`](CHANGELOG.md).
2. Go to *Actions → publish-curseforge → Run workflow*, and tick the versions to publish.
3. Tick *Dry run* the first time. It checks everything, but uploads nothing.

What was uploaded is written down in [`releases.json`](releases.json).

The text for the CurseForge page is in [`curseforge.html`](curseforge.html). Paste it into the source view of the description editor.

<a name="support"></a>
<img src="branding/headers/support.gif" alt="Support" width="100%">

Found a bug, or have an idea? Open an [issue](https://github.com/ISenseHostility/Create-Bubbleworks/issues). For a bug, please include your Minecraft, loader and Create versions, and your `latest.log`.

Create: Bubbleworks is a fan-made addon. It isn't made or endorsed by the Create team or Mojang.

<img src="branding/footer.gif" alt="Keep it bubbly. No sheep were popped in the making of this addon." width="100%">

<div align="center">

© 2026 ISenseHostility, under the [MIT License](LICENSE)

</div>
