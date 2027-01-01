/*
 * Create: Bubbleworks: a tiny pixel-art engine shared by every branding page.
 *
 * Art is drawn on small canvases (1 canvas pixel = 1 art pixel) and scaled up
 * with nearest-neighbour sampling, so every output image stays crisp.
 * Everything is deterministic: random scenery uses a seeded generator, and
 * everything that moves comes back to where it started, so animations loop.
 */
(function (global) {
  'use strict';

  // ---------------------------------------------------------------- palette
  const C = {
    ink: '#08131f',        // outlines

    // Deep end: the wash house with its lights down.
    w0: '#0a1a29',
    w1: '#0f2539',
    w2: '#15344c',
    w3: '#1d4661',
    w4: '#285c7a',
    w5: '#387896',
    w6: '#5a9db6',
    w7: '#90c8d6',

    // Soap film.
    film: '#7fe0ea',
    filmLight: '#c4f6f6',
    filmWhite: '#f4ffff',
    pink: '#f29ad0',
    pinkLight: '#ffd3ec',
    pinkDark: '#b45f9d',
    lilac: '#b7a2f7',
    mint: '#a4f0cf',

    copper: '#cf6f42',
    copperLight: '#f5a878',
    copperPale: '#ffd9b8',
    copperDark: '#93452b',
    copperDeep: '#5a291d',

    brass: '#dba13c',
    brassLight: '#ffd978',
    brassPale: '#fff3c4',
    brassDark: '#a26a22',

    white: '#ffffff',
    cream: '#f4e4c1',
    creamLight: '#fffaea',
    creamDim: '#dcc499',
    creamDark: '#ae8f66',

    // Andesite.
    a0: '#1f242c',
    a1: '#363c46',
    a2: '#545b66',
    a3: '#737a84',
    a4: '#949ba2',
    a5: '#bcc3c7',

    slime: '#74c05a',
    slimeLight: '#b6ec93',
    slimePale: '#ecffd8',
    slimeDark: '#47883d',

    apple: '#e0342b',
    appleLight: '#ff8a68',
    appleDark: '#8f1a1f',

    brick: '#a8523f',
    brickLight: '#cb7357',
    brickDark: '#7a3630',
    mortar: '#4e2a2e',

    wood: '#8a5a36',
    woodLight: '#b98450',
    woodDark: '#5f3a22',
    woodDeep: '#3a2115',
  };

  // ----------------------------------------------------------------- random
  function rng(seed) {
    let a = seed >>> 0;
    return function () {
      a = (a + 0x6d2b79f5) >>> 0;
      let t = a;
      t = Math.imul(t ^ (t >>> 15), t | 1);
      t ^= t + Math.imul(t ^ (t >>> 7), t | 61);
      return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
    };
  }

  // ---------------------------------------------------------------- canvas
  function canvas(w, h) {
    const c = document.createElement('canvas');
    c.width = w;
    c.height = h;
    const ctx = c.getContext('2d');
    ctx.imageSmoothingEnabled = false;
    return c;
  }

  function px(ctx, x, y, color) {
    if (!color) return;
    ctx.fillStyle = color;
    ctx.fillRect(x, y, 1, 1);
  }

  function rect(ctx, x, y, w, h, color) {
    ctx.fillStyle = color;
    ctx.fillRect(x, y, w, h);
  }

  /** Nearest-neighbour upscale of an art canvas into a new canvas. */
  function scaled(src, s) {
    const c = canvas(src.width * s, src.height * s);
    const ctx = c.getContext('2d');
    ctx.imageSmoothingEnabled = false;
    ctx.drawImage(src, 0, 0, c.width, c.height);
    return c;
  }

  /** Shades a hex colour by factor `f` (below 1 darkens, above 1 lightens). */
  function shade(hex, f) {
    return '#' + [0, 2, 4].map((i) => Math.max(0, Math.min(255,
      Math.round(parseInt(hex.slice(1 + i, 3 + i), 16) * f))).toString(16).padStart(2, '0')).join('');
  }

  // ------------------------------------------------------------- dithering
  const BAYER4 = [
    [0, 8, 2, 10],
    [12, 4, 14, 6],
    [3, 11, 1, 9],
    [15, 7, 13, 5],
  ];

  /** Picks between two colours using an ordered dither (t in 0..1). */
  function dither(x, y, t, a, b) {
    return (BAYER4[y & 3][x & 3] + 0.5) / 16 < t ? b : a;
  }

  /** Vertical gradient through `stops` (array of colours) with ordered dithering. */
  function vGradient(ctx, x0, y0, w, h, stops) {
    const n = stops.length - 1;
    for (let y = 0; y < h; y++) {
      const f = (y / Math.max(1, h - 1)) * n;
      const i = Math.min(n - 1, Math.floor(f));
      const t = f - i;
      for (let x = 0; x < w; x++) {
        px(ctx, x0 + x, y0 + y, dither(x0 + x, y0 + y, t, stops[i], stops[i + 1]));
      }
    }
  }

  /** Soft circular glow made of dithered rings, drawn only where `mask` allows. */
  function glow(ctx, cx, cy, radius, colors, mask, squash = 1) {
    const n = colors.length;
    for (let y = Math.floor(cy - radius); y <= cy + radius; y++) {
      for (let x = Math.floor(cx - radius); x <= cx + radius; x++) {
        if (mask && !mask(x, y)) continue;
        const d = Math.hypot(x + 0.5 - cx, (y + 0.5 - cy) / squash) / radius;
        if (d >= 1) continue;
        const f = (1 - d) * n; // 0 at the rim, n at the centre
        const i = Math.floor(f);
        const t = f - i;
        if (i === 0) {
          if ((BAYER4[y & 3][x & 3] + 0.5) / 16 < t) px(ctx, x, y, colors[0]);
        } else {
          px(ctx, x, y, dither(x, y, t, colors[i - 1], colors[Math.min(i, n - 1)]));
        }
      }
    }
  }

  // ---------------------------------------------------------------- sprites
  /**
   * A sprite from an ASCII map. `.` and space are transparent; every other
   * character is looked up in `pal`.
   */
  function sprite(rows, pal) {
    const w = rows[0].length;
    rows.forEach((r, i) => {
      if (r.length !== w) throw new Error(`sprite row ${i} is ${r.length} wide, expected ${w}`);
      [...r].forEach((ch) => {
        if (ch !== '.' && ch !== ' ' && !(ch in pal)) throw new Error(`no colour for '${ch}'`);
      });
    });
    const data = rows.map((r) => [...r].map((ch) => (ch === '.' || ch === ' ' ? null : pal[ch])));
    return { w, h: rows.length, data };
  }

  /**
   * A shaded sprite from an inside-test: pixels touching the outside on the top
   * or left get the light shade, on the bottom or right the dark shade, and a
   * one-pixel outline is added around the shape (so the sprite grows by 2).
   */
  function bevel(w, h, inside, col) {
    const ins = (x, y) => x >= 0 && y >= 0 && x < w && y < h && inside(x, y);
    const data = [];
    for (let y = -1; y <= h; y++) {
      const row = [];
      for (let x = -1; x <= w; x++) {
        let c = null;
        if (ins(x, y)) {
          if (!ins(x, y - 1) || !ins(x - 1, y)) c = col.light || col.fill;
          else if (!ins(x, y + 1) || !ins(x + 1, y)) c = col.dark || col.fill;
          else c = col.fill;
          if (col.paint) c = col.paint(x, y, c) || c;
        } else if (col.outline && (ins(x - 1, y) || ins(x + 1, y) || ins(x, y - 1) || ins(x, y + 1))) {
          c = col.outline;
        }
        row.push(c);
      }
      data.push(row);
    }
    return { w: w + 2, h: h + 2, data };
  }

  /** Shaded sprite from a mask drawn with `#` (inside) and `.` (outside). */
  function mask(rows, col) {
    const w = rows[0].length;
    return bevel(w, rows.length, (x, y) => rows[y][x] === '#', col);
  }

  function draw(ctx, spr, x, y, opts = {}) {
    for (let j = 0; j < spr.h; j++) {
      for (let i = 0; i < spr.w; i++) {
        const c = spr.data[j][opts.flip ? spr.w - 1 - i : i];
        if (c) px(ctx, x + i, y + j, opts.tint || c);
      }
    }
  }

  /** Stacks sprites into one: each part is [sprite, x, y]; later parts sit on top. */
  function compose(w, h, parts) {
    const data = Array.from({ length: h }, () => Array(w).fill(null));
    parts.forEach(([spr, ox, oy]) => spr.data.forEach((row, j) => row.forEach((c, i) => {
      const X = ox + i, Y = oy + j;
      if (c && X >= 0 && Y >= 0 && X < w && Y < h) data[Y][X] = c;
    })));
    return { w, h, data };
  }

  /** Adds a one-pixel outline around every opaque pixel (the sprite grows by 2). */
  function outline(spr, color = C.ink) {
    const at = (x, y) => (x >= 0 && y >= 0 && x < spr.w && y < spr.h ? spr.data[y][x] : null);
    const data = [];
    for (let y = -1; y <= spr.h; y++) {
      const row = [];
      for (let x = -1; x <= spr.w; x++) {
        const c = at(x, y);
        row.push(c || (at(x - 1, y) || at(x + 1, y) || at(x, y - 1) || at(x, y + 1) ? color : null));
      }
      data.push(row);
    }
    return { w: spr.w + 2, h: spr.h + 2, data };
  }

  /** Draws a sprite onto its own canvas, scaled by `s`. */
  function spriteCanvas(spr, s) {
    const c = canvas(spr.w, spr.h);
    draw(c.getContext('2d'), spr, 0, 0);
    return scaled(c, s);
  }

  /**
   * A sprite from an ASCII map of materials: each character names a material
   * ({ fill, light, dark }). Pixels on the top or left edge of the shape get the
   * light shade, on the bottom or right edge the dark shade, and the shape gets
   * a one-pixel outline (so the sprite grows by 2). `flat` lists characters that
   * keep their fill colour wherever they are (for hand-placed details).
   */
  function shaded(rows, mats, opts = {}) {
    const h = rows.length, w = rows[0].length;
    rows.forEach((r, i) => { if (r.length !== w) throw new Error(`row ${i} is ${r.length} wide, expected ${w}`); });
    const at = (x, y) => (x >= 0 && y >= 0 && x < w && y < h && rows[y][x] !== '.' ? rows[y][x] : null);
    const flat = opts.flat || '';
    const data = [];
    for (let y = -1; y <= h; y++) {
      const row = [];
      for (let x = -1; x <= w; x++) {
        const ch = at(x, y);
        let c = null;
        if (ch) {
          const m = mats[ch];
          if (!m) throw new Error(`no material for '${ch}'`);
          if (flat.includes(ch)) c = m.fill;
          else if (!at(x, y - 1) || !at(x - 1, y)) c = m.light || m.fill;
          else if (!at(x, y + 1) || !at(x + 1, y)) c = m.dark || m.fill;
          else c = m.fill;
        } else if (at(x - 1, y) || at(x + 1, y) || at(x, y - 1) || at(x, y + 1)) {
          c = opts.outline === undefined ? C.ink : opts.outline;
        }
        row.push(c);
      }
      data.push(row);
    }
    return { w: w + 2, h: h + 2, data };
  }

  /** A band of light that crosses a sprite once while `t` goes from 0 to 1. Outlines stay dark. */
  function glint(spr, t) {
    const at = Math.round(t * 1.8 * (spr.w + spr.h)) - 3;
    return { w: spr.w, h: spr.h, data: spr.data.map((row, y) => row.map((c, x) => {
      const d = x + y - at;
      return c && c !== C.ink && at > 0 && d >= 0 && d < 4 ? mix(c, C.white, d === 0 || d === 3 ? 0.3 : 0.6) : c;
    })) };
  }

  /** Mixes two hex colours: 0 is all `a`, 1 is all `b`. */
  function mix(a, b, t) {
    return '#' + [1, 3, 5].map((i) => Math.round(parseInt(a.slice(i, i + 2), 16) * (1 - t) + parseInt(b.slice(i, i + 2), 16) * t)
      .toString(16).padStart(2, '0')).join('');
  }

  /** Reads back what is drawn: at(x, y) gives the colour there. */
  function reader(ctx, w, h) {
    const d = ctx.getImageData(0, 0, w, h).data;
    return (x, y) => '#' + [0, 1, 2].map((k) => d[(y * w + x) * 4 + k].toString(16).padStart(2, '0')).join('');
  }

  // -------------------------------------------------------- sprite library
  const S = {};

  S.star = () => mask([
    '....#....',
    '....#....',
    '...###...',
    '..#####..',
    '#########',
    '..#####..',
    '...###...',
    '....#....',
    '....#....',
  ], { fill: C.brass, light: C.brassLight, dark: C.brassDark, outline: C.ink });

  S.arrow = () => mask([
    '..#####..',
    '..#####..',
    '..#####..',
    '..#####..',
    '#########',
    '.#######.',
    '..#####..',
    '...###...',
    '....#....',
  ], { fill: C.brass, light: C.brassLight, dark: C.brassDark, outline: C.ink });

  S.tray = () => mask([
    '#.........#',
    '#.........#',
    '###########',
  ], { fill: C.cream, light: C.creamLight, dark: C.creamDark, outline: C.ink });

  S.next = () => mask([
    '....#...',
    '....##..',
    '#######.',
    '########',
    '#######.',
    '....##..',
    '....#...',
  ], { fill: C.cream, light: C.creamLight, dark: C.creamDark, outline: C.ink });

  S.question = () => mask([
    '.#####.',
    '###.###',
    '##...##',
    '....###',
    '...###.',
    '..###..',
    '..##...',
    '.......',
    '..##...',
    '..##...',
  ], { fill: C.cream, light: C.creamLight, dark: C.creamDark, outline: C.ink });

  /** A gear. `turned` is in teeth: 1 looks the same as 0. */
  S.gear = (d = 13, turned = 0) => {
    const c = d / 2;
    const inside = (x, y) => {
      const dx = x + 0.5 - c, dy = y + 0.5 - c;
      const r = Math.hypot(dx, dy);
      const a = Math.atan2(dy, dx) + Math.PI / 16 - turned * Math.PI / 4;
      const tooth = ((a / (Math.PI / 4)) % 1 + 1) % 1 < 0.5;
      if (r < d * 0.16) return false;
      return r <= d * 0.36 || (r <= d * 0.5 && tooth);
    };
    return bevel(d, d, inside, { fill: C.brass, light: C.brassLight, dark: C.brassDark, outline: C.ink });
  };

  S.puzzle = () => mask([
    '....####........',
    '...######.......',
    '...######.......',
    '....####........',
    '############....',
    '############....',
    '############....',
    '############.##.',
    '..##############',
    '..##############',
    '..##############',
    '..##############',
    '############.##.',
    '############....',
    '############....',
    '############....',
  ], { fill: C.slime, light: C.slimeLight, dark: C.slimeDark, outline: C.ink });

  /** A speech bubble with up to three dots `typed` in it. */
  S.bubble = (typed = 3) => {
    const inside = (x, y) => {
      const X = x + 0.5, Y = y + 0.5;
      const inRect = (X >= 1 && X <= 14 && Y >= 0 && Y <= 9) && !(
        (X < 2 && Y < 1) || (X > 13 && Y < 1) || (X < 2 && Y > 8) || (X > 13 && Y > 8));
      const tail = Y > 9 && Y <= 12 && X >= 3 && X <= 3 + (12 - Y) * 1.4 + 0.5;
      return inRect || tail;
    };
    const dots = [[4, 4], [5, 4], [7, 4], [8, 4], [10, 4], [11, 4], [4, 5], [5, 5], [7, 5], [8, 5], [10, 5], [11, 5]].filter(([x]) => x < 4 + typed * 3);
    return bevel(15, 12, inside, {
      fill: C.cream, light: C.creamLight, dark: C.creamDark, outline: C.ink,
      paint: (x, y) => (dots.some(([a, b]) => a === x && b === y) ? C.w3 : null),
    });
  };

  S.hammer = () => {
    const head = mask([
      '.##########.',
      '############',
      '############',
      '.##########.',
    ], { fill: C.a3, light: '#a1958a', dark: C.a1, outline: C.ink });
    const handle = mask(['##', '##', '##', '##', '##', '##', '##', '##'],
      { fill: C.wood, light: C.woodLight, dark: C.woodDark, outline: C.ink });
    return compose(head.w, head.h + handle.h - 1, [[handle, 5, head.h - 1], [head, 0, 0]]);
  };

  S.craftingTable = () => sprite([
    'oooooooooooooooo',
    'oTtTtTtTTtTtTtTo',
    'otDtttDttttDtttO',
    'oTDDDDDDDDDDDDTo',
    'otttDtttDtttDtto',
    'oDDDDDDDDDDDDDDo',
    'oWwwwwwwWwwwwwwo',
    'oWwsswwwWwwhhwwo',
    'oWwsSswwWwwhHwwo',
    'oWwwsSswWwwlhwwo',
    'oWwwwsSwWwwlwwwo',
    'oWwwwwswWwwlwwwo',
    'oWwwwwwwWwwlwwwo',
    'oWwwwwwwWwwwwwwo',
    'oWWWWWWWWWWWWWWo',
    'oooooooooooooooo',
  ], {
    o: C.ink, O: C.ink, T: '#d8a86a', t: '#c08550', D: C.woodDark,
    W: C.woodDark, w: C.wood, s: C.a3, S: '#b8aea2', h: C.a2, H: C.a3, l: C.woodLight,
  });

  S.shield = () => mask([
    '.#########.',
    '###########',
    '#######..##',
    '##..##..###',
    '###....####',
    '####..#####',
    '###########',
    '.#########.',
    '..#######..',
    '...#####...',
    '....###....',
    '.....#.....',
  ], { fill: C.brass, light: C.brassLight, dark: C.brassDark, outline: C.ink });

  // Things in the recipes, 10 or so pixels across.
  S.shaft = () => shaded([
    '.......##.',
    '......####',
    '.....####.',
    '....####..',
    '...####...',
    '..####....',
    '.####.....',
    '####......',
    '.##.......',
  ], { '#': { fill: C.a4, light: C.a5, dark: C.a2 } });

  S.copperSheet = () => shaded([
    '...TTTTTTT',
    '..TTLLLLTF',
    '.TTLLLLTFF',
    'TTLLLLTFF.',
    'TLLLLTFF..',
    'TTTTTFF...',
    'DDDDDD....',
  ], { T: { fill: C.copperLight }, L: { fill: C.copperPale }, F: { fill: C.copper }, D: { fill: C.copperDark } }, { flat: 'TLFD' });

  S.basin = () => shaded([
    'aaaaaaaaaa',
    'aDDDDDDDDa',
    'aaaaaaaaaa',
    '.aaaaaaaa.',
    '.aabaabaa.',
    '.aabaabaa.',
    '.aaaaaaaa.',
    '.aa....aa.',
  ], { a: { fill: C.a3, light: C.a5, dark: C.a2 }, b: { fill: C.a1 }, D: { fill: C.a0 } }, { flat: 'bD' });

  S.string = () => shaded([
    '.....ww...',
    '...ww..w..',
    '..w....w..',
    '..w...w...',
    '...www....',
    '.ww...ww..',
    'w.......w.',
    'w......w..',
    '.wwwwww...',
  ], { w: { fill: C.cream, light: C.creamLight, dark: C.creamDark } });

  S.funnel = () => shaded([
    'aaaaaaaaaa',
    'aDDDDDDDDa',
    'aaaaaaaaaa',
    '.abbbbbba.',
    '..abbbba..',
    '..aaaaaa..',
    '...aDDa...',
    '...aaaa...',
  ], { a: { fill: C.a3, light: C.a5, dark: C.a2 }, b: { fill: C.brass, light: C.brassLight, dark: C.brassDark }, D: { fill: C.a0 } }, { flat: 'D' });

  /** A Bubble Catcher from the front: a copper ring with a net in it. */
  S.catcher = () => bevel(15, 15, () => true, {
    fill: C.copper, light: C.copperLight, dark: C.copperDark, outline: C.ink,
    paint: (x, y, c) => {
      if (x >= 2 && x <= 12 && y >= 2 && y <= 12) {
        if ((x + y) % 5 === 4 || (x - y + 15) % 5 === 0) return (x + y) % 5 === 4 && (x - y + 15) % 5 === 0 ? C.creamLight : C.creamDim;
        return y === 2 || x === 2 ? C.a0 : x > 4 && x < 10 && y > 4 && y < 10 ? C.ink : C.a1;
      }
      return (x === 1 || x === 13) && (y === 1 || y === 13) ? C.copperPale : c;
    },
  });

  /** The same from its side, with the net on the left. */
  S.catcherSide = () => bevel(5, 15, () => true, {
    fill: C.copper, light: C.copperLight, dark: C.copperDark, outline: C.ink,
    paint: (x, y, c) => (x === 2 && y > 1 && y < 13 ? (y % 3 ? C.creamDim : C.creamLight) : c),
  });

  S.chest = () => bevel(15, 14, () => true, {
    fill: C.wood, light: C.woodLight, dark: C.woodDark, outline: C.ink,
    paint: (x, y, c) => {
      if (x >= 6 && x <= 8 && y >= 4 && y <= 7) return y === 4 ? C.a5 : x === 8 || y === 7 ? C.a3 : C.a4;
      return y === 5 ? C.woodDeep : c;
    },
  });

  S.slimeBall = () => bevel(9, 9, (x, y) => Math.hypot(x - 4, y - 4) <= 4.4, {
    fill: C.slime, light: C.slimeLight, dark: C.slimeDark, outline: C.ink,
    paint: (x, y, c) => (x >= 2 && x <= 3 && y >= 2 && y <= 3 ? C.slimePale : c),
  });

  S.boneMeal = () => shaded([
    '....ww....',
    '...wwww...',
    '..wwwsww..',
    '..wswwwww.',
    '.wwwwwsww.',
    'wwswwwwwww',
    'wwwwswwwsw',
    '.wwwwwwww.',
  ], { w: { fill: '#dfe3dc', light: C.white, dark: '#a3aaa8' }, s: { fill: '#b6bdb9' } }, { flat: 's' });

  const bucket = (surface, shine) => shaded([
    '.aaaaaaaa.',
    'aSSSHHSSSa',
    'aaSSSSSSaa',
    'aaaaaaaaaa',
    '.aabaaaaa.',
    '.aabaaaaa.',
    '..aabaaa..',
    '..aaaaaa..',
  ], { a: { fill: C.a4, light: '#dfe5e6', dark: C.a2 }, b: { fill: C.a5 }, S: { fill: surface }, H: { fill: shine } }, { flat: 'bSH' });
  S.waterBucket = () => bucket('#3f7fe0', '#8fbcff');
  S.soapBucket = () => bucket(C.pink, C.pinkLight);

  S.copperIngot = () => shaded(['...TTTTTT', '..LLLLLLR', '.LLLLLLRR', 'FFFFFFRR.', 'DDDDDDR..'],
    { T: { fill: C.copperPale }, L: { fill: C.copperLight }, F: { fill: C.copper }, D: { fill: '#b05a35' }, R: { fill: C.copperDark } }, { flat: 'TLFDR' });

  // ------------------------------------------------- what floats in bubbles
  S.gem = () => sprite([
    '.oooo.',
    'oLlmmo',
    'olLmdo',
    'oddddo',
    '.odDo.',
    '..oo..',
  ], { o: C.ink, L: C.white, l: '#b8fff4', m: '#5fe0d2', d: '#2fb3ac', D: '#1d7f80' });

  S.apple = () => sprite([
    '...ob.',
    '.oobo.',
    'oLrrro',
    'orrrdo',
    'orrddo',
    '.oooo.',
  ], { o: C.ink, b: C.wood, L: C.appleLight, r: C.apple, d: C.appleDark });

  S.nugget = () => sprite([
    '.oooo.',
    'oPlllo',
    'ollffo',
    'offfdo',
    'offddo',
    '.oooo.',
  ], { o: C.ink, P: C.brassPale, l: C.brassLight, f: C.brass, d: C.brassDark });

  S.cogItem = () => sprite([
    '.o.oo.o.',
    'oloLlofo',
    '.oLllfo.',
    'oLlooffo',
    'ollooffo',
    '.olffdo.',
    'ofoffodo',
    '.o.oo.o.',
  ], { o: C.ink, L: C.brassPale, l: C.brassLight, f: C.brass, d: C.brassDark });

  /** A sheep with nothing under its feet. `kick` (0 or 1) swaps its legs. */
  S.sheep = (kick = 0) => shaded([
    '...wwwwwwww....',
    '..wwwwwwwwwwff.',
    '.wwwwwwwwwwffff',
    '.wwwwwwwwwwfeff',
    'wwwwwwwwwwwffff',
    '.wwwwwwwwwwfpp.',
    '.wwwwwwwwwww...',
    '..wwwwwwwww....',
    ...(kick ? ['..f..f...f..f..', '.f...f...f...f.'] : ['..f..f...f..f..', '..f..f...f..f..']),
  ], {
    w: { fill: '#ece6dc', light: C.white, dark: '#b5afb6' },
    f: { fill: '#c99a80', light: '#e4bb9f', dark: '#9c6d59' },
    e: { fill: C.ink }, p: { fill: '#e39a96' },
  }, { flat: 'ep' });

  /** A pig, just as surprised. */
  S.pig = (kick = 0) => shaded([
    '...........f.f.',
    '..ffffffffffff.',
    '.ffffffffffffff',
    '.fffffffffffeff',
    'tffffffffffffss',
    '.ffffffffffffss',
    '.fffffffffffff.',
    '..fffffffffff..',
    ...(kick ? ['..f..f...f..f..', '.f...f...f...f.'] : ['..f..f...f..f..', '..f..f...f..f..']),
  ], {
    f: { fill: '#f0a3a3', light: '#ffcbc4', dark: '#c1706f' },
    t: { fill: '#c1706f' }, e: { fill: C.ink }, s: { fill: '#d97f80', light: '#f7b1ab', dark: '#b7605f' },
  }, { flat: 'et' });

  // ------------------------------------------------------------- machinery
  /** The Mechanical Bubbler from the front: a copper crate with a grate on top and a porthole. `wand` (0..1) turns its wheel. */
  S.bubbler = (wand = 0) => {
    const w = 15, h = 14;
    const base = bevel(w, h, () => true, {
      fill: C.copper, light: C.copperLight, dark: C.copperDark, outline: C.ink,
      paint: (x, y, c) => {
        if (y === 0) return x % 3 === 1 ? C.a0 : C.a4; // the grate
        if (y === 1) return x === 0 ? C.copperPale : C.copperLight;
        if (x >= 2 && x <= w - 3 && y >= 3 && y <= h - 3) {
          if (y === 3 || x === 2) return C.a0;
          return (x * 7 + y * 5) % 11 === 0 ? C.a3 : C.a2;
        }
        if ((x === 1 || x === w - 2) && (y === 2 || y === h - 2)) return C.copperPale; // rivets
        return c;
      },
    });
    // The porthole, with a glimpse of the wand wheel and the soap behind it.
    const cx = 8, cy = 8.5;
    for (let y = 0; y < base.h; y++) for (let x = 0; x < base.w; x++) {
      const dx = x + 0.5 - cx - 0.5, dy = y + 0.5 - cy, d = Math.hypot(dx, dy);
      if (d > 3.6) continue;
      if (d > 2.5) base.data[y][x] = dx + dy < 0 ? C.copperLight : C.copperDark;
      else {
        const a = Math.atan2(dy, dx) + wand * Math.PI / 2, spoke = Math.abs(Math.sin(a * 2)) < 0.45;
        base.data[y][x] = d < 0.8 ? C.a5 : spoke ? C.pinkLight : y > cy ? C.pink : C.w2;
      }
    }
    return base;
  };

  /** An Encased Fan from its side, blowing to the right. `turn` (0..1) moves the blades. */
  S.fan = (turn = 0) => {
    const w = 13, h = 12;
    return bevel(w, h, () => true, {
      fill: C.wood, light: C.woodLight, dark: C.woodDark, outline: C.ink,
      paint: (x, y, c) => {
        if (x >= w - 3) { // the grille, with blades going past behind it
          if (y === 0 || y === h - 1) return C.a4;
          if (x === w - 3) return C.a2;
          return y % 2 ? C.a3 : (y / 2 + Math.floor(turn * 3)) % 3 < 1 ? C.a5 : C.a0;
        }
        if (y <= 1 || y >= h - 2 || x <= 1) return y === 0 || x === 0 ? C.a4 : y === h - 1 ? C.a1 : C.a3;
        return (y + 1) % 4 === 0 ? C.woodDark : (x * 5 + y) % 13 === 0 ? C.woodDeep : c;
      },
    });
  };

  /** A depot: where things land. */
  S.depot = () => shaded([
    'aaaaaaaaaaaaa',
    '.wwwwwwwwwww.',
    '.wWwwWwwWwww.',
    '.wwwwwwwwwww.',
    'aaaaaaaaaaaaa',
  ], { a: { fill: C.a3, light: C.a5, dark: C.a2 }, w: { fill: C.wood, light: C.woodLight, dark: C.woodDark }, W: { fill: C.woodDark } }, { flat: 'W' });

  /** A row of glass blocks, seen from the side: mostly not there. */
  function glass(ctx, w, h, x0, y0, blocks, size = 9) {
    const at = reader(ctx, w, h);
    for (let b = 0; b < blocks; b++) for (let y = 0; y < size; y++) for (let x = 0; x < size; x++) {
      const X = x0 + b * size + x, Y = y0 + y, edge = x === 0 || y === 0 || y === size - 1 || (b === blocks - 1 && x === size - 1);
      const shine = x + y === 5 || x + y === 6 && x < 4 || x + y === 11 && x > 4;
      px(ctx, X, Y, edge ? mix(at(X, Y), '#d6f3f5', 0.8) : mix(at(X, Y), '#d6f3f5', shine ? 0.6 : 0.12));
    }
  }

  /** A brick wall. */
  function bricks(ctx, x0, y0, w, h, mask_) {
    for (let y = y0; y < y0 + h; y++) for (let x = x0; x < x0 + w; x++) {
      if (mask_ && !mask_(x, y)) continue;
      const row = Math.floor((y - y0) / 4), u = (x - x0 + (row % 2) * 4) % 8, v = (y - y0) % 4;
      px(ctx, x, y, v === 3 || u === 7 ? C.mortar : v === 0 ? C.brickLight : (u + row * 3) % 7 === 0 ? C.brickDark : C.brick);
    }
  }

  // ------------------------------------------------------------------ soap
  // Colours that run around the edge of a bubble.
  const SHEEN = [C.pink, C.lilac, C.film, C.filmLight, C.mint, C.film, C.lilac, C.pink, C.pinkLight];

  /**
   * A soap bubble over whatever is already drawn. `turn` (0..1) runs the colours
   * once around the rim, and `wobble` (-1..1) squeezes it from round to egg-shaped.
   */
  function bubble(ctx, w, h, cx, cy, r, { turn = 0, wobble = 0, strength = 1, mask: mask_ } = {}) {
    const at = reader(ctx, w, h), rx = r * (1 + wobble * 0.08), ry = r * (1 - wobble * 0.08);
    const inn = (x, y) => Math.hypot((x + 0.5 - cx) / rx, (y + 0.5 - cy) / ry) <= 1;
    for (let y = Math.floor(cy - ry) - 1; y <= cy + ry + 1; y++) for (let x = Math.floor(cx - rx) - 1; x <= cx + rx + 1; x++) {
      if (x < 0 || y < 0 || x >= w || y >= h || (mask_ && !mask_(x, y)) || !inn(x, y)) continue;
      const dx = (x + 0.5 - cx) / rx, dy = (y + 0.5 - cy) / ry, d = Math.hypot(dx, dy), bg = at(x, y);
      const a = ((Math.atan2(dy, dx) / (2 * Math.PI) + turn) % 1 + 1) % 1, col = SHEEN[Math.floor(a * SHEEN.length)];
      const rim = !inn(x - 1, y) || !inn(x + 1, y) || !inn(x, y - 1) || !inn(x, y + 1);
      if (rim) { px(ctx, x, y, mix(bg, col, 0.92 * strength)); continue; }
      let k = d > 0.78 ? 0.42 : d > 0.55 ? dither(x, y, (d - 0.55) / 0.23, 0.1, 0.3) : 0.08;
      px(ctx, x, y, mix(bg, col, k * strength));
    }
    // The window it all reflects: a curved streak at the top left, and a spot at the bottom right.
    const dot = (x, y, k) => { if (inn(x, y) && (!mask_ || mask_(x, y))) px(ctx, x, y, mix(at(x, y), C.filmWhite, k * strength)); };
    const q = r * 0.66;
    for (let deg = 200; deg <= 252; deg += 3) dot(Math.floor(cx + Math.cos(deg / 180 * Math.PI) * q), Math.floor(cy + Math.sin(deg / 180 * Math.PI) * q), 1);
    if (r > 7) for (let deg = 206; deg <= 240; deg += 3) dot(Math.floor(cx + Math.cos(deg / 180 * Math.PI) * (q - 1)), Math.floor(cy + Math.sin(deg / 180 * Math.PI) * (q - 1)), 1);
    dot(Math.floor(cx + q * 0.72), Math.floor(cy + q * 0.72), 0.8);
    if (r > 7) dot(Math.floor(cx + q * 0.72) - 1, Math.floor(cy + q * 0.72) + 1, 0.8);
  }

  /** A bubble that has just burst: droplets flying apart. `t` (0..1) is how long ago. */
  function pop(ctx, cx, cy, r, t, mask_) {
    for (let k = 0; k < 12; k++) {
      const a = k / 12 * Math.PI * 2 + 0.2, d = r * (0.95 + t * (k % 2 ? 0.75 : 0.45));
      if (t > 0.6 && k % 2) continue;
      const x = Math.floor(cx + Math.cos(a) * d), y = Math.floor(cy + Math.sin(a) * d + t * t * 3), col = SHEEN[k % SHEEN.length];
      if (mask_ && !mask_(x, y)) continue;
      px(ctx, x, y, t < 0.35 ? C.filmWhite : col);
      if (t < 0.35) px(ctx, x + (Math.cos(a) > 0 ? -1 : 1), y, col);
    }
  }

  /**
   * A bank of suds along the ground (or, upside down, along the ceiling). `top(x)` gives how
   * deep it is there. Small bubbles in it wink in and out with `t` (0..1).
   */
  function suds(ctx, x0, x1, ground, top, mask_, seed = 1, t = 0, down = 1) {
    const rand = rng(seed), blobs = [];
    for (let x = x0; x < x1; x += 2 + rand() * 1.6) {
      const deep = top(x);
      for (let up = 0; up < deep; up += 2.4) blobs.push({ x: x + rand() * 2, up: up + rand(), r: 1.7 + rand() * 1.9, wink: rand() });
    }
    blobs.sort((a, b) => b.up - a.up);
    const cell = new Map();
    blobs.forEach((b, i) => {
      const cy = ground - b.up * down;
      for (let y = Math.floor(cy - b.r); y <= cy + b.r; y++) for (let x = Math.floor(b.x - b.r); x <= b.x + b.r; x++) {
        const dx = x + 0.5 - b.x, dy = y + 0.5 - cy, d = Math.hypot(dx, dy) / b.r;
        if (d > 1 || (down > 0 ? y > ground : y < ground)) continue;
        const lit = (-dx * 0.6 - dy) / b.r;
        cell.set(x + ',' + y, lit > 0.45 ? C.white : lit > -0.25 ? '#dff6fa' : lit > -0.7 ? (i % 3 ? '#a9d9ea' : C.pinkLight) : (i % 3 ? '#84bcd6' : C.pink));
      }
      const w = ((b.wink + t) % 1);
      if (w < 0.25 && b.r > 2.4) cell.set(Math.floor(b.x) + ',' + Math.floor(cy), w < 0.12 ? C.lilac : C.film);
    });
    cell.forEach((col, key) => {
      const [x, y] = key.split(',').map(Number);
      if (!mask_ || mask_(x, y)) px(ctx, x, y, col);
    });
    // A line around the outside, so the suds stand out.
    cell.forEach((_, key) => {
      const [x, y] = key.split(',').map(Number);
      [[0, -1], [-1, 0], [1, 0], [0, 1]].forEach(([a, b]) => { if (!cell.has((x + a) + ',' + (y + b)) && (!mask_ || mask_(x + a, y + b))) px(ctx, x + a, y + b, C.w1); });
    });
  }

  /** Bathroom tiles, with the odd one catching the light. */
  function tiles(ctx, w, h, stops, mask_, seed = 5, size = 8) {
    vGradient(ctx, 0, 0, w, h, stops);
    const at = reader(ctx, w, h), rand = rng(seed);
    for (let j = 0; j * size < h; j++) for (let i = 0; i * size < w; i++) {
      const tone = rand();
      for (let y = j * size; y < (j + 1) * size; y++) for (let x = i * size; x < (i + 1) * size; x++) {
        if (x >= w || y >= h || (mask_ && !mask_(x, y))) continue;
        const u = x - i * size, v = y - j * size;
        if (u === size - 1 || v === size - 1) px(ctx, x, y, mix(at(x, y), C.w0, 0.5));
        else if (u === 0 || v === 0) px(ctx, x, y, mix(at(x, y), C.w6, 0.16));
        else if (tone < 0.12) px(ctx, x, y, mix(at(x, y), C.w6, 0.12));
        else if (tone > 0.93 && (u + v === 5 || u + v === 6)) px(ctx, x, y, mix(at(x, y), C.filmLight, 0.3));
      }
    }
  }

  /** A cogwheel seen face on, drawn straight onto the canvas so it can turn. */
  function cog(ctx, cx, cy, r, teeth, angle, col, mask_) {
    for (let y = Math.floor(cy - r - 2); y <= cy + r + 2; y++) for (let x = Math.floor(cx - r - 2); x <= cx + r + 2; x++) {
      if (mask_ && !mask_(x, y)) continue;
      const dx = x + 0.5 - cx, dy = y + 0.5 - cy, d = Math.hypot(dx, dy);
      const a = Math.atan2(dy, dx) - angle;
      const tooth = ((a / (2 * Math.PI / teeth)) % 1 + 1) % 1 < 0.52;
      const spoke = [0, Math.PI / 2].some((o) => Math.abs(Math.sin(a - o)) * d < 1.6);
      let c = null;
      if (d <= r - 2.5 && d > r - 6) c = d > r - 3.6 ? col.light : col.fill;
      else if (d > r - 2.5 && d <= r && tooth) c = col.light;
      else if (d <= r - 6 && (spoke || d < 3.4)) c = col.fill;
      if (d < 1.4) c = col.dark;
      if (c) px(ctx, x, y, c);
    }
  }

  /** Rounded-rectangle frame: clears the corners and draws a 1px outline. */
  function frame(ctx, w, h, r, outlineColor, inner) {
    const inside = (x, y) => {
      if (x < 0 || y < 0 || x >= w || y >= h) return false;
      const cx = x < r ? r : x >= w - r ? w - r : x + 0.5;
      const cy = y < r ? r : y >= h - r ? h - r : y + 0.5;
      return Math.hypot(x + 0.5 - cx, y + 0.5 - cy) <= r;
    };
    for (let y = 0; y < h; y++) {
      for (let x = 0; x < w; x++) {
        if (!inside(x, y)) ctx.clearRect(x, y, 1, 1);
        else if (!inside(x - 1, y) || !inside(x + 1, y) || !inside(x, y - 1) || !inside(x, y + 1)) px(ctx, x, y, outlineColor);
        else if (inner && (!inside(x, y - 2) || !inside(x - 2, y) || !inside(x + 2, y))) px(ctx, x, y, inner);
      }
    }
    return inside;
  }

  /** The 32×32 mod icon: a cogwheel adrift in a soap bubble, on a bevelled tile. `t` (0..1) moves it. */
  function icon(t = 0) {
    const W = 32, H = 32;
    const sub = canvas(W, H);
    const c = sub.getContext('2d', { willReadFrequently: true });
    rect(c, 0, 0, W, H, C.w1);
    const inside = frame(c, W, H, 3, C.ink, null);
    const inner = (x, y) => inside(x, y) && x > 0 && y > 0 && x < W - 1 && y < H - 1;
    vGradient(c, 1, 1, W - 2, H - 2, [C.w4, C.w3, C.w2, C.w1]);
    glow(c, 15, 15, 21, [C.w3, C.w4, C.w5, C.w6], inner);

    const bob = Math.sin(t * 2 * Math.PI) * 0.9, cy = 15.5 + bob;
    // A cogwheel with room to breathe, and its shadow on the film.
    const gear = S.gear(15), gx = Math.round(15.5 - gear.w / 2), gy = Math.round(cy - gear.h / 2);
    draw(c, gear, gx, gy);
    bubble(c, W, H, 15.5, cy, 12.4, { turn: t, wobble: Math.sin(t * 2 * Math.PI + 1) * 0.6, mask: inner });
    bubble(c, W, H, 27, 26 - bob, 2.8, { turn: -t + 0.3, mask: inner });
    bubble(c, W, H, 4.8, 5 - bob, 2.2, { turn: t + 0.6, mask: inner });

    // Bevelled edge: lit along the top and left, in shadow along the bottom and right.
    frame(c, W, H, 3, C.ink, null);
    for (let y = 0; y < H; y++) for (let x = 0; x < W; x++) {
      if (!inner(x, y)) continue;
      const tl = !inner(x - 1, y) || !inner(x, y - 1), br = !inner(x + 1, y) || !inner(x, y + 1);
      if (tl && !br) px(c, x, y, C.w7);
      else if (br && !tl) px(c, x, y, C.w2);
    }
    return sub;
  }

  /** Marks the page as finished once fonts are loaded (the renderer waits on this). */
  function ready() {
    document.fonts.ready.then(() => requestAnimationFrame(() => { document.body.dataset.ready = '1'; }));
  }

  function param(name, fallback) {
    const v = new URLSearchParams(location.search).get(name);
    return v === null ? fallback : v;
  }
  global.PX = {
    C, rng, canvas, px, rect, scaled, shade, mix, reader, dither, vGradient, glow, glint, sprite, bevel, mask, draw, compose,
    outline, shaded, spriteCanvas, S, cog, bubble, pop, suds, tiles, bricks, glass, frame, icon, ready, param,
  };
})(window);
