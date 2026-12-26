# Making effects for MotionPro

Give this file to a language model and ask it to write an effect. It is the complete
specification — everything below is what the app actually accepts.

A result is **one JSON file**. Import it in MotionPro (**+ Import**, or share the file to the app),
preview it there, and send it to EditPro with one tap.

---

## Pick the right format

| You want | `format` | What it does |
| --- | --- | --- |
| A transition with a custom look (tear, glitch, burn, iris…) | `editpro-transition` with `"kind":"fx"` | The flexible one. Most creative transitions belong here. |
| A simple 2D transition | `editpro-transition` with `"kind":"slide"` etc. | Dissolve, dip, slide, push, zoom, wipe, shake, spin |
| A 3D transition or a single-clip animation | `editpro-effect`, `kind: transition` or `animation` | Plane, cube, fold, page, shards with a camera move |
| A colour grade | `editpro-effect`, `kind: look` | Brightness, contrast, saturation, temperature, vignette |
| A keyframe preset (zoom, shake, fade…) | `editpro-preset` | Keyframes written onto one clip |

**One file, one effect.** Every file starts with `"format"`, `"version": 1`, `"id"`, and a label.

---

## 1. FX transitions — the flexible one

```json
{
  "format": "editpro-transition",
  "version": 1,
  "id": "paper-tear",
  "label": "Paper Tear",
  "durationSec": 0.9,
  "kind": "fx",
  "fx": {
    "shape": "tear",
    "angle": 12,
    "jagged": 0.07,
    "scale": 6,
    "edge": { "width": 0.018, "color": "#FFF8EC", "shadow": 0.45 },
    "curve": [0.5, 0, 0.75, 0.6]
  }
}
```

`durationSec` is 0.1 to 5. Everything inside `fx` is optional. **An unknown field name inside
`fx` is an error** — the app lists the allowed ones.

| Field | Type | Range / values | Default | Meaning |
| --- | --- | --- | --- | --- |
| `shape` | string | `fade`, `linear`, `circle`, `diamond`, `clock`, `blinds`, `grid`, `noise`, `droplets`, `tear` | `fade` | how the incoming clip appears |
| `angle` | number | −360 to 360 | 0 | degrees; used by `linear`, `blinds`, `clock`, `tear` |
| `softness` | number | 0.002 – 0.5 | 0.02 | blur of the reveal edge |
| `jagged` | number | 0 – 0.5 | 0 | rough, torn edge |
| `scale` | number | 1 – 60 | 6 | noise size (higher = finer) |
| `count` | number | 1 – 40 | 8 | blinds, grid cells, droplets |
| `seed` | number | 0 – 100 | 1 | changes the random pattern |
| `split` | number | 1.1 – 3 | 1.3 | how far torn halves travel |
| `invert` | boolean | true / false | false | reverse the reveal (not for droplets/tear) |
| `edge` | object | `width` 0–0.2, `color` `#RRGGBB`, `shadow` 0–1 | – | a coloured rim on the reveal edge |
| `distort` | object | `type`: `ripple`, `wave`, `swirl`, `pixelate`, `glitch`, `bulge`; `amount` 0–1 | – | warps the picture during the transition |
| `out` | object | `x`, `y` −2..2, `scale` 0.05–8, `rotate` −1080..1080 | – | where the old clip goes |
| `in` | object | same as `out` | – | where the new clip starts from |
| `blur` | number | 0 – 1 | 0 | motion blur, strongest mid-transition |
| `whip` | number | 0 – 1 | 0 | directional whip blur |
| `rgb` | number | 0 – 1 | 0 | colour-channel split |
| `flash` | number | 0 – 1 | 0 | white flash at the midpoint |
| `curve` | array | `[x1, y1, x2, y2]`, x1 and x2 in 0..1 | `[0.42,0,0.58,1]` | timing |

**Timing examples:** `[0.42,0,0.58,1]` smooth · `[0.05,0.85,0.2,1]` hits hard then slows ·
`[0.8,0,0.2,1]` fast out, fast in · `[0.5,0,0.75,0.6]` heavy start.

---

## 2. Simple 2D transitions

```json
{
  "format": "editpro-transition",
  "version": 1,
  "id": "dip-sepia",
  "label": "Dip to Sepia",
  "durationSec": 0.7,
  "kind": "dip",
  "params": { "r": 0.44, "g": 0.32, "b": 0.18 }
}
```

| `kind` | `params` |
| --- | --- |
| `dissolve` | none |
| `dip` | `r`, `g`, `b` (0–1) — the colour it dips through |
| `slide` | `dx`, `dy` (−1, 0 or 1) — direction |
| `push` | `dx`, `dy` — direction |
| `zoom` | `fromScale`, `toScale` (e.g. 0.72 → 1.45) |
| `wipe` | `dx`, `dy` |
| `shake` | `amplitude` (0.01–0.1), `frequency` (1–20) |
| `spin` | `turns` (e.g. 0.25) |

---

## 3. 3D transitions, animations and looks

### 3D transition

```json
{
  "format": "editpro-effect",
  "version": 1,
  "id": "hero-cube",
  "name": "Hero Cube",
  "kind": "transition",
  "durationSec": 0.85,
  "easing": "spring",
  "primitive": "cube",
  "layers": [
    { "source": "outgoing", "face": "front" },
    { "source": "incoming", "face": "back" }
  ],
  "camera": {
    "start": { "distance": 3.0, "yawDeg": 0, "pitchDeg": -6 },
    "end": { "distance": 3.1, "yawDeg": 90, "pitchDeg": 6 }
  },
  "params": { "segments": 1 }
}
```

- `primitive`: `plane`, `cube`, `fold`, `page`, `shards`
- `easing`: `linear`, `easeIn`, `easeOut`, `easeInOut`, `spring`
- `camera.start` / `camera.end`: `distance` > 0, `yawDeg` −360..360, `pitchDeg` −180..180
- `durationSec`: 0.1 to 10
- A transition **needs** `primitive` and at least one layer. `kind: "animation"` needs a primitive only.

### Look (colour grade)

```json
{
  "format": "editpro-effect",
  "version": 1,
  "id": "teal-and-orange",
  "name": "Teal & Orange",
  "kind": "look",
  "grade": { "brightness": 100, "contrast": 120, "saturation": 118, "temperature": 14, "vignette": 22 }
}
```

`brightness`/`contrast`/`saturation` 0–300 (100 = unchanged) · `temperature` −100..100 ·
`vignette` 0–100. A look **needs** the `grade` block.

---

## 4. Keyframe presets

```json
{
  "format": "editpro-preset",
  "version": 1,
  "id": "crash-zoom-in",
  "label": "Crash Zoom In",
  "anchor": "head",
  "spanSec": 0.28,
  "keys": [
    { "at": 0.0, "scale": 100, "curve": [0.05, 0.85, 0.2, 1] },
    { "at": 1.0, "scale": 146 }
  ]
}
```

- `anchor`: `full` (the whole clip), `head` (start), `tail` (end)
- `spanSec`: length of the animated part, in seconds — required for `head`/`tail`
- `keys`: at least **two**. `at` is 0 to 1 across the span.
- A key can set any of: `scale`, `opacity`, `rotation`, `x`, `y`, `brightness`, `contrast`,
  `saturation`, `temperature`, `vignette`. Anything it leaves out keeps the clip's own value.
- `curve` on a key: `[x1, y1, x2, y2]` — timing from that key to the next one.

---

## Rules the validator enforces

- `id` — lowercase letters, digits and dashes, 2–41 characters, must start with a letter or digit.
  It must be unique; a new file with an existing id replaces it.
- `name` / `label` — required, 40 characters or fewer.
- `durationSec` — 0.1 to 10 (0.1 to 5 for `editpro-transition`).
- No trailing commas. JSON does not allow them — this is the most common failure.
- Unknown fields inside `fx` are rejected. Elsewhere they are ignored.
- No shader code, no expressions, no code of any kind. Numbers and names only.

---

## Checklist before handing the file over

1. `format` and `version` are exact.
2. `id` is lowercase with dashes and does not clash with an existing file.
3. `kind` is one of the values the format allows.
4. A `transition` has `primitive` + `layers`; a `look` has `grade`; a preset has 2+ keys.
5. Every number is a bare number — no quotes.
6. `anchor` is `head` or `tail` → `spanSec` is present and greater than 0.
7. No trailing commas. Valid JSON.
8. File name matches the `id`: `paper-tear.json` for `id: "paper-tear"`.

---

## What the format cannot do

Say so rather than producing a file that fails:

- New shapes, shaders or geometry — the lists above are the whole vocabulary.
- Per-pixel control or arbitrary GLSL.
- Audio behaviour — these are visual effects.
- Anything outside the four formats.
