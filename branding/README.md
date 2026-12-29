<img src="logo.gif" alt="Create: Bubbleworks" width="520">

# Branding

The logo, banners, diagrams, section headers and badges for Create: Bubbleworks. They are all pixel art drawn in code,
from the HTML pages in [`src/`](src), and rendered with Chromium, so they stay crisp and can be rendered again when
something changes.

## Assets

| File | Size | Used for |
| --- | --- | --- |
| [`icon.png`](icon.png) | 512 × 512 | Project avatar on CurseForge |
| [`icon.gif`](icon.gif) | 512 × 512 | The same icon, wobbling |
| [`logo.gif`](logo.gif) | 1465 × 300 | Icon and wordmark, transparent background |
| [`banner.gif`](banner.gif) | 1600 × 512 | Animated banner at the top of the README and the CurseForge page |
| [`how-it-works.gif`](how-it-works.gif) | 1600 × 464 | The four steps, animated |
| [`recipes.gif`](recipes.gif) | 1600 × 496 | Both recipes, animated |
| [`footer.gif`](footer.gif) | 1600 × 208 | Animated closing banner |
| [`headers/`](headers) | 1600 × 160 | Animated section headers |
| [`badges/`](badges) | 80 px high | Download, loader, LTS and dependency badges. Show them at `height="40"` |
| [`in-game/`](in-game) | varies | Pictures taken in the game |
| [`../shared/src/main/resources/bubbleworks.png`](../shared/src/main/resources/bubbleworks.png) | 256 × 256 | The mod icon in the game |

Every animation has a `.png` next to it with the same picture, standing still: its first frame. The badges are rendered at twice their
display size, so they stay sharp on high-density screens.

## Where they're used

- [`README.md`](../README.md) uses relative paths.
- [`curseforge.html`](../curseforge.html) loads the images from
  `https://raw.githubusercontent.com/ISenseHostility/Create-Bubbleworks/main/branding/…`, so changes show up there once
  they are on the `main` branch.

## Rendering

```bash
cd branding
npm install
npx playwright install chromium
npm run render              # everything
npm run render -- headers/  # only outputs whose path contains "headers/"
npm run render -- .gif      # only what moves
```

[`render.js`](render.js) lists every output. To add a section header or badge, add a line to its `headers` or `badges`
list and render again.

| Source | What it draws |
| --- | --- |
| [`src/lib/pixel.js`](src/lib/pixel.js) | Palette, sprites (bubbles, sheep, Bubbler, icons) and helpers for dithering, glows and frames |
| [`src/lib/base.css`](src/lib/base.css) | Fonts, the wordmark style and chips |
| [`src/banner.html`](src/banner.html), [`src/footer.html`](src/footer.html) | The banners |
| [`src/header.html`](src/header.html) | Section headers |
| [`src/badge.html`](src/badge.html) | Badges |
| [`src/how-it-works.html`](src/how-it-works.html), [`src/recipes.html`](src/recipes.html) | The diagrams |
| [`src/icon.html`](src/icon.html), [`src/logo.html`](src/logo.html) | Icon and logo |

Everything that moves comes back to where it started, so all animations loop.

## Palette

| Colour | Hex | Used for |
| --- | --- | --- |
| Ink | `#08131f` | Outlines |
| Deep water | `#0f2539` `#1d4661` `#387896` | Walls, panels, badges |
| Soap film | `#7fe0ea` `#c4f6f6` | Bubbles |
| Shimmer | `#f29ad0` `#b7a2f7` `#a4f0cf` | Pink, lilac and mint in the film |
| Copper | `#cf6f42` `#f5a878` | The Bubbler, frames |
| Brass | `#dba13c` `#ffd978` | Fittings, LTS badges |
| Cream | `#f4e4c1` | Text |

## Credits

- Fonts: Jersey 10, Silkscreen and Pixelify Sans, under the SIL Open Font License ([`src/fonts/OFL.txt`](src/fonts/OFL.txt)).
- CurseForge and GitHub glyphs: [Simple Icons](https://simpleicons.org) (CC0).
- Everything else is drawn for this mod, under its [MIT License](../LICENSE). No Minecraft or Create textures are used,
  apart from what is visible in the pictures in `in-game/`.
