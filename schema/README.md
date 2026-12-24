# Shared JSON schemas

These three files are **byte-identical** to the ones in
[EditPro](https://github.com/AgainstV1/EditPro/tree/main/schema). They are the single written
description of the JSON both apps exchange.

- `editpro-effect.schema.json` — looks, 3D transitions, animations
- `editpro-transition.schema.json` — 2D transitions (`dissolve`, `dip`, `slide`, `push`, `zoom`, `wipe`, `shake`, `spin`, `fx`)
- `editpro-preset.schema.json` — keyframe presets

## The rule

**Change a schema here and in EditPro in the same breath.** CI compares this folder against the
other repo on every push and fails if they differ, so drift is caught before it ships rather than
showing up as a transition that renders wrong.

Adding a field means adding it to both the schema and the matching parser
(`EditProValidator.kt` here, `EffectParser` / `SimpleTransitionLibrary` / `KeyframePresetLibrary`
in EditPro).
