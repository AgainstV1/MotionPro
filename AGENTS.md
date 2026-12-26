# Creating transitions & effects for MotionPro (and EditPro)

This file is written for both humans and AI agents. Every transition, effect, look, or motion preset in **MotionPro** is plain JSON that can be imported directly in the app (**Presets → + Import** or **Paste JSON**), edited visually in the Timeline & Graph Editor, and sent to **EditPro** with one tap.

## Supported Formats

MotionPro natively creates, previews, validates, and imports **all four** declarative JSON formats:

1. **`motionpro-comp` (v1)** — Full MotionPro composition with per-keyframe cubic-bezier curves, camera keyframes, 3D/2D FX parameters, and shader options (`whip-pan`, `zoom-blur`, `rgb-split`, `glitch`, `flash-bloom`, `card-flip`, `prism-shards`, `page-curl-pro`, `cinematic-fold`).
2. **`editpro-preset` (v1)** — Keyframe preset directly importable into EditPro (`scale`, `opacity`, `rotation`, `x`, `y`, `brightness`, `contrast`, `saturation`, `temperature`, `vignette`). Custom Graph Editor curves are automatically sampled cleanly when exporting to EditPro!
3. **`editpro-effect` (v1)** — 3D transitions (`plane`, `cube`, `fold`, `page`, `shards`), single-clip animations, and color looks (`grade`).
4. **`editpro-transition` (v1)** — 2D transitions (`dissolve`, `dip`, `slide`, `push`, `zoom`, `wipe`, `shake`, `spin`).

## Creating a new preset with an agent (Quick Example)

Save as `my-whip-zoom.json` and tap **+ Import** in MotionPro (or share directly to MotionPro):

```json
{
  "format": "editpro-preset",
  "version": 1,
  "id": "whip-zoom-in",
  "label": "Whip Zoom In",
  "anchor": "head",
  "spanSec": 0.45,
  "keys": [
    { "at": 0.0, "scale": 165, "opacity": 0, "x": -18, "rotation": -4 },
    { "at": 0.55, "scale": 106, "opacity": 100, "x": 1.5, "rotation": 0.6 },
    { "at": 1.0, "scale": 100, "opacity": 100, "x": 0, "rotation": 0 }
  ]
}
```

## Creating a 3D transition with an agent

```json
{
  "format": "editpro-effect",
  "version": 1,
  "id": "hero-cube-tilt",
  "name": "Hero Cube Tilt",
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

## Rules Enforced by Validator
- `id`: lowercase letters, digits, and dashes only (`^[a-z0-9][a-z0-9-]{1,40}$`).
- `name` / `label`: required, max 40 chars.
- `durationSec`: `0.1` to `10.0` (`0.1` to `5.0` for `editpro-transition`).
- `easing`: `linear`, `easeIn`, `easeOut`, `easeInOut`, or `spring`.
- `primitive`: `plane`, `cube`, `fold`, `page`, or `shards` (plus MotionPro FX shader overlays: `whipBlur`, `zoomBlur`, `rgbSplit`, `glitch`, `flashBloom`, `cardFlip` stored cleanly in `params`).
- No trailing commas, no code execution, no arbitrary GLSL from untrusted JSON.

---

## FX transitions (`"format": "editpro-transition"`, `"kind": "fx"`)

For anything beyond the fixed kinds. You combine the parts below; no shader code goes in JSON.

```json
{"format":"editpro-transition","version":1,"id":"my-tear","label":"My Tear","durationSec":0.9,"kind":"fx",
 "fx":{"shape":"tear","angle":12,"jagged":0.07,"edge":{"width":0.018,"color":"#FFF8EC","shadow":0.45}}}
```

`durationSec` is 0.1 to 5. Unknown field names are rejected. Every field in `fx` is optional.

| Field | Meaning (range, default) |
| --- | --- |
| `shape` | how the next clip appears: `fade` (default), `linear`, `circle`, `diamond`, `clock`, `blinds`, `grid`, `noise`, `droplets`, `tear` |
| `angle` | degrees, for `linear`, `blinds`, `clock`, `tear` (tear 0 = vertical rip) |
| `softness` | edge blur of the reveal (0.002 to 0.5, 0.02) |
| `jagged` | rough edge (0 to 0.5, 0) |
| `scale` | noise size; higher = finer (1 to 60, 6) |
| `count` | blinds, grid cells or droplet density (1 to 40, 8) |
| `seed` | changes the random pattern (0 to 100) |
| `split` | how far torn halves travel (1.1 to 3, 1.3) |
| `invert` | `true` reverses the reveal order (not `droplets`/`tear`) |
| `edge` | `width` (0 to 0.2), `color` `#RRGGBB`, `shadow` (0 to 1, tear only) |
| `distort` | `type`: `ripple`, `wave`, `swirl`, `pixelate`, `glitch`, `bulge`; `amount` 0 to 1 (also droplet lens strength) |
| `out` | where the old clip ends up: `x`, `y` (-2 to 2 screens), `scale` (0.05 to 8), `rotate` (degrees) |
| `in` | where the new clip starts from; same fields |
| `blur`, `whip`, `rgb`, `flash` | 0 to 1, strongest mid-transition |
| `curve` | timing `[x1,y1,x2,y2]`; `[0.05,0.85,0.2,1]` = hits hard then slows |

## Preset key curves

A preset key may carry `"curve":[x1,y1,x2,y2]`, the timing from that key to the next.
Without it the clip's normal ease applies.
