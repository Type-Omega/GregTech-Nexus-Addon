# GTNA — current state

Short, current snapshot for anyone (person or AI session) starting work on GTNA. Keep it under ~150 lines: replace outdated lines instead of appending. History lives in git commits and `CHANGELOG.md`; the old `CONTINUITY_LEDGER.md` was retired on 2026-10-16 and is still in git history (last commit with it: `75269ab`).

Updated: 2026-12-14 · version **0.6.11** · Minecraft 1.20.1, Forge 47, GTCEu 7.5.3, requires **TypeOmega Lib 0.9.14+**.

## What exists

- **Experimental AE2 graph planner** (`ae2plan/`) is off by default. The heavy AE2 bench compares both planners on the same grid, including real LV–HV motor recipes. Exact parity is required except for impossible chains with equally ranked alternatives. Those tests validate both material flows and byte counts independently, then repeat the graph calculation to check ID tie-breaking. Additional cases replace a cached pattern and verify AE2 fallback for CRAFT_LESS and unsupported byproducts.

- **170 multiblocks.** Ports from GTO, GTL, GTNL and GTNH plus GTNA originals. Progress of the requested ports: [roadmap](roadmap/index.md) (46/86, by phase A–G). Only machines from the author's list are ported, from the exact source mod ([lista-do-autor](roadmap/lista-do-autor.md)).
- **Endgame:** Eye of Harmony, Forge of Gods (Godforge chain), Nano Forge T1–T4, Bose-Einstein Condensate network, Plasma Forge, Space Elevator with modules, Dyson Sphere.
- **Originals:** Kinetic Orbital Lance, Stellar Containment Chamber, Antimatter Collider Ring and Dimensional Rift Gate are in game and under test; the Pressurized Water Reactor (IV) is designed.
- **Orbital ME Archive:** new ME Storage builds use the fixed 85 × 57 × 90 shell and a single dock access. The 96 optional bays share the existing 768-core limit. A formed legacy Data Conduit keeps its original pattern and renderer under the same block ID; no save conversion. Tests: `OrbitalArchiveContract`, `MEStorageStructureGameTests`.
- **Nexus ME Hypercore:** the real 44 × 22 × 44 build still has 320 crafting positions. Its amethyst optics synchronize from real CPU activity; only a completed T4/T5 matrix projects the seven-second phase fold above the unmodified roof. Tests: `HypercorePhaseGameTests`, `HypercorePhaseGeometryTest`.
- **Systems:** Nexus energy network (128-bit wireless energy, configurable losses), wireless steam network with per-hatch identity and live remaining-pool shares (both keyed by the effective FTB team, per player without FTB Teams; legacy per-player networks merge into the team lazily, `TeamNetworkMigration`), ME Pattern Buffers (multi-mode, configurable capacity), module system (sub-patterns that unlock capacity or recipe types), Thread/Parallel/Overclock hatches, electric Void Miner and void fluid drilling, Steam Elevator with modules, research engine (used by Type Omega only if enabled).
- **Wireless ME network** (D-444, ported from GTLCore, LGPL-3.0): Wireless ME Network Core + Wireless ME Network Binding Tool in `integration/ae2/wireless/` (runtime split into `WirelessAeNetworkRuntime`, `WirelessLinks`, `WirelessNodes`, `WirelessTargets`, `WirelessTopology`, `WirelessTickCache`, `WirelessReflection`, `WirelessAccess`); networks follow the FTB team of the core's owner (`FtbAwareNetworkScope`); targets are any AE2 grid node (AE2 blocks and parts, GregTech ME parts); Curios optional (data-driven slot `wireless_connector`). Screens in `client/ae2/wireless/`. Tests: `WirelessAeGameTests`, `WirelessAeTeamGameTests` (`-Ptests=wireless`). GTLCore terminals (throughput, emitters, chambers, pattern upload, Tag View Cell, relay) are not ported.
- **Nexus Terminal v2** (D-439): `common/item/terminal/plan/` scans into a reusable plan (`NexusStructurePlanner`), reserves in batch (`NexusMaterials`, AE2 API), places per tick above 4096 cells (`NexusBuildJobs`), scans with world boxes, report, ME crafting, safe swap, dismantle and hatch plan; window of 4 tabs on the lib `ToolWindow`. Tests: `NexusTerminalPlanGameTests`, `NexusTerminalModesGameTests`.
- **Large previews:** client mixins on the EMI page (`PatternPreviewInitMixin`, `PatternPreviewPageMixin`, `BlockPatternPredicatesMixin`) and on GTCEu's in-world hologram (`MultiblockInWorldPreviewMixin`, views per layer in `client/preview/`, optional block cap `client.hologramBlockCap`, default 0 = whole structure); data side in `preview/`, tests `PreviewPerformanceGameTests` and `PreviewMixinContractTest`. Timing: `-Dgtna.previewTiming=true`, lines `[GTNA perf]`.
- **Recipe types after GTO's ideas** (0.6.7, for the Type Omega megastructures, `GTNAGtoMegaRecipeTypes`): Disassembly (generated in `GTNADisassembly` from every Assembler/Assembly Line recipe, written at the end of `GTRecipes.recipeAddition` by `GTRecipesDisassemblyMixin` so items with several recipes, components and config-gated recipes get none), Dimensionally Transcendent Shock (a Mixer hook copies each Plasma Forge catalyst at 1/4 time), Bedrock Drilling Rig (`GTNABedrockDrillingRecipes`). No GTNA machine runs them yet (Type Omega megastructures do). Tests: `GtoMegaRecipeTypeGameTests`.
- **Recipe threads** (`common/machine/trait/`, branch `feat/gtolib-roadmap`): `GTNAMultipleRecipesLogic` plus `ThreadRecipeSearch`, `ThreadRecipePreparer`, `ThreadEnergyBudget`, `ThreadSearchThrottle`, `ThreadDisplay`, `PatternBufferModeMirror`. Each thread runs the machine's own modifier; threads share the energy input; searches only after an input change (backoff to 40 ticks); per-thread wait reasons; NBT `ThreadsFormat`. The Thread Hatch fits any multiblock slot that takes a Maintenance or Parallel Hatch (`ThreadHatchAbilityMixin`), and GTCEu electric multiblocks with the plain logic get it (`ThreadAnyMultiblockMixin`, runs GTCEu's logic without the hatch). Tests: `RecipeThreadGameTests` (`-Ptests=thread`).
- **Item effects:** own model loaders (`gtna:halo`, `glow_edge`, `cosmic`, `eternal`, `unstable`); RenderBlender is no longer needed.
- **Steam multiblocks** (D-483 of the pack): GTNL 1:1 numbers in `LargeSteamSpecs` (parallel bronze/steel, time divisor, EU factor, recipe tier = GTNL `getTierRecipes()` voltage tier) applied by `AdjustableSteamParallelMachine.applySpec`; steam overclock 0–4 in `SteamMultiMachineBase`; tooltips read the same specs. `SteamParityGameTests` holds GTNL's table on its own.
- **Tests:** about 494 `@GameTest` methods plus unit tests (`runUnitTests`).

## Validation gate

```bash
./gradlew gate --offline
```

- `gate` runs spotlessCheck, compileJava, runUnitTests, runGameTestServer and runData. `verifyGameTestLog` runs right after the GameTests and fails the build on `Parsing error loading recipe gtna:` or a failed batch. No manual grep is needed.
- After adding lang keys, run `./gradlew runData` once first: `AssetLangCoverageTest` reads the generated en_us.json, and the gate runs runData last.
- Running `runData` in the same command disables runtime dependencies (`isDataRun`), including FTB Teams and FTB Quests; for the FTB GameTests run `./gradlew runGameTestServer` on its own.
- Create `run/eula.txt` with `eula=true` before the first GameTest run.

## Rules that cost us before

- **Never name a JEI type outside JEI-only classes** (`integration/jei/`, mixins, `JeiPreviewOpen`): EMI-only clients fail to load the whole mod. `JeiIsolationContractTest` enforces it.
- **Never reference `net.minecraft.client.*` from common code**, not even inside a lambda: the dedicated server rejects the class and the whole mod fails to load. Use an `@OnlyIn(Dist.CLIENT)` class reached through `DistExecutor`.
- **UI layout needs one source of truth for geometry and a test for it** (pattern: `PatternBufferLayout` + `PatternBufferLayoutTest`). LDLib only checks `isVisible()`, so a widget placed outside the page is still drawn over the frame.
- **Own hatches need `modelProperty(IS_FORMED)`**, or GTCEu never swaps the hull for the casing texture.
- **Output insertion does a dry run on a copy of the slots**, so a partial insert never duplicates items.
- **Energy and fluid spending is SIMULATE → charge → EXECUTE**, never a partial payment; balances never go negative.
- Module orientation rules: see [NEXT-SESSION-HANDOFF](roadmap/NEXT-SESSION-HANDOFF.md).

## Conventions

- Tooltips: every multiblock uses the GTNH layout of the lib (`MultiblockTooltip.builder()`, D-410; no Hold [LSHIFT] line, D-428) with the full mechanics of the original or of GTNA's own code (D-432). Families live in `common/data/tooltip/` with their texts in `assets/gtna/tooltip_lang/<family>.json` (`[en, pt, zh]`; `python3 tools/tooltip_lang.py` copies pt/zh into the lang files). Numbers come from public constants the machines use. `MechanicTooltipGameTests` keeps a minimum line count per machine and checks values against the code; `everyMultiblockUsesTheStandardTooltip` and `MultiblockTooltipStandardTest` fail if a multiblock has no lib tooltip. The old generated layout (`tools/multiblock_tooltips/`) was removed on 2026-11-24. Every tooltip credits a port's origin with a `Source:` line (`GTNASources`).
- Hand-designed structures can live as readable text in `pattern/<name>.aisles` (`TextAisles`: `aisle`, `aisle repeat <min> <max>`, `|row|`); used by the ME Storage, Nexus Flux Matrix and Nexus Assembly Forge (D-437). `TextAislePlacer` builds them in GameTests with any repetition.
- Effects drawn in a `RenderLevelStageEvent` stage must call `MachineRenders.depthTested()` first (vanilla turns the depth test off after each render type); glow passes then use `depthMask(false)`.
- Machine renders follow `client.machineRenders` (OFF/LOW/HIGH, `MachineRenders`): new renders check `MachineRenders.inReach`, keep captured blocks drawn on OFF and cut passes on LOW. Shared effects: `client/renderer/machine/fx/` (stellar_fx modes 6–10: ribbon beam, hot flash, hologram, plasma column, lens rim). `-PrenderShowcase` on `runClient` feeds sample data to the data-driven renders; dev command file lines `renders <level>` and `emi <category>`.
- Ports prefer GTNL recipe types; GTO recipe types only for the approved exceptions.
- Every name in en_us, pt_br and zh_cn; changelogs in English.
- Code GTNA writes is LGPL-3.0; GTO assets are CC BY-NC-SA 4.0. Attribution in `THIRD_PARTY_NOTICES.md`.
- Organisation code rules (file size, trilingual key comments): [conventions](https://type-omega.github.io/TypeOmega-Dev-Doc/development/conventions/).

## Large files to split when touched

| File | Lines |
| --- | --- |
| `gametest/GTNAMachineGameTests.java` | ~7,700 |
| `common/data/AnnihilateGeneratorA.java` | ~6,300 |
| `common/data/AnnihilateGeneratorB.java` | ~6,000 |
| `common/data/GTNAMachines.java` | ~3,800 |
| `common/data/multiblock/GTNAGTOPatterns.java` | ~2,500 |
| `data/recipe/GTNAMachineRecipes.java` | ~2,400 |
| `data/GTNALangProvider.java` | ~2,400 |

## Open items

- Next release (0.6.1) must say: requires TypeOmega Lib; fixes the client crash without JEI and 10 recipes that failed to load; single-block cover check 8.37 → 3.74 ms/tick with 2,000 furnaces; soft preview shape cache.

- DTPF Convergence and the ISA Mill tiers (roadmap phases A and B).
- Phases D–G of the port list (large GTO systems, GTNH-only, TST/GTNL/123Tech, GTLAdditions).
- In-game QA of the four originals (they are marked WIP).
- Pressurized Water Reactor implementation.
