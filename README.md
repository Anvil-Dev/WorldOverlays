# WorldOverlays

MiniHUD-style 3D World Overlays, Configurable Geometric Shapes, and Vanilla Debug Renderer Toggles for **Minecraft 26.4.1 / NeoForge 26.4.1.5-beta**, built on **RollingGate 1.2.0** and **AnvilLib 2.0.1** with **zero Mixins**.

## Features

- **3D World Overlays** (rendered via `RGWorldRenderHelper` & AnvilLib `OutlineUtil`):
  - **Light Level Overlay**: Spawnable-spot markers (red / yellow / optional green) and 3D floating block/sky light numbers.
  - **Slime Chunks Overlay**: Accurate vanilla Java `Random` slime-chunk calculation with configurable/auto-synced world seed and Y-range box outlines.
  - **Spawn Chunks Overlay**: Real world spawn chunks and player-centered spawn chunk radius visualization.
  - **Random Tick Range**: Fixed-anchor (`O + R` to set anchor) and player-centered 128m random-tick chunk rings.
  - **Grids & Borders**: Region File (`512x512`), Chunk Grid (`16x16`), Subchunk Grid (`16x16x16`), Block Grid, Biome Border, and Spawnable Column Heights.
  - **Range Overlays**: Auto-detected Beacon (tier 1–4), Conduit, and Lightning Rod (128m) ranges.
  - **Structure Bounding Boxes**: Main & piece boxes from singleplayer integrated server or optional multiplayer sync packets.
  - **Villager Info Overlay**: Nearby villager profession, level, XP, and bed/job site links.
- **Configurable 3D Shapes** (`O + S` to open Shape Manager, persisted via `RGClientProfileStore`):
  - All 15 shapes: `DespawnSphere` (128m), `CanDespawnSphere` (32m), `CanSpawnSphere` (24m), `SpawnSphere` (clipped Y), `EllipsoidSpawn`, `SphereBlocky`, `Circle`, `Square`, `CenteredBox`, `LineBlock`, `Cone`, `Pyramid`, `DiamondPyramid`, `OctagonPyramid`, `Rhombus`.
  - Configurable center, dimensions, ARGB color, `OUTER_EDGE` / `INNER_EDGE` / `FULL_BLOCK` render modes, and snap-to-player.
- **Vanilla Debug Renderer Toggles** (zero Mixins, via `DebugScreenEntries` & `RegisterDebugRenderersEvent`):
  - Chunk borders, entity hitboxes, collision boxes, supporting blocks, block/sky light, sky light sections, heightmap, water levels, solid faces, server chunks, chunk octree, pathfinding, POI, mob brain, village sections, raids, bees, breeze, goal selector, structures, neighbor updates, game event listeners, and entity-block intersection.

## Default Hotkeys (`RGKeybindManager`)

| Action | Default Chord |
| --- | --- |
| Open WorldOverlays Config | `O + C` |
| Open 3D Shape Manager | `O + S` |
| Set Fixed Random-Tick Anchor | `O + R` |
| Toggle All 3D Overlays | `O + M` |
| Toggle Light Level Overlay | `F7` |
| Toggle Slime Chunks | `O + K` |
| Toggle Spawn Chunks (Real) | `O + P` |
| Toggle Chunk Grid | `O + G` |
| Toggle Biome Border | `O + B` |
| Toggle Structures | `O + T` |
| Toggle Beacon Range | `O + E` |
| Toggle Villager Info | `O + V` |
| Toggle 3D Shapes | `O + H` |
