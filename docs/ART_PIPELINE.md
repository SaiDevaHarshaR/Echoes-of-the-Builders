# Character roster and visual asset pipeline

The visual source of truth lives in `src/main/resources/assets/ancientbuilders/roster/`.

- `characters.json` defines 16 regular resident archetypes and 20 canon-aligned named figures. Records carry palette, occupation/identity metadata, silhouette key and texture asset name.
- `bosses.json` defines six guardian variants, combat-profile indices, palettes, silhouette keys and signature attack labels.
- `textures/entity/` contains generated 64×64 Builder skin atlases and 128×128 guardian armor atlases.
- `geo/ancient_builder.geo.json` and `geo/ancient_sentinel.geo.json` are the base Blockbench-importable Bedrock rigs.
- `geo/resident_<occupation>.geo.json` exports a separate editable regalia/silhouette variant for each of the sixteen regular professions.
- `geo/named_<id>.geo.json` exports a separate editable silhouette/regalia rig for each named Builder.
- `geo/guardian_<id>.geo.json` exports a distinct silhouette rig for each guardian variant.
- `geo/environment_props.geo.json` contains memory-pillar, waystone and camp-banner prop bones.
- `animations/named_<id>.animation.json` and `animations/guardian_<id>.animation.json` provide 30 editable idle, locomotion and gesture/strike clips.
- `BuilderModel` now includes 16 profession-specific visible regalia assemblies selected by stable appearance variant. Special named Builders retain additional regalia treatment. Runtime poses also follow each resident activity (rest, work, socialize, travel, explore and seek shelter) with per-UUID phase variation.
- `AncientSentinelModel` uses six separate runtime armor silhouettes/proportions and procedural motion accents alongside six guardian texture atlases. Its client-side attack animation timeline now follows each combat profile's server cooldown, with distinct wind-up, impact and recovery poses for each variant; damage remains server-authoritative.
- Java `BuilderModel` and `AncientSentinelModel` are the runtime render models. Activity-driven resident poses and boss wind-up/impact/recovery poses are implemented in Java. The resource-backed `BlockbenchAnimationPlayer` also loads the generated numeric xyz clips at runtime: the named Builder rigs and all six guardian rigs are connected to their idle, locomotion/advance and gesture/strike clips. This is a bounded player for the generator's numeric keyframe format, not a full Molang/Bedrock animation engine.

## Regenerate assets

Run from the repository root:

```bash
python scripts/build_asset_pipeline.py
```

The orchestrator regenerates all textures, geometry and animation interchange files, creates `roster/visual_asset_manifest.json` with SHA-256 hashes and file sizes, then validates every export. Use `python scripts/build_asset_pipeline.py --validate-only` to verify the current generated outputs without replacing them. Python Pillow is required for generation. Edit palette, occupation, texture or silhouette metadata in roster JSON, then regenerate. Do not hand-edit generated PNGs unless the generator is updated; regeneration overwrites them.

## Remaining asset QA

The source pipeline is reproducible and validated. It currently verifies 32 PNG textures, 29 geometry files, 10 animation files, 30 individual clips and 71 manifest-tracked outputs. The exported interchange files are hash-verified, and keyframe references are checked against model bones. The animation player clears its resource cache on reload and uses a low-allocation sampler. Remaining work includes in-game UV inspection, lighting/shadow tests, render-distance and reload verification, animation blending/network timing QA, richer transitions/retargeting, and connecting environment props to actual settlement builds. The player does not support Molang expressions, Catmull-Rom curves or arbitrary custom channels. A successful file validation does not replace in-game visual inspection.
