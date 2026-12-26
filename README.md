# MotionPro

After Effects-inspired pure-Kotlin Android companion app for [EditPro](https://github.com/AgainstV1/EditPro).

Design detailed transitions, keyframe curves, 3D camera moves, and color looks with a live OpenGL ES preview, an interactive cubic-bezier **Graph Editor**, and one-tap **Send to EditPro**.

## Features

- **After Effects-inspired dark UI** (`AeTheme`, `Mo` badge, docked panels with active blue focus border, responsive wide/medium/compact layouts for foldables, tablets, and phones).
- **Live OpenGL ES 2.0/3.0 Preview** with high-contrast procedural A/B test footage (or your own imported photos), safe-area guides, transparency grid, 3D axis gizmo, and direct touch camera orbiting (`C` tool).
- **Layer Timeline + Stopwatches + Work Area (`B`/`N`) + Green RAM Preview Bar** with draggable keyframes and `F9` Easy Ease.
- **Interactive Graph Editor** (Value & Speed curves with draggable cubic-bezier handles and curve presets).
- **Built-in popular templates:** `Whip Pan`, `Zoom Blur`, `RGB Split`, `Glitch Slice`, `Flash Bloom`, `3D Card Flip`, `Cube Spin 90°`, `Page Curl Pro`, `Prism Shards`, `Cinematic Fold`, `Impact Shake`, `Pop Overshoot`, `Golden Film`, `Cyber Teal`.
- **Create your own (or let an AI agent create them):** Tap **+ Import JSON** or **Create New** in the app, paste JSON, or open any `.json` file directly in MotionPro. See [EFFECTS.md](EFFECTS.md) for the full specification — hand it to an agent and ask for an effect.
- **Seamless EditPro Bridge:** One-tap **Send to EditPro** sends validated JSON straight into `com.editpro` or `com.editpro.fast` (with automatic Share Sheet / `.json` export and Copy JSON fallbacks).

## Build & Tests

```bash
./gradlew --no-daemon testDebugUnitTest
./gradlew --no-daemon assembleDebug
./gradlew --no-daemon assembleFast
```

## License

MIT
