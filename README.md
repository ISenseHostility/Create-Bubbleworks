# Create: Bubbleworks

Float your items and mobs around the factory in soap bubbles.

An addon for [Create](https://modrinth.com/mod/create) on Minecraft 1.21.1 (NeoForge). Requires Create 6.0.10 or a newer 6.0 version.

## How it works

1. **Make soap.** Mix 1000 mB of water with a slimeball and bone meal in a Mechanical Mixer. No heat needed.
2. **Craft a Mechanical Bubbler:** a shaft above a basin, with a copper sheet on each side of the basin.
3. **Set it up.** Connect a shaft to either side with a round hole, then pipe or pour in soap. Add items by funnel, belt, or just by dropping them on top.

In-game, hold Shift over the Bubbler for a summary, or hold W to watch its Ponder scene.

The Bubbler wraps each stack of items in a bubble and lets it float up. It also bubbles small mobs, up to 1.5 blocks tall and wide, that stand on top of it.

### Bubbles

- They rise until they touch a block, then pop and drop what they carry.
- Encased Fans push them around.
- They slide along glass without popping, so a glass roof and a fan make a bubble conveyor.
- Hitting or shooting a bubble pops it. Otherwise it pops by itself after a minute.
- Mobs take normal fall damage when their bubble pops.

### Numbers

| | |
|---|---|
| Stress impact | 2 SU per RPM |
| Speed | 1 bubble per second at 64 RPM, 4 per second at 256 RPM |
| Soap | 50 mB per item bubble, 200 mB per mob bubble |
| Tank | 2000 mB |

## For modpacks

These tags can be changed with a datapack:

| Tag | Type | Meaning |
|---|---|---|
| `bubbleworks:bubble_safe` | block | Blocks that bubbles slide along. Glass by default. |
| `bubbleworks:bubble_immune` | entity type | Mobs that can never be bubbled. Bosses by default. |
| `bubbleworks:soap` | fluid | Fluids the Bubbler accepts. |

## Building

Needs Java 21.

```bash
./gradlew build
```

The jar ends up in `build/libs`. To play with the mod in a development client, or to run the in-game tests:

```bash
./gradlew runClient
```

```bash
./gradlew runGameTestServer
```

## License

[MIT](LICENSE). This is a fan-made addon, not made or endorsed by the Create team or Mojang.
