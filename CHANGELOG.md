# Changelog

## Unreleased

- Replacing or upgrading a wireless steam hatch in the same position now refreshes its role and tank metadata. Inputs still share the remaining pool in tick order, including at the maximum pool balance.
- Nexus energy screens stop showing transfer rates and connections from idle or unloaded machines after their reporting windows.

- The Arc Lance leaves the Assembler with its unbreakable tool data. Existing lances are restored when carried, and the tool supports hoe and sword actions alongside its other tool classes.
- Steam Input Buses expose the programmed circuit slot when ghost circuits are enabled.
- The Steam Item Vault displays the occupied slots and stored item total from its live inventory.

- **Nexus ME Hypercore:** a formed matrix now shows faceted amethyst and metallic meridians in the actual glass chamber. Parallel jobs light individual paths. Filling all 320 positions with tier IV/V modules synchronizes the pulses and unfolds a luminous figure eight above the roof. The gameplay pattern, CPU budgets and hatch stay unchanged.

- **ME Storage:** new builds use a fixed Orbital Archive around a clear central void. Its three orbital rings carry 96 bays of eight optional T1–T5 storage cores; only installed cores contribute capacity. The access hatch, inventory, infinite-cell mechanics and registry IDs are unchanged. An existing Data Conduit keeps using its original shape and visuals.

## [0.6.14] - 2026-12-15

### Changed
- **Nexus energy screens** (Quantum Terminal, Flux Matrix, wireless HUD, network display) show EU with TypeOmega Lib `NumberText`: SI prefixes (k, M, G, …, Y), then scientific notation, so huge balances read the same everywhere.
- **Quantum Network Terminal and Nexus Flux Matrix** text is translatable (English, Portuguese and Chinese) instead of hardcoded English.

## [0.6.13] - 2026-12-14

### Changed
- **Originals EMI pages** (Collider, Rift Gate, Lance, Stellar Chamber) use animated two-half monochrome art with staged progress arrows.
- Built against TypeOmega Lib 0.9.16.

## [0.6.12] - 2026-12-14

### Added
- **Experimental AE2 graph planner** — Set `ae2GraphPlanner` in `config/gtna/balance/machines.json` to opt in. Exact patterns share intermediate demand. Unsupported requests use AE2 planning. CPUs and execution stay with AE2. For impossible requests with tied recipes, stable pattern IDs can produce a different missing-item estimate from AE2.
- **Output Boost energy cost (opt-in):** `energyScalesWithMultiplier` in `config/gtna/balance/hatches.json` makes a boosted multiblock recipe cost EU/t (or steam) times the boost multiplier. It applies before parallel and overclock, on GTCEu machines and on recipe threads; generators are not affected. Off by default. Boost parts show the cost in their tooltip when it is on.
- **Thread Hatch on any multiblock:** every multiblock slot that takes a Maintenance or Parallel Hatch now also takes one Thread Hatch, including GTCEu's own machines such as the Electric Blast Furnace. Electric multiblocks that use GTCEu's plain recipe logic get GTNA's thread logic, which runs GTCEu's logic unchanged while no Thread Hatch adds threads; with one, each thread runs the machine's full GTCEu modifier chain (coil overclock, parallel hatch). Machines with their own logic (assembly line, distillation tower, cleanroom ...) are not touched. `anyMultiblock` in `config/gtna/balance/hatches.json` turns this off.
- **Jade shows every recipe thread** on any machine running GTNA's thread logic, including GTCEu multiblocks with a Thread Hatch, with each waiting thread's reason. Jade thread labels are now translated (en, pt_br, zh_cn).
- **Universal Factory thread cap:** `maxThreads` in `config/gtna/balance/universal_factory.json` caps recipe threads in every scaling mode (0 = no cap, the default).

### Fixed
- Require TypeOmega Lib 0.9.14 for animated item names and shader text effects. The tooltip coverage test now counts icon-prefixed warnings once per row.
- **Raw `gtceu.recipe_logic.insufficient_input` text** on waiting threaded machines (the key does not exist; GTCEu uses `insufficient_in`).
- **PCB Factory tier cap and Advanced Fusion start heat** now apply (see recipe threads below).

### Changed
- **Recipe threads search less:** a machine with a free thread searched for recipes every tick, even with empty inputs. It now searches right after an input or output change and, while nothing changes, backs off up to 2 seconds. Idle Universal Factory: 14 searches in 400 ticks instead of 400.
- **Recipe threads use the machine's own modifier.** Threaded machines built parallel and overclock by hand and never called the machine's `getRecipeModifier()`, so the PCB Factory tier cap and the Advanced Fusion Reactor start-heat payment were skipped. The base modifier also cast a recipe to a modifier function and would have thrown if called; it now composes parallel and overclock correctly.
- **Threads share the machine's power:** with more than one thread, each thread overclocks only up to its share of the energy input (input ÷ threads), dropping overclock steps (EU/t ÷ 4, duration back up) but never below the recipe's own EU/t. One search now fills every free thread instead of one per tick.
- **Thread energy budget:** a new thread no longer starts when the summed EU/t of all threads would exceed what the machine's energy input delivers per tick; before, every thread started and then all of them stalled waiting for energy. Machines without a plain energy input (wireless, module or energy-free) are not limited here.
- **Waiting threads explain themselves:** each thread that cannot progress keeps its reason (missing input, full output, condition, energy) and shows it under its line; the controller shows how many threads are waiting, and the machine's waiting state uses the first real reason.
- Saved recipe threads carry a format number (`ThreadsFormat`), so later layout changes can migrate old worlds; saves without it load as before.
- `GTNAMultipleRecipesLogic` split into smaller classes (search, recipe preparation, pattern-buffer mode mirror, display); no behaviour change.

## [0.6.11] - 2026-12-12

### Changed
- **Vajra:** new 3D held model (Type Omega Arc Lance, made in 3dixel) with its own texture atlas; the Echoite Vajra name animates with an arc-plasma shader.
- Built against TypeOmega Lib 0.9.13.

## [0.6.9] - 2026-12-10

### Fixed
- **Empty recipe inputs on dedicated servers (since 0.6.7):** the disassembly generator read `Ingredient#getItems()` while GTCEu was still adding recipes, before tags are bound. Vanilla caches that result inside the shared `Ingredient`, so about 6,900 crafting, assembler and other recipes kept empty (barrier) inputs for the whole session on a dedicated server, among them the iron bucket, the diamond helmet and steel-rod recipes. The generator now reads the ingredient's JSON instead; the 1,356 disassembly recipes are unchanged.

## [0.6.8] - 2026-12-09

### Changed
- **Recipe screens:** all 19 GTNA recipe screens redrawn in a monochrome schematic style, with illustrated screens added for 18 more recipe types (vapor deposition, sintering, rare earth centrifugal, hyper reactor and others).
- Tooltips use neutral wording; steam machine tooltips show the right rates.
- **Multiblock preview in EMI:** pages of structures with many aisle variations (ME Storage, Flux Matrix) are built when opened instead of all at once; the preview cache keeps the last 12 multiblocks and frees their blocks from the preview world; `BlockPattern#getPreview` no longer stores air cells; hovering a sparse megastructure traces only its occupied cells (3D DDA) instead of testing every block; the cursor ray is recomputed only when the mouse, camera or scene changes. Needs TypeOmega Lib 0.9.11.

### Fixed
- Multi-recipe controllers (Integrated Ore Processor, coil multi-recipe machines and the others on `GTNAMultipleRecipesLogic`) saved formed no longer build their pattern state while their NBT loads, before the block entity has a level: that state kept a null level and GTCEu's async pattern check threw a `NullPointerException` on every pass (2,011 "Error while assembling multiblock" lines in the first minute on the reference factory, 0 after). `GTNARecipeLogicLoadGameTests` covers it.
- The lazy page hook declared the wrong arguments for GTCEu's `lambda$new$2`, which would stop the client when a preview opened; `PreviewMixinContractTest` now checks `@Inject` handler arguments against the GTCEu bytecode.
- A page whose shape has no controller, or whose pending shapes were dropped from the cache while open, shows page 0 instead of failing.

## [0.6.7] - 2026-12-08

### Added
- **Three recipe types after GTO's ideas**, for the Type Omega megastructures and any other machine:
  - **Disassembly**: every Assembler and Assembly Line recipe with one item out gets its reverse (the sure inputs back, same time and EU/t). Items made by more than one recipe, components (motors, pumps, robot arms, emitters, sensors, field generators, SMDs), frames and lamps get none, and neither do recipes behind a config condition.
  - **Dimensionally Transcendent Shock**: the five Plasma Forge catalysts in a quarter of the Mixer's time.
  - **Bedrock Drilling Rig**: Bedrockium dust mined from the bedrock at eight depths, wearing Neutronium drill heads.

## [0.6.6] - 2026-12-06

### Fixed
- Steel steam multiblocks on GT: Not Leisure numbers no longer claim "2x speed, 2x steam" in the controller: they show their steel recipe tier and parallel instead (the gain comes from the casing tier).
- The parallel buttons line of the steam multiblocks is translated (it was English in every language).

## [0.6.5] - 2026-12-06

### Changed
- **Steam multiblocks match GT: Not Leisure 1:1.** Parallel, time, EU and the highest recipe tier now come from each GTNL machine (`getMaxParallelRecipes`, `getDurationModifier`, `getEUtDiscount`, `getTierRecipes`) instead of GTNA's own numbers. A bronze structure starts at GTNL's bronze parallel; the [+] button reaches GTNL's steel parallel once the whole structure is steel (Large Steam Crusher 128 to 256). Time is the recipe time divided by GTNL's divisor and by the casing tier (bronze 1, steel 2); EU/t is GTNL's factor times the casing tier, billed for every parallel as in GT5, and paid at GTCEu's rate of 2 mB of steam per EU (doubled under high pressure).
- **Steam multiblocks run recipes above LV** up to GTNL's tier for each machine (for example MV in a bronze Large Steam Crusher, HV in steel; LuV in the Large Steam Bath; EV in the Mega Steam Compressor). Recipes above it are refused.
- Large Steam Furnace: 1/10 of the time and EU x 0.5. Large Steam Circuit Assembler: 16 parallels, LV recipes in bronze and HV in steel (the engraving and multiply mode stay). Mega Steam Compressor: 256 parallels, time and EU x1. Steam Cobbler follows GTNL's rock breaker (8 parallels, time x1.6 / tier, EU x1.25 x tier); Steam Lava Maker and Steam Manufacturer run 4 parallels; Steam Cracking bills EU x tier.
- Tooltips list the parallel, EU factor and recipe tier in bronze and steel, all read from the same specs as the recipe logic.

### Added
- **Steam overclock** (GTNL `recipeOcCount`): 0 to 4 steps set with [-]/[+] in the controller screen, each halving the time and quadrupling the EU; saved with the machine.
- **Large Steam Mixer HV mode**: a toggle in the controller adds 1 to the recipe tier and the EU factor, takes 0.25 off the time and allows 32 parallels in steel (GTNL `enableHVRecipe`).
- Portuguese and Chinese names for every remaining block, item and screen line (pt_br and zh_cn now cover all 4,455 keys).
- GameTests: every large steam machine is built from its preview in bronze and in steel and checked against GTNL's numbers; steam overclock 0 and 4; an MV recipe running in a bronze crusher; recipe tier refusal; Mixer HV mode; no formation without the Steam Input Hatch.

## [0.6.4] - 2026-12-04

### Changed
- **Multiblock tooltips follow the TypeOmega Lib colour code** (parallels, speed, EU, heat, time, fluids, bonuses and drawbacks each with their own colour and HD icon).
- **Original multiblock screens use the Omega Terminal glass frame** (rounded double border with each screen's accent) instead of the pixel-art window; their layouts are unchanged.
- TypeOmega Lib 0.9.5.

### Added
- **Russian translation** by Lendangame (PR #5): 3,233 of 4,447 texts; the file moved to `src/main/resources` (datagen regenerates `src/generated`), keys GTNA no longer has were dropped, and 10 entries with broken format codes fall back to English. Machine tooltips added since October are still in English.

## [0.6.3] - 2026-12-03

### Fixed
- **Original multiblock screens open on a dedicated server.** The server builds the same screen as the client to sync it, and the painter lambdas carried a client class (GuiGraphics) in their signature, so opening the Stellar Containment Chamber, Antimatter Collider Ring, Dimensional Rift Gate or Kinetic Orbital Lance dropped the player. Painters are now made on the first draw (`LazyPainter`); a GameTest mounts the four screens on the dedicated server.
- **Large structures fit their EMI page.** The preview camera started inside any structure longer than about 12 blocks (megastructures showed their own walls, dark or black on some drivers); it now starts at least 1.2 times the longest side away.


### Added
- **Universal Pipes** (ported from GregTech Odyssey / GTOCore, LGPLv3, with the GTO team's permission): one pipe for items and fluids in six tiers, Manganese, Gallium, Bismuth Bronze, Palladium, Rhodium and Yttrium Barium Cuprate, from 64 items and 64 B of fluid per second, doubling each tier. Whatever enters a face goes to the nearest ends of the net, rotating so the ends share the flow. Shift + wrench on a face marks it as a source: the pipe pulls items and fluids from that block. Covers work as on GT pipes. GTO routes through its own AE2 fork; GTNA reimplements the transfer on Forge item and fluid handlers over the GTCEu 7.5 pipe net. Recipe: six plates of the tier material, a normal item pipe and a normal fluid pipe. Tooltip names the origin; texts in en_us, pt_br and zh_cn; four GameTests (pull, rate, no pull without a source face, fluids).

### Changed
- **Dimensionally Transcendent Dirt Forge, Steam Boiler and Steam Oven keep their own structure.** The three shared one pattern factory, so the last one registered overwrote the controller and casings of the others: the Dirt Forge previewed nothing in EMI (P:0). Each now gets a fresh factory; a GameTest checks each preview holds its own controller.
- **Universal Pipes connect to machines placed next to them later.** GT pipes only connected to blocks that were there when the pipe was placed, so a row of machines set on top of an existing line got nothing (or only the first one). A face that gains a block with items or fluids now connects once; a face disconnected with a wrench stays disconnected. GameTest: steam pushed into a line of three pipes reaches all three steam furnaces placed on it.
- **Multiblock previews open faster (EMI page, Shift + right-click).** The block map of a preview shape is now sized from the pattern up front instead of growing from 16 entries; a 300k-cell megastructure rehashed it about 15 times per page. Opening all 274 multiblock pages of the Type Omega pack takes 32.6 s instead of 56.9 s (-43 %, 3 runs each, 4 GB heap); Stellar Engine 8.4 s to 4.7 s, Kinetic Orbital Lance 4.6 s to 2.4 s.
- **LV and MV Wireless Chargers** (new, D-467): power GT single-block machines of their tier or below in the loaded chunks they cover, without cables. LV covers a 2x2 of chunks (its own and the ones east, south and south-east), MV the 5x5 centred on it. Upkeep of V/8 per covered chunk per tick (16 EU/t on LV, 400 EU/t on MV) plus the energy delivered; 256x V buffer, 16 A input. Assembler recipe: hull, two emitters, two circuits and two quad cables of the tier. Idea from GTL Enhanced; GTNA's own code. Texts in en_us, pt_br and zh_cn; GameTests for a machine of the tier and one above it.
- **Hydraulic pump, conveyor, robot arm and fluid regulator work as covers.** The items never placed their covers, and the covers took a colour constant as their tier; they now place like the LV ones and use the LV tier (rates and GUI). A GameTest checks the items.
- **Steam Manufacturer hydraulic recipes match the crafting table and give two.** The pump, motor and steam jet spewer used different inputs; every hydraulic part now uses its crafting-table inputs in the Steam Manufacturer and comes out two at a time.
- **Wireless steam hatches (bronze) are made in the Steam Manufacturer** from the same parts instead of the crafting table. A GameTest checks that their tooltips have no repeated line.
- **Output Boost Steam Fluid Hatch** (new): a ULV bronze fluid output hatch for steam multiblocks that multiplies fluid outputs, beside the Output Boost Steam Output Bus. Shaped recipe: bronze drums, hydraulic pumps, precision steam components and a huge bronze fluid pipe (all Steam-age parts). Texts in en_us, pt_br and zh_cn.
- **Fixed:** the Output Boost Steam Output Bus never acted. Parts only act on recipes of their own tier and every recipe counts as at least LV, while steam parts are ULV; a ULV part now acts on ULV and LV recipes. A GameTest checks both steam parts.
- New config option `restrictedItems.outputBoostPartsAlwaysAvailable` (default off): output boost parts get their recipes and creative tab in every difficulty while the other restricted items stay off. Restricted recipes can now be gated by one group (`gtna:restricted_items_enabled` with a `group` field).
- **Wireless steam hatches are a Steam-age recipe:** the Wireless Steam Input and Output Hatches now take a Huge Bronze Fluid Pipe instead of a Huge Stronze one, and the Steam Input or Output Bus instead of the LV bus, so they are made before LV. The bronze brick casings and the hydraulic regulators stay; the steel upgrade in the Hydraulic Manufacturer is unchanged.
- **Debug Energy Hatch and Debug Laser Target Hatch now behave like the GTMThings creative hatches** instead of the GTCEu Creative Energy Container: a real input-only receiver buffer that recipes drain and the tick refills, no push into neighbours, no on/off switch, accepts energy on every side and never explodes. Fixed: changing the tier, voltage or amperage in the GUI of a hatch inside a formed multiblock dropped it from the machine's energy inputs (the machine saw 0 V) until the next structure check; the multiblock is now re-formed at once. New GameTests form an Electric Blast Furnace and a GTNA multiblock with the debug hatch as the only energy input and run a recipe. Tooltips in en_us, pt_br and zh_cn.
- **Nexus Terminal in the purple and black look** (D-447): the window uses the new `ToolTheme.NEXUS_PURPLE` of TypeOmega Lib 0.8.6, drawn entirely in code (flat frames, no PNG), still 420 by 236, with a title bar (target and mode badge), a step list with the ME state, hover, active and disabled button states (Cancel is dim while no job runs) and spacing made for GUI scale 3 and 4. All functions stay: Build steps 1 to 4, Tiers, Machines nearby, Saved structures and the action bar. Dismantle stays a switch in the Structure step; while it is on, a red warning panel replaces the last-scan summary and previews what the dismantle would take by block kind and what stays (the controller and every hatch and bus). The count comes from `NexusDismantle.preview`, the same selection the dismantle uses, without firing break events. Texts in en_us, pt_br and zh_cn. GTNA now needs TypeOmega Lib 0.8.6.
- Build properties renamed for the Type Omega name: `gtialib_version` is now `typeomegalib_version` (0.8.2) and the dev flag `-PgtiaDevJar` is `-PtypeOmegaDevJar`; the profile tools are `tools/run_typeomega_client.py` and `tools/test_void_fluid_typeomega_profile.py`, and the config examples moved to `docs/config-examples/typeomega`. Decision IDs lost the `GTIA-` prefix.
- **Multiblock tooltips move to the GTNH layout** of TypeOmega Lib (`MultiblockTooltip.builder()`): `Machine Type:` with the types in yellow, short lines with the numbers in cyan and the configurable parts in green, separators, a humour line, the origin of a port and the mod name in blue italics. First family: the 19 large steam multiblocks from GT: Not Leisure. Their parallels and speeds are read from the same numbers the recipe logic uses and follow the pack's steam balance. The speed is now compared with the steam single block of the same tier (a bronze single block runs at twice the recipe time) where GTCEu has one, and with the recipe's listed time otherwise. Texts in English, Portuguese and Chinese.
- Second family: the GTNL steam utilities (Steam Cobbler, Stone Superheater, Steam Woodcutter, Steam Lava Maker, Steam Manufacturer, Steam Mega Compressor, Steam Cracking, Steam Item Vault, Steam Cactus Wonder). The cobbler, superheater, woodcutter, lava maker and manufacturer no longer promise a high-pressure mode: their casings have no steel tier, so they always run at low pressure. The manufacturer's steam per parallel, the vault's capacity and the cactus wonder's cycle are read from the machine code.
- Third family: the Infernal Coke Oven and the Hyper Pressure Reactors (GTNL). The coke oven tooltip now gives its whole ramp (speed, parallel and steam per stage, cooling while idle) from the machine's constants.
- **Full mechanics in the tooltips of the GTNH ports** (D-432): the Eye of Harmony lists every field generator rule (compression, dilation and stabilisation percentages, the output EU cut at low stabilisation), the planet program, success and failure, pity, the gas overflow penalty formula, the circuit and the wireless EU; it also says that this port has no Astral Array parallels. The Mega Alloy Blast Smelter shows its GTO bonus and the coil rules: heat per voltage tier, -5% EU per 900 K above the recipe and one perfect overclock per 1,800 K. Numbers are read from the balance constants the machines use.
- The Forge of Gods and its four modules list their mechanics in the tooltip: module slots per ring upgrade, the boot and per-second fuel formulas, the heat formula, battery charging, upgrades, milestones and inversion on the controller; base parallels, processing voltage, overclock factors, heat bonuses and cap, Thread Hatch tier, unlock upgrade and each module's own rules on the modules. Values come from GodforgeMath run on a Forge without upgrades.
- Nano Forge (tier rule, nanites, perfect overclocks and the whole tier-4 MagMatter rule), Dimensionally Transcendent Plasma Forge (run-time catalyst discount, idle decay, cap, coil rules, hatch limits; it says Dimensional Convergence is not ported), Transcendent Plasma Mixer (wireless cost formula, parallels, no overclock), the five Bose-Einstein Condensate multiblocks (every line of the GTNH BEC pages, with GTNA's 10% overfill loss) and the Eye of Wood (the Twist Space Technology text, used with permission: success formula, target amounts, failure steam) get their full mechanics in the tooltip.
- Large Naquadah Reactor and Naquadah Hyper Reactor (fuel and hydrogen per run, EU/t, run times, plasma and booster rules), Component Assembly Line (casing tier rule, hatches) and Advanced Fusion Reactor (tier per extension, buffer formula, start-energy rule, idle heat loss, cross-recipe extension) list their full mechanics; the old Advanced Fusion tooltip promised modules it does not have. Shared lines describe the Parallel, Thread, Accelerate, Overclock and Output Boost Hatches a pattern accepts.
- The Steam Elevator and its 22 modules (GTNL, used with permission) list their full mechanics per tier: range, steam upkeep and where it is paid from, cycles, yields, doubling chances, effects, circuits and costs, read from the module formulas; each says what GTNA replaced from GTNL (Blood Magic flight, Forestry bees, CropsNH, EnderIO spawners, Thaumcraft effects). The oil drill tooltips now give the real cycle and yield of tiers I to III.
- 48 GTOCore megafactories and processing ports list their mechanics from the GTNA code: coil parallels 2^(coil temperature / 900 K) or the Parallel Hatch, heat per voltage tier and the coil gate, glass-tier parallels, each special hatch the pattern accepts (Parallel, Thread, Accelerate, Overclock, Output Boost) with its rule, the overclock kind, fluid upkeeps (Blaze, Ice), coil discounts (Chemical Plant, cracker, pyrolyse oven), the ISA Mill ball wear, the Fishing Ground loot modes and the greenhouse light rule. GTO recipe types and features GTNA does not have are named in a "not ported" line.
- The remaining 30 GTOCore ports (hyper reactors, Artificial Star, Fuel Cell Generator, Generator Array, the two large turbines, Dyson Sphere, Space Elevator and modules, research and computation machines, primitive and storage machines, slaughterhouse, PCB factory, fluid rig) list their full mechanics from the GTNA code; each says what GTO had that GTNA does not.
- The nine GregTech Leisure ports and the two GTLsupb ports (Universal Factory, Primitive Stone Furnace) list their mechanics from the GTNA code in GTNA's own words (GTLCore declares no licence file); the Universal Factory reads its scaling mode, warmup, overload and batch numbers from the GTNA config.
- The GTNA originals (Kinetic Orbital Lance, Dimensional Rift Gate, Antimatter Collider Ring, Stellar Containment Chamber) and the Nexus Flux Matrix, Nexus ME Hypercore and Duration Tester list every rule of their cores: bank and bench formulas, impact regimes, aim and capsules; tuning, resonance and output formulas; beam energy, luminosity and particle yields; accretion, extraction caps, collapse and starquakes; capacitor, transfer and thread numbers. Every GTNA multiblock now uses this layout: the old generated tooltips are gone, and a GameTest and a unit test fail if a multiblock has none.
- Multiblock tooltips keep the "Supports Multi-Amp, Laser and Wireless Hatches!" line, read from the structure pattern, and the modes of machines that switch recipe types. They show no structure section (dimensions, controller, casing and hatch counts) and no pollution line (D-431).
- Steam balance numbers in tooltips no longer carry a "(Normal)" label when the pack has a single balance; labels only appear when several variants are listed (D-436). GTNA alone, without a pack, keeps its plain translated lines.
- **New shapes for three multiblocks** (D-437). The ME Storage is the "Data Conduit": an octagonal data duct on a titanium keel, 6 storage cores per repeated slice, 1 to 128 slices (768 cores at most, as before), one ME Storage Access Hatch on the 3x3 front panel. The Nexus Flux Matrix is the "Tesla Coil": a wide steel base, the 7x7 capacitor column behind borosilicate glass, loose busbars and a 21-block discharge toroid; 25 capacitors per floor, 2 to 30 floors (750 at most); energy hatches go on the front and back 3x3 panels. The Nexus Assembly Forge is the "Orbital Forge of Crossed Rings": a chamfered cross base, two crossed rings and an octahedral core on a europium spindle; hatches only on the 5x5 front panel, and the plain zirconia behind it counts toward the minimum of 20, so every panel slot can hold a hatch. The shapes live as readable text in `pattern/*.aisles`. **Existing machines of these three must be rebuilt.**
- **Machine renders** (D-434): a client option `client.machineRenders` (OFF, LOW, HIGH; default HIGH) for every GTNA machine render. OFF hides the effects only (blocks taken out of the world, like the Forge of Gods rings, the collider ring and the lance gun, stay drawn; the Stellar Chamber's gravity and sound stay on); LOW draws effects up to half the distance and skips the expensive passes (second star shell, lens, field lines, fewer particles).
- The Nexus ME Hypercore gets a holographic core: one cube per installed crafting module orbiting the lattice in a shell per tier, data streams to every crafting CPU interface and a pulse while jobs run (a strong one when a job starts); a gold fractal shell in transcendent mode.
- The Antimatter Collider Ring draws its two counter-rotating beams as shaded ribbons, a white-hot flash at both detectors and bubble-chamber tracks curling out of every collision. The Kinetic Orbital Lance shows its capacitor charge running down the bore between shots, a shaded beam and trail, and the return capsule re-entering in a plasma sheath. The Dimensional Rift Gate gets a shimmering lens rim and debris spiralling into the horizon.
- The Nexus Flux Matrix shows a plasma column filled to the network charge and coloured by the average capacitor tier, with arcs to the toroid; the ME Storage lights up its cells by storage use and fills a capacity ring; the Nexus Assembly Forge projects a hologram of the item being forged with a scan plane and a nanite swarm.
- GTNA now requires TypeOmega Lib 0.7.0.
- **Multiblock previews of huge structures** (EMI page and the Shift + right-click hologram). The EMI page no longer builds a position and a block entry for every air cell of the bounding box (98% of the cells of a megastructure) and its block, parts and predicate maps use position hashing; the first tick no longer restarts the scene compile a second time. The hologram skips air before allocating anything, compiles one view per layer and reuses it when the same controller is clicked again, stops its compile threads and frees its buffers when it expires, and culls internal faces (the GTCEu 0.8 block scale is unchanged, so interior blocks no longer show through the gaps). The hologram shows the whole structure first, whatever its size, and each further click cycles the layers as in GTCEu; the client option `client.hologramBlockCap` (default 0, no limit) is optional: when set, a structure above it shows one layer, the controller's first, with a message in English, Portuguese and Chinese. Timing lines start with `[GTNA perf]`; add `-Dgtna.previewTiming=true` to the Java arguments to see them in `latest.log`. Needs TypeOmega Lib 0.8.5.

### Added
- **Wireless ME network** (D-444, ported from GTLCore, LGPL-3.0). The Wireless ME Network Core plugs into an ME cable or ME block with its front and names the network on its screen; the Wireless ME Network Binding Tool saves a network (Shift + right-click a core, right-click the air for the list, or the picker key from any inventory slot or the Curios "Wireless Connector" slot) and binds any ME part, GregTech ME hatch, interface or pattern provider you right-click to it, with no cable. Shift + right-click replaces a binding, Shift + left-click unlinks, left-click in the air clears the tool, and sneak-placing a block while carrying the tool binds it. Networks belong to the effective FTB team of the core's owner (the player without FTB Teams); a machine owned by another team cannot be bound. Every bound member is re-checked every 10 seconds, so a reloaded part rejoins by itself. EV assembler recipes. Texts in English, Portuguese and Chinese; the extra terminals of GTLCore are not part of it.
- `modernspace_campus_groups.json`: on a ModernSpace campus the Bose-Einstein Condensate, Forge of Gods, Space Elevator, Steam Elevator and Dyson Sphere modules get plots next to their main machine.
- **Nexus Terminal v2** (D-439). The terminal now scans a structure into a plan once and every function reuses it. Builds reserve their blocks in one batch per item (one ME extraction, one inventory pass), place plain blocks with their facing in a single update, play one sound per build, and above 4096 cells run as a job of at most 2048 blocks or 2 ms per tick, with a progress bar on the action bar; Shift+click a controller (or the Cancel button) cancels it and returns what was not placed. A 4961-cell build went from one long tick to about 30 ms of work spread over three ticks.
- Left-clicking a controller with the terminal scans it without touching the world: a chat summary with a [report] link and coloured boxes through terrain for 15 s (green place, orange replace, red blocked, yellow clear, magenta missing material, cyan hatches). The report lists every cell by kind with its position, the materials (need, inventory, ME, missing) and the ME crafting status; "show boxes" lights the listed cells.
- The ME link works with any active ME block (Shift+click), from any distance and dimension, through the AE2 API. Missing blocks that have a pattern are crafted by the ME on their own when building, and from the Materials tab with "Ask the ME".
- Replace mode swaps a wrong block or another tier directly: the old block goes to the ME, then the inventory, and the swap is skipped if there is no room or put back if the placement fails. The new Dismantle mode takes the whole structure apart into the ME and then the inventory, all or nothing; hatches that still hold items or fluids stay.
- A hatch plan: per function (input/output bus and hatch, energy, dynamo, maintenance, muffler, parallel) pick one hatch and tier, None, or Automatic; the pattern's hatch limits still decide where hatches go.
- The terminal window has four tabs in the GTNH look of TypeOmega Lib: Build, Tiers, Hatches and Materials. Builds that would leave the world's height limits are refused. The scan, batching and safe-swap design follows gt_shanhai's Ultimate Terminal (LGPL-3.0), rewritten for GTNA; see THIRD_PARTY_NOTICES.md.
- **EMI pages for the four GTNA originals** (D-435): Antimatter Collider Ring (one page per magnet tier and the electron mode), Dimensional Rift Gate (one per biome), Kinetic Orbital Lance (one per target body) and Stellar Containment Chamber (neutron star, magnetar, collapse). GTNH-style pages from the `ui` module of TypeOmega Lib: a pixel-art drawing of the process with the slots in it (new art, to be reviewed by the author) and lines whose numbers come from the machines' cores. Their GT recipe type is a dummy, so they were missing from EMI before.

### Fixed
- Nexus Terminal Dismantle mode switches itself off after one use, so the next right-click builds again instead of dismantling by accident, and it now keeps the controller and every hatch and bus (any GTCEu part machine) in place: only the structure blocks (casings, coils, glass, frames) are taken.
- Machine renders drawn through walls: vanilla switches the depth test off after every chunk layer and batch of block entities, and the Flux Matrix, ME Storage, Assembly Forge hologram, Nexus ME Hypercore, Collider Ring, Rift Gate and Kinetic Orbital Lance effects never switched it back on. They now draw with the depth test on (no depth write), so blocks in front hide them while glass still blends over.
- Nano Forge tier 4 built with the Nexus Terminal: "Module Build" 3 or more laid the tower, the tier 2 and 3 extensions and the tier-4 structure on top of each other (174 cells held two different blocks) and the machine only formed as tier 3. Tier 4 is a structure of its own, as in GTNH, which builds it instead of the tower; the terminal now builds it alone from Module Build 3 (1 and 2 still add the tier 2 and 3 extensions), and the controller forms as tier 4 from that structure alone. The tier-4 tooltip line says so in English, Portuguese and Chinese. GameTests build tier 4 with the terminal and check that it forms as tier 4 with no tower block left, that a hole stops it forming, and that tiers 2 and 3 still build.
- Module and extension lines (Nano Forge tiers, KubeJS modules) now sit above the mod name as their own tooltip section, instead of after it with a second mod name.
- Nano Forge screen: the tier line is split in two short lines and no longer runs past the edge.
- Eye of Harmony: the old Z-key manual is gone; it added its own short pages under the tooltip. The GTNH-style tooltip already holds all of its mechanics and is paged by TypeOmega Lib.
- EMI pages of the Antimatter Collider Ring, Dimensional Rift Gate, Kinetic Orbital Lance and Stellar Containment Chamber: empty slots are gone, the arrows of the art fill like GTNH progress arrows, long lines shrink to stay inside the panel and the input tanks find the material's fluid in any form. Needs TypeOmega Lib 0.8.1.
- Nexus Terminal, Tiers step: the "stellar" family listed the Stellar Containment Chamber controller; it now lists the stellar containment casings (GTNA has ported only the tier-3 Ultimate Stellar Containment Casing).
- The Nexus ME Hypercore and the Antimatter Collider Ring never formed from the dev build command: both reach below their controller and the terminal never replaces terrain. `/gtna_dev_build` now lifts the controller so the structure's lowest block sits at the player's level and logs the pattern error when a build does not form; GameTests auto-build both and check that they form.
- The Nexus Terminal auto-build placed only the controller of the new ME Storage: a structure whose repeated aisle comes before the controller was laid out as if every aisle repeated its maximum, 127 blocks away. It now starts behind the controller by the aisles actually laid. The Nexus Flux Matrix preview and auto-build now show its capacitors (an empty capacitor slot still forms). GameTests build the ME Storage, Flux Matrix and Assembly Forge with the terminal alone and check that they form and that their previews hold every block.
- Tooltip lines no longer show twice: the Debug Energy, Input and Laser Hatches, the Debug Input Bus and the Thermal Conductor Hatch added their lang `.tooltip` line on top of the one GTCEu adds by itself, and the Integrated Ore Processor repeated the "Auxiliary Module" header for each KubeJS module. A GameTest fails if any GTNA item repeats a tooltip line.
- The Nano Forge extension lines now read "Tier N extension: raises the structure to tier N if every lower extension is built" instead of "Extension: tier N", in English, Portuguese and Chinese.
- 33 GTNA material sets (End Steel, Odyssey Nano Superalloy, Platinum Manganese Antimony, Fall King and others) now draw GTCEu's hot-ingot glow on their hot ingots; their models pointed the overlay layer at an empty texture.

## [0.6.2] - 2026-11-23

### Changed
- GTNA now requires [TypeOmega Lib](https://github.com/Type-Omega/TypeOmega-Lib) 0.6.1 or newer, the renamed GTIA Lib: Maven `com.typeomega:typeomega-lib`, mod ID `typeomegalib`, package `com.typeomega.lib`. Addons that import lib classes must update the package. TypeOmegaCore content now uses the `typeomega` namespace.

- **The wireless energy network and the wireless steam network are shared by the FTB team.** With FTB Teams installed, every member of a party reads and fills one network; a solo player keeps the network he had, and without FTB Teams networks stay per player. Existing worlds migrate by themselves the first time a network is used: each member's own network is added to the team's once (EU and steam are summed, never copied), and the move is saved. A player who leaves a team leaves the energy with it and starts an empty network; a player who joins a team brings his own network into it. Each member's Nexus Flux Matrices join the team's.

- **Several Nexus Flux Matrices on one network add up.** Before, the last matrix to form overwrote the network's capacity and stats. Now capacity, capacitors and transfer limit are summed, efficiency and tier are averaged by capacitor count, and one unlimited matrix makes the network unlimited. A matrix that unforms or is broken takes only its own share out of the sum; stored EU stays. Hatches work in every dimension that has a matrix. Matrices are saved with the network, so a matrix in an unloaded chunk still counts. Worlds from 0.6.1 switch to the sum the next time a matrix forms.

- The GTCEu Large Boilers (bronze, steel, titanium, tungstensteel) accept a **Wireless Steam Output Hatch** (bronze or steel) where a fluid output hatch goes, so a boiler can feed the team's wireless steam network. The hatch is still rejected by every other multiblock that takes fluid output hatches.

### New multiblocks: the naquadah reactor ladder
- **Large Naquadah Reactor** (from GregTech Odyssey): burns Naquadah Fuel or Enriched Naquadah Fuel with hydrogen at 2,097,152 EU/t (UHV), or with oxygen or nitrogen plasma at 524,288 EU/t for 32 times as long. Up to 3 fluid input hatches; dynamo or laser source hatch.
- **Naquadah Hyper Reactor** (GTNA original, 96 × 38 × 24): the best naquadah reactor. Same fuels at UEV, four times the EU per mB. Oxygen plasma gives 8x parallel, nitrogen plasma 16x (40 mB per boosted run). Hatches go in the ring around the controller.
- New fluids **Naquadah Fuel** and **Enriched Naquadah Fuel**, with default Large Chemical Reactor recipes at UV; modpacks can replace them by id.
- New block **Extreme Strength Tritanium Casing** (GregTech Odyssey texture).

### Kinetic Orbital Lance screen
- The target is drawn as itself (craters, Psyche's metal glint, Europa's cracks, Arrokoth's two lobes, Nexus-1's lattice) and orbits on the display; the slug crosses the firing arc after a shot and the impact flashes; returning capsules travel back along the arc.
- The orbital map moves: bodies orbit at Kepler-like speeds, the Sun pulses, a marching line points at the target, the selected body has a turning ring, and clicks pick the body where it is drawn. Labels no longer overlap or run under the card. The card shows the body, the bodies to survey first when it is locked, and the correct capsule time (it showed the old linear formula).
- The display shows time to a full bank, the time to the next capsule landing, and says when Nexus-1 needs Magnetarium ingots. Over-budget mass or heat turns red on the bench, and lit rails pulse.
- The field manual no longer says heavier slugs carry more or that the bank grows with rings.

### Original multiblocks: progression fixes
- **Dimensional Rift Gate:** every recorded harmonic raises the maximum depth by 5 (base 5). With the five surface harmonics a consonant chord reaches the Civilisation Relic (depth 20) and the tritone the Void (depth 40), so Precursor Residue and Void Ash can be obtained; the depth was stuck at 8 before.
- **Antimatter Collider Ring:** the e+e- proposal no longer locks the ring into electron beams that quenched every second. It unlocks an e+e- button: electron beams stop at 100 GeV per beam (like LEP), count twice in physics runs, and protons come back with one click. Heavy ions, the neutronium magnet and X-Nexus are reachable again.
- **Kinetic Orbital Lance:** the aim asks for up to 2^20 CWU/t instead of 16,000, so a Supercomputing Center network keeps improving the accuracy on far bodies.

### Fixed
- `mods.toml` now declares Applied Energistics 2 as required: GTNA never loaded without it, and Forge now says so instead of crashing. The unused Stargate Journey entry is gone.
- The Thread Hatch tooltip no longer says it only works in the Duration Tester and KubeJS machines; it names machines that use it.
- The Forge of the Gods TCT upgrade text now describes the formula the code uses (SA ×3 in the Melting Core and in the Power Forge with DoP, ×2 elsewhere).

### Documentation
- The wiki is rebuilt in English, Portuguese and Simplified Chinese, checked against the code; the language switcher no longer leaves the site (#4). A Translating page explains how to add a language.
- Formulas on the wiki are typeset with LaTeX (MathJax).
- New wiki pages, in the three languages: one per original multiblock (Kinetic Orbital Lance, Dimensional Rift Gate, Antimatter Collider Ring, Stellar Containment Chamber) with formulas, tables computed from the code, current screens and known issues; the naquadah reactors; the planned Pressurized Water Reactor. The old Portuguese-only design sheets are no longer published.

## [0.6.1] - 2026-10-17

### Compatibility
- GTNA needs GTCEu 7.5.3 or newer; with an older GTCEu, Forge now stops with a missing-dependency message. The crash in [#1](https://github.com/Type-Omega/GregTech-Nexus-Addon/issues/1) (`NoSuchFieldError: CLUSTER_MAX_HARVESTABLES` with GTNA 0.1.0 and GTCEu 7.4.1) came from that old pairing; update both mods.

### Dependencies
- GTNA now requires [TypeOmega Lib](https://github.com/Type-Omega/TypeOmega-Lib) 0.5.0 or newer. The multiblock module registry moved there (`com.typeomega.lib.module.ModuleRegistry`); `GTNASubPatterns` keeps working and forwards to it. `Int128`, `BlockPosLongSet` and `BlockPosHashing` moved there (`com.typeomega.lib.data`); addons that imported them from GTNA must update the import.

### Fixed
- 10 recipes failed to load because they used item forms that do not exist: Space Drone MK II, MK V and MK VI asked for quadruple wires of Duranium, Americium and Darmstadtium (no cable in GTCEu); they now use Europium (UHV cable) and the UXV superconductor. Ytterbium, Thallium, Erbium, Hafnium, Rhenium and Gadolinium get a dust form, so the ore processing, stellar synthesis and rare earth recipes that output them load.
- 0.6.0 failed to load on clients without JEI (EMI-only packs): a debug command named a JEI type in a class every client loads. The JEI part is now its own class, registered only with JEI installed, and a unit test fails if a JEI type appears outside JEI-only classes.

### Performance
- Multiblock preview shapes are cached with a soft reference: EMI builds the shapes of every multiblock when it reloads, and keeping them all made clients with little memory run out of it; the JVM now drops them under memory pressure and rebuilds them on demand.
- Single-block machines no longer build a list of their covers several times per tick to look for the infinity covers. With 2,000 working LV Electric Furnaces a server tick drops from 8.37 ms to 3.74 ms (−55 %): the six sides are read once per machine per tick for both infinity covers.

## [0.6.0] - 2026-10-16

### Original multiblocks: endgame role
- Each original now produces something only it makes, and the four feed each other:
  - **Kinetic Orbital Lance**: Arrokoth capsules bring Primordial Tholin, Nexus-1 capsules bring Nexium. Nexus-1 can only be hit with the new Magnetar Slug (Magnetarium ingots, mass 2000 t).
  - **Stellar Containment Chamber**: a magnetar starquake drops 4 Magnetar Crystals, a collapse drops 64 Degenerate Core Matter. Each 60 s of magnetar field uses one Forgecore plate from the Mass Injector; without one the field drops and the crust takes 10% damage.
  - **Antimatter Collider Ring**: the Neutronium Magnet proposal needs 1024 fine Nexium wire in the input buses (used when it completes).
  - **Dimensional Rift Gate**: each biome drops one exclusive material (Prismatium, Chronomercury, Forgecore, Vivispore, Abyssal Antimatter, Precursor Residue, Void Ash). From depth 40, each Depth Anchor also uses one Contained X-Nexus.
- Endgame recipes now use them: antiproton cells in the Cosmic Neutronium and Infinity antimatter fuel rods and the Forge of Gods siphon casing; Higgs, top and Prismatium in the Gravitational Lens; X-Nexus and the Rift Singularity in the Forge of Gods controller; Degenerate Core Matter, Chronomercury, Void Ash and the Rift Singularity in Eye of Harmony field generators from the Advanced tier (lower tiers unchanged, since the Rift Gate is built with them and runs on SpaceTime); Primordial Tholin, Precursor Residue and Vivispore in Forge of Gods casings.
- Default construction recipes for the four originals, their special hatches, Rift Probe, Depth Anchor, Target Cartridges and the structure blocks that had none (Radiant Naquadah Alloy Casing, Precision Field Sync Casing, Nanite Shielding Glass, Degenerate Matter Core), plus a UIV route for Cosmic Neutronium Borosilicate Glass. Only GTCEu and GTNA items; a modpack can replace them by id.
- New processing: Nexium and Forgecore ingots (blast furnace), Nexium fine wire, Forgecore plates, Magnetarium (mixer + blast furnace).
- Field manual: new Endgame chapter and two lore pages for each original (en, pt_br, zh_cn).

### Item effects (RenderBlender no longer needed)
- GTNA now draws its own item effects: `gtna:halo`, `gtna:glow_edge`, `gtna:cosmic`, `gtna:eternal` and `gtna:unstable` model loaders, with a new procedural shader and new halo textures. RenderBlender is no longer used.
- Fixes material icons (ingots, plates, dusts, gears, wires, gems of 56 GTNA material sets) showing as missing textures when RenderBlender was not installed (0.5.4–0.5.5). Icons now always render; the effect is drawn on top.
- KubeJS: `GTNAClientEvents.itemEffects` (client scripts) adds, replaces or removes effects per item or per GTCEu material. Example in `examples/kubejs/client_scripts/gtna_item_effects.js`.
- Client config: toggle halos, glow edges and shader effects, and set the animation speed.

### New multiblocks (GTO)
- **Large Incubator**: Incubator with Parallel Hatch; the glass tier caps the voltage tier, and the cleanroom filters set the filter tier a recipe may ask for (`filter_casing` recipe data: 1 plain, 2 sterile).
- **Kerr-Newman Homogenizer**: Mixer running several recipes at once (Thread Hatch), Parallel and laser hatches.
- **Nyarlathotep's Tentacle**: Assembly Line running several recipes at once with coil parallel and an Optical Data Reception Hatch.
- **Giant Sintering Array** (new `gtna:sintering_furnace` type): coil temperature gate, parallel `4^glass tier`.
- **Integrated Vapor Deposition System** (new `gtna:chemical_vapor_deposition` and `gtna:physical_vapor_deposition` types): several recipes at once, parallel `4^glass tier`.
- **Reaction Furnace** (new `gtna:reaction_furnace` type): coil furnace like the Electric Blast Furnace, with an upgrade module that unlocks the Parallel and Accelerate hatches.
- **Dyson Sphere Launch Silo** and **Receiving Station** (new `gtna:dyson_sphere` type, Dyson Swarm Module item): the silo puts swarm modules in orbit of its planet, the station turns them into laser power, needing computation and liquid helium; the swarm takes damage over time.

- **Space Elevator** with the **Assembler Module** and **Resource Collection Module** (new `gtna:assembler_module`, `gtna:miner_module` and `gtna:drilling_module` types; Nanotube Spool and Space Drones MK I–VI): above ZPM, with computation and 256 Nanotube Spools, the elevator powers up to twelve modules; the Power Module MK (I–V) sets their parallel `4^(MK - 1)` and which Assembler Module recipes they may run. The Resource Collection Module mines 20 asteroid ore mixes and collects 11 gases with drones and rocket fuel.

### Bose-Einstein Condensate (GTNH)
- **Five multiblocks** on a physical condensate network: the **Entanglement Apparatus** turns molten metals and fluids into 19 kinds of **entangled condensate**; the **Containment Field** stores it (field strength = capacity and EU/t, voided on power loss); the **Maxwell Gate** lets it flow one way, with filters; the **Observation Array** feeds nanites, EU and condensate to its **Teleportation Nodes**, which craft the **Condensate Assembly** recipes step by step, one nanite tier per item slot.
- **Bose-Einstein Condensate Conduit** (dye it to split networks) and its casing; **BEC Hatch**, **Nanite Containment Bus**, **Line-Of-Sight Connector Hatch** (with the beam), **Nanite Tier Detector**, **Condensate Detector** and **Teleportation Node Controller** hatches; the BEC casings; 28 **metamaterials** and the **Transdimensional Alignment Matrix**.
- Every GTNH BEC recipe whose output exists in GTNA, including the BEC casings and the Godforge and Eye of Harmony parts. The Singularity Shielding Casing and the Medial and Central Graviton Flow Modulators now come only from the BEC, as in GTNH; their temporary assembly-line recipes are gone.
- New materials: **Bedrockium**, **Tairitsu**, **Inactive** and **Boundless Cosmic Solder**.

### Nano Forge
- **Tier 4**: the MagMatter extension (GTNH structure with its own casings) and MagMatter Nanites. With a nanite equal to the recipe's output in an input bus, the forge drains all molten MagMatter from its hatches for extra parallel and a shorter duration, as in GTNH.

### Fixed
- Structure check (the controller's refresh button): when the machine is formed but an optional GTNA module is not, the message now says the machine works and only the module is incomplete. It used the same "Structure incomplete" text as a broken structure, so a formed Electric Blast Furnace looked broken (player report on 0.5.2 and 0.5.5).
- Kinetic Orbital Lance: capsules return in `30 · ln(1 + d / 50)` seconds (about a minute from Nexus-1 instead of 231 hours; capsules already in flight are shortened); energy is a direct draw on the owner's Nexus network and shows in the Nexus terminal; the shot effect ends when the machine is switched off; the Magnetar Slug has its name in every language.
- Antimatter Collider Ring: accepts up to two input buses (the Neutronium Magnet's Nexium wire goes there).
- SpaceTime block and frame were invisible: 14 material-set block models lacked the `forge:composite` loader.

### Original materials: textures and halos
- The 12 materials of the originals have 32×32 animated textures (48 frames, with a short event per material) and their own 128×128 animated halo: field lines, a comet, pulsar beams, a compression vortex, iron filings, spectral rays, a clock, a corona, spore tendrils, dark tentacles, a nanite swarm and an ash sink. Halos sit on the main forms only (ingot, gem, dust, plate, rod, fine wire) and stay within the slot.
- JEI/EMI info pages for the originals' exclusive materials and items (en, pt_br, zh_cn).

### Tests
- New GameTests: every GTCEu multiblock forms from its own preview with GTNA loaded (71 machines); the EBF stays formed without its optional module; the lance's bank is paid from the Nexus network, exactly, and stops on an empty network.
- New unit tests: material-set models (composite loader, missing textures, animated strips without `.mcmeta`) and the originals' lang keys in en_us, pt_br and zh_cn, including the keys built from enums.

### Other
- **Tiered glass**: any of 13 glasses (Tempered, MV, through Cosmic Neutronium Borosilicate, MAX) in structures that read a glass tier; all glass of one structure must match. Six GTO borosilicate glasses added (Titanium, Tritanium, Enderium, Quarks, Draconium, Cosmic Neutronium).
- New GTO casings: Shielded Accelerator, Bioactive Mechanical Casing, Advanced Fusion Coil, UHV Accelerator Electromagnetic Coil, Uruium Coil Block, Spacetime Assembly Line Casing, Quark Pipe, Space Elevator Internal Support and Support, Space Elevator Power Modules MK I–V, Dyson Deployment Magnet, Core and Casing.
- Recipe types left empty where GTO's recipes need GTO-only materials (sintering, vapor deposition, reaction furnace); packs add their own through KubeJS.
- GTO's Dimensional Bridge Casing is GTNA's Spatial Casing (the old `dimensional_bridge_casing` id already migrates to it).
- Not ported: GTO's Radiation Hatch (Large Incubator), Suprachronal and Circuit Assembly Line modes (Nyarlathotep), the Kerr-Newman black-hole effect (closed GTOLib), the Machine Access Link.

## [0.5.5] - 2026-10-11

### Fixed
- Crash on launch with JEI 15.32 and newer: `client.UniversiumJeiFluidMixin` targeted the old `FluidTankRenderer.drawTiledSprite` signature (JEI 15.32 added a `TilingDirection` parameter). There is now one injection per signature, each with its exact descriptor and optional, so the Universium fluid overlay works with any JEI 15.x. GTNA now builds against JEI 15.62.0.219.
- The same safeguard for the other viewer-dependent injections: the Eye of Harmony tab sizing in EMI (`setPage`) and the stale-slot guard of GTCEu's JEI multiblock pages.

## [0.5.4] - 2026-10-11

### Changed
- Brazilian Portuguese (pt_br) translation completed: the 313 keys that were still missing (pattern buffer, structure checks, overclock and accelerate hatches, terminal, research, materials, multi-plates and creative tabs) are now translated.

## [0.5.3] - 2026-10-11

### Faster previews of huge multiblocks

- The cached scene of LDLib (EMI/JEI multiblock previews and structure GUIs) is now compiled off-thread in batches of 4,096 blocks, each in its own vertex buffer, and drawn as batches finish. Very large structures no longer overflow a single buffer or stall until the whole structure is built. Technique from GTLCore (LGPL-3.0).

### Other

- New `researchTree` gameplay option (default on): turning it off removes the research tree key, screen and commands, for packs without research nodes.
- Simplified Chinese (zh_cn) translation.

### Debug parts for testing (creative only, no recipes)

- **Debug Energy Hatch** and **Debug Laser Target Hatch**: work like the GTMThings Creative Energy Hatch and Creative
  Laser Hatch. They are input-only parts with a receiver buffer (16 ticks of voltage x amperage, 64 for the laser
  hatch) that recipes drain and the tick refills; they never push energy into neighbours. GUI: tier selector, free
  voltage field and amperage with -/+ buttons. The laser hatch starts at 4096 A, is at least IV and 256 A, and is a
  laser container. Any change re-forms the multiblock at once.
- **Debug Input Bus** and **Debug Input Hatch**: mark items or fluids in their 3x3 ghost slots; recipes get endless
  amounts and nothing is consumed. Both keep the circuit slot.
- **Debug Energy Cover**: keeps the energy buffer of any GregTech machine full.
- All of them can be turned off with the `debugParts` hatch toggle in the config.

### ME Export Buffer

- The GUI now shows 9 item rows and 9 fluid rows side by side (it showed 3 of each). The buffer itself already held
  any number of item and fluid types.

### ⚠️ Personal Space moved to ModernSpace

- **Personal Space is no longer part of GTNA.** It now lives in its own mod, **ModernSpace**. GTNA no longer depends
  on **Infiniverse**.
- **Keep your personal dimensions:** install ModernSpace (0.3.1 or later) together with this GTNA version. The first time an old world
  opens, ModernSpace imports it automatically: dimensions, settings, portals, players inside a personal dimension and
  portal items. The files it changes are backed up with a `.modernspace_backup` suffix.
- Without ModernSpace, old portals disappear and the personal dimensions stop loading. Their folders stay in the save.

### New multiblocks (ported from GTOCore)

- **Processing:** High Energy Laser Lathe, Extreme Compressor, Gemini Containment System (packer), Giant
  Electrochemical Workstation, Heavy Rolling (bender), Hand of Arachne (loom), Desulfurizer (with an optional extension
  structure), Rare Earth Centrifugal, Lightning Rod (arc generator), PCB Factory (three structure tiers, chosen with a
  screwdriver), Compound Extreme Cooling Unit (vacuum freezer, atomization and, on its larger structure, plasma
  condensing), Dimensional Focus Engraving Array, Star Ultimate Material Forge Factory and Space Probe Receiver (works
  only in space).
- **Plasma and power:** Hyperdimensional Plasma Fusion Core (runs Plasma Forge recipes in parallel), Hyper Reactor and
  Advanced Hyper Reactor (booster plasmas set per recipe), Fuel Cell Generator (absorption, transfer and release modes
  with membrane electrodes and redox-flow electrolytes).
- **Research:** Supercomputing Center (three tiers: HPCA, NICH and GWCA components, MFPC coolant in the new Thermal
  Conductor Hatch), Data Center and Analysis & Research Center.
- New recipe types, casings, glasses, materials and parts that come with them. Some GTOCore recipe types ship empty
  (or with only the recipes whose ingredients exist outside GTOCore) so modpacks can fill them.
- A new check makes sure every recipe type, block and item has an English and Portuguese name and a model.

### Multiblock tooltips

- Every GTNA multiblock now uses the same tooltip layout: machine type, a flavor line, a short description and
  colored bullet lines for bonuses, numbers and restrictions, followed by the source addon.
- Several tooltip numbers were wrong and now match the machines (Large Steam Circuit Assembler parallel, Large Steam
  Centrifuge, Thermal Centrifuge and Alloy Smelter speed, Steam Elevator Apiary and Beacon modules).

### Batteries

- The Really, Extremely, Insanely and Mega Ultimate Batteries are now rechargeable batteries (UEV, UIV, UXV and OpV),
  tagged `gtceu:batteries/<tier>`.

## [0.5.2] - 2026-10-07

Big endgame update. Changes below are relative to 0.5.1.

### ⚠️ Dependencies

- **New required dependency: [Infiniverse](https://www.curseforge.com/minecraft/mc-mods/infiniverse) 1.0.0.5 or newer** (used by Personal Space dimensions). It is not bundled; install it alongside GTNA.
- Optional: **Ad Astra** (planet ores, planet simulations in the Eye of Harmony, planet dimension icons) and **SGJourney**.
- Tested with GTCEu 7.5.3.

### New multiblocks

- **Forge of Gods** (GTNH): controller with ring sub-structures, upgrade tree, milestones, fuel and battery, cosmetics, star and beam rendering, and the **Smelting, Molten, Plasma and Exotic** modules. The Plasma Module now also covers the GT++ metals (Celestial Tungsten, Astral Titanium, Hypogen, Rhugnor, Six-Phased Copper…).
- **Dimensionally Transcendent Plasma Forge** (GTNH): coil heat, EBF-style overclock and the catalyst discount after long continuous runs.
- **Transcendent Plasma Mixer** (GTNH): powered only by the owner's wireless network; the full cost is paid when a recipe starts.
- **Nano Forge** tiers 1–3 (GTNH) with 11 nanites. The tier nanite goes in an input bus (GTCEu controllers have no slot).
- **Advanced Fusion Reactor** (GTO) with four tier extensions and an overclock extension. It replaces GTNH Fusion Mk4/Mk5.
- **ME Export Buffer** (GTMThings style).

### Eye of Harmony

- **Planet simulations:** Nether, End and, with Ad Astra, Moon, Mars, Venus, Mercury and Glacio, each with its own Planet Block, rocket tier and ore catalogue.
- **KubeJS support** for adding and editing simulation programs.
- **Recipe viewers:** reworked JEI page that matches the EMI layout (separate item and fluid grids, one page per simulation, the window grows to fit).
- **Recipes:** controller, casings and field generators now use fluids, as in GTNH.

### Content

- **Forge of Gods material chain** ported from GTNH: Creon, Mellion, Transcendent Metal, Six-Phased Copper, Hypogen, Rhugnor, Phonon Medium, Tengam, UIV/UMV superconductors, Infinity, Eternity, Shirabon, Dimensionally Shifted Superfluid, the Excited catalysts and more, with default recipes.
- **GTNH Forge of Gods components:** Stable Boson Containment Unit, heat capacitors, Thermal Superconductor, Tengam Electromagnet, Graviton Anomaly, Cosmic Fabric Manipulator, Force Field Glass, Field Restriction Coil, Raw Tesseract, ZPM3–ZPM6 batteries. The Forge of Gods progression and upgrade costs now follow GTNH.
- **New circuits:** Optical (UV–UIV) and Exotic (UHV–UXV) circuit families. OpV/MAX circuits are left to modpacks.
- **Recipes GTCEu lacks:** default recipes for UHV–OpV components (motors, pistons, pumps, conveyors, robot arms, emitters, sensors, field generators), UEV–MAX machine casings and energy hatches, and UU Matter. All of them can be replaced with KubeJS.
- **Ad Astra planets:** ore veins, and proper dimension icons in GTCEu dimension conditions (World Data Scanner, ore veins).
- **Hatches:** high-tier module hatches and wireless hatch recipes.
- **Restricted parts:** recipes for the output-boost and infinite-input parts. They only act on recipes of their own tier.
- **Flotation line:** the full reagent chain (carbon disulfide, ethylates, xanthates, turpentine).
- **Removed:** Matrix Modules I–IV and the Nexus Hypercore Casing.

### Personal Space

- Port of the GTNH PersonalSpace dimensions:
  - configurable worldgen and sky;
  - editor GUI;
  - portal and portal book;
  - `/pspace` commands.
- The portal now appears in the creative tab and has an LV recipe made with normal obsidian.

### GTO machinery and balance

- **GTO machines:** Blaze Blast Furnace, Cold Ice Freezer, Chemical Plant, Mega Alloy Blast Smelter, ISA Mill, Rocket and Supercritical turbines, Industrial Flotation Cell, Vacuum Drying Furnace, Component Assembler and Component Assembly Line.
- **Dehydrator family:** full LV–OpV set.
- **Wireless:** energy HUD overlay.
- **Balance profiles:** configurable profiles for the Universal Factory, Nexus wireless loss and ME Pattern Buffer capacity.

### Fixes

- **Missing names:** item and block names no longer disappear (two language generators were overwriting each other).
- **Material textures:** icon sets for Hypogen, Chromatic Glass, Dragonblood and Black Dwarf Matter, plus extra plate forms for the custom sets.
- **Fluid textures:** original textures for Infinity, Eternity, Hypogen, Chromatic Glass, Rhugnor, Dragonblood, Primordial Matter, the Phonon fluids and Stable Baryonic Matter. Fluids with no texture get their own colour instead of white.
- **Item textures:** glowstone nanite animation fixed; ZPM4–ZPM6 batteries are now tinted per tier.
- **Tooltips:** the new multiblocks use the standard tooltip format with source attribution.
- **Nano Forge:** tier 2 and 3 extensions now use the Assembly Line Casing, as in GTNH.
- **ME Pattern Buffer:** upgrades no longer spill stored patterns or render invisibly.
- **Dead-end recipes:** several were found and fixed by a new recipe reachability check.

### Known limitations

- **Bose-Einstein Condensate machines** are not ported yet. Until then, the Singularity Shielding Casing and the Medial/Central Graviton Flow Modulators use provisional Assembly Line recipes, and the DTPF's Transdimensional Alignment Matrix / Convergence is unavailable.
- **Nano Forge tier 4** is not ported yet.

## [0.5.1] - 2026-09-25

### Corrected JAR
- Fixed production startup crashes in the GTCEu module-tooltip and AE2 crafting-confirmation
  mixins. Both now recognize the Minecraft 1.20.1 runtime method names, and missing injection
  targets cannot stop the game from loading.
- Reduced repeated structure checks while the Nexus Terminal builds the Nexus ME Hypercore.
  The target structure is checked once at the end of the build. The in-world build time still
  needs confirmation with the corrected JAR.
- Re-tested startup in a Prism Launcher instance with GTCEu 7.5.3, AE2 15.4.10 and KubeJS
  `2001.6.5-build.26`. The full validation gate passed with 60/60 GameTests.

### Added
- Ported four GTOCore multiblocks: Generator Array, Fishing Ground, Evaporation Plant and
  Greenhouse, with their structures, recipes, casings and English/Portuguese tooltips. The
  Evaporation Plant also has its titanium auxiliary tower.
- Generator Array supports its eligible GTCEu generators and can send power to the Nexus Flux
  Matrix in wireless mode. Fishing Ground includes its bait, water and circuit based catches.
- Added automated formation, recipe, tooltip and behavior checks for the new machines.

### Changed
- Removed Nexus Flux Matrix Safe Mode. Valid energy withdrawals can drain the network to zero;
  old SafeMode save data is ignored and no longer written.
- Wireless Steam Hatches now declare steam specific abilities only. They no longer fill general
  fluid hatch slots in electric multiblocks.
- Clarified Evaporation Plant hatch placement: one fluid input and one or two energy inputs go in
  the base; fluid outputs go in the tower stages. Fluid hatch tier is unrestricted.

### Fixed
- Prevented a startup crash with KubeJS `2001.6.5-build.26` caused by the GTNA DataGenerator
  mixin targeting a missing method name. The injection is now optional and handles the runtime
  method name used by Minecraft 1.20.1.
- Greenhouse sunlight detection now responds to an opaque roof cover and recovers when it is
  removed.
- Revised the four ported machines' tooltips to remove duplicate descriptions and preserve
  source attribution and relevant mechanics in both supported languages.

### Validation
- Passed the full formatting, compilation, unit test, GameTest server and data generation gate.
  The GameTest suite passed all 60 required tests, including a MAX fluid output hatch in a valid
  Evaporation Plant tower stage.

## [0.5.0] - 2026-09-25

This release expands steam and ore processing, adds multiblock modules and strengthens AE2
autocrafting. It also includes the Structure Terminal improvements, ME Pattern Buffer fixes,
tooltips and automated tests recorded in the continuity ledger.

### Added
- **Electric Blast Furnace module**: a GTNA sub-pattern registered for `gtceu:electric_blast_furnace`
  that adds Parallel / Overclock / Accelerate / Thread hatches to the furnace.
- **KubeJS support for sub-patterns**: the `GTNAServerEvents.subPatterns` server event lets modpack
  creators add module/extension structures to any multiblock (new or existing), unlocking new
  abilities (see `docs/roadmap/sub-patterns.md`).
- **Sub-pattern (module/extension) mechanic** (`ISubPatternMachine` + a `MultiblockControllerMachine`
  mixin): a multiblock can be extended by additional structures attached to the same controller, whose
  parts are merged in to unlock new abilities (e.g. Parallel / Accelerate hatches). Ported in the
  spirit of GTOCore's `addSubPattern`.
- **Liquefaction Furnace** (GTOCore port, LGPLv3): a coil multiblock that melts an item into a fluid,
  with a stainless-steel extension tower as its sub-pattern.
- **Thermal Power Pump** (GTOCore port, LGPLv3): a primitive no-energy multiblock that condenses
  steam into water at a biome-dependent rate (rain +50%; the Nether produces nothing).
- **Brick Kiln** (GTOCore port, LGPLv3): a primitive no-energy multiblock that fires bricks and
  ceramics from compressed clay + coal (parallel 4), closing the ULV era.
- **Integrated Ore Processor** (GTLCore port, LGPLv3): the 6×12×11 stainless/HSSE multiblock that
  collapses the macerate → wash → thermal/sift/centrifuge chain into one recipe per circuit.
- **Advanced Integrated Ore Processor** (GTLCore/TST port, LGPLv3): the 32×12×15 laser-powered,
  effectively unlimited-parallel endgame version.
- **Faithful integrated ore processing recipes**: one recipe per circuit 1..7 for both raw ore and
  stone ore, with the real per-stage byproducts, the material's own washing fluid (distilled water,
  mercury, sodium persulfate, ...) and GTLCore's durations/EUt. The multiplier is configurable
  (`gtna/balance/machines.json` → `integratedOreMultiplier`, default 4 = GTLCore parity).
- **Craft recipes** for the two new multiblocks: Assembler (EV) for the Integrated Ore Processor and
  Assembly Line (UHV) for the Advanced Integrated Ore Processor.

### Changed
- `gtna:ore_processing` now uses GTLCore's IO sizes (2 item in / 9 item out / 1 fluid in).
- **Steam Ore Processing Module**: no longer consumes lubricant; it consumes the washing fluid of the
  matching integrated recipe (circuit 1 needs none; 2/3/4 distilled water; 5/6/7 the ore's fluid).
  Its input filter now only accepts ore/crushed prefixes, not ingots.

### Fixed
- **Steam Ore Processing Module** returned the raw ore unchanged: the recipe lookup passed
  `Ingredient.of(stack)` to GT's recipe DB, which does not expand the item's tags, so tag-based ore
  recipes were never found. It now passes the `ItemStack` (like GT's own `SmartItemFilter`).
- **Addon logo** now shows in every GTNA multiblock UI: a client-only mixin on GTCEu's
  `FancyMachineUIWidget` covers the electric/no-energy/fancy-steam controllers, and the two custom
  310×270 UIs (Nexus ME Hypercore, Nexus Flux Matrix) got an explicit logo.

## [0.4.0] - 2026-09-21

### Added
- **Universal Factory** (GTNA-native port of GTLsupb, LGPLv3): 32 recipe types, cross-recipe
  threads, warmup/overload/batch processing, and the new `universal_factory_casing`.
- **Primitive Stone Furnace** (GTLsupb port): zero-energy multiblock that smelts with effectively
  unlimited threads and parallel.
- **Thread Hatch** wiring: the Industrial Slaughterhouse and the Dimensionally Transcendent Dirt
  Forge are now on the multiple-recipes base and accept the Thread Hatch.
- **Source attribution in tooltips**: ported machines now show `Source: <addon>` (GTO, GTNL, TST,
  GTLsupb, GTOEPP), and `THIRD_PARTY_NOTICES.md` documents the license of every source.

### Changed
- **Accelerate Hatch**: penalty now uses the recipe's pre-overclock tier (GTO parity — a low-tier
  recipe in a high-tier machine is not punished), the amount is player-configurable, and the
  tooltips follow the GTO wording.
- **Overclock Hatch**: parity with GTOCore (`100 / (tier - 6) %`, configurable).
- **Industrial Slaughterhouse** migrated to `WorkableElectricMultipleRecipesMachine`.
- **Dimensionally Transcendent Dirt Forge** migrated to the multiple-recipes base as a zero-energy
  machine (`getMaxParallel()` = 524288, 1-tick duration).
- **Large Steam Solar Boiler** is the single solar boiler; the duplicate Mega Pressure Solar Boiler
  (class, config, balance, lang, docs and recipes) was removed and the Hyper Pressure Reactor recipe
  now uses the large one.
- Configurable amounts for the Accelerate/Overclock/Thread hatches, with GTO-style tooltips.

### Fixed
- **Output Boost** double application (M→M²) on the multiple-recipes base.
- **Pattern buffer** crashes: tier-index guard in `WorkableElectricMultipleRecipesMachine`
  display text, NPE guard in `PatternSlotResolver`, and scaled-input push in
  `ParallelPatternDetails`.
- **Dedicated server** crash: two client-only leaks in common code.
- **Jade** config translation crash for the pattern buffer provider.
- Nine config options that rendered as raw lang keys.
- Zero-energy parallel computation bypassing GT's `ParallelLogic.getMaxByInput`.

### QA
- GameTest harness plus structure/behaviour tests (16 gametests) and 12 unit tests, all gated in CI.
- `runData` determinism check in CI.

## [0.3.2-dev] - 2026-04-25

### Added
- **Nexus ME Hypercore / AE2 Integration**:
  - Added `Crafting CPU Interface` as the AE2 bridge part for the Nexus ME Hypercore multiblock.
  - Added AE2 virtual Crafting CPU cluster support for the Nexus ME Hypercore, including saved CPU state and relog recovery.
  - Added AE2 mixins for Nexus virtual CPU discovery, large CPU storage formatting, large co-processor formatting, and infinite-value display.
  - Added generated assets, lang entries, and item/model coverage for the Crafting CPU Interface and Infinite Cell Component.
  - Added the Nexus ME Hypercore structure file integration based on the GTOCore ME Computer Core style.
- **Primitive Distillation Tower**:
  - Added the primitive steam distillation tower controller with GT-Not-Leisure-inspired structure behavior.
  - Added MV-and-below recipe restriction and 75% steam consumption behavior.
  - Added tooltip text explaining the 6-fluid-output limit and steam efficiency.
- **Dimensionally Transcendent Steam Line**:
  - Added fixed two-thread processing support to the `Dimensionally Transcendent Steam Oven`, allowing two different furnace recipes to run at the same time.
  - Added clearer tooltips for the Dimensionally Transcendent steam machines, including threads, speed, parallelism, and structure notes.
- **Recipes and Progression**:
  - Added missing recipes for coordinate cards, additional pattern buffer tiers, and thread hatches through UHV.
  - Added generated models/assets for the new steam-era machines, casings, and the primitive spacetime distortion device item.
- **Eye of Wood**:
  - Added dedicated Eye of Wood structure data, renderer support, localization, and richer player-facing tooltip text based on the original Twist Space Technology behavior.

### Changed
- **Nexus ME Hypercore / AE2 Integration**:
  - Reworked the Nexus ME Hypercore structure predicates to accept only the required Crafting CPU Interface and Parallel Hatch where appropriate, removing Pattern Buffer acceptance.
  - Changed Nexus ME Hypercore casing/render texture from Magtech casing to GTCEu Nonconducting Casing.
  - Changed Nexus ME Hypercore module counting to use the formed multiblock pattern cache, fixing rotated or larger structure undercounting.
  - Updated Nexus ME Hypercore controller UI to use full labels while abbreviating only large numeric values.
  - Updated AE2 Crafting CPU list formatting so Nexus CPUs use compact storage and co-processor numbers.
  - Updated transcendent mode to expose infinite storage/co-processors to AE2 and render them with the infinity symbol in the AE2 terminal.
- **Primitive Distillation Tower**:
  - Reworked the structure to match the GT-Not-Leisure primitive tower layout: 3x3 steel firebox base, five hollow steel hull layers, and a closed steel hull top layer.
  - Fixed the multiblock preview so the tower renders upright instead of lying horizontally.
  - Restricted steam handling to normal steam input or wireless steam input and removed wireless steam output acceptance from the tower structure.
- **Large Steam Multiblocks**:
  - Fixed multiple controller facings that were turned inward, including Large Steam Lathe, Cutting Machine, Extractor, Forming Press, Hammer, and Ore Washer cases.
  - Fixed inverted or swapped structure blocks in several previews/patterns, including Large Steam Hammer and Large Steam Compressor glass/frame placement.
  - Replaced incorrect Solid Machine Casing requirements with Steam Machine Casing where appropriate.
  - Added or expanded Large Steam tooltips with speed, efficiency, parallel, and structure information.
- **Eye of Wood**:
  - Changed the structure requirement from Solid Machine Casing to Steam Machine Casing.
  - Fixed the controller overlay/render path that caused the controller to show as black/pink.
  - Expanded the tooltip to explain water/lava storage, success chance, 60-second runs, ore outputs, and steam venting on failure.
- **Primitive Man's SpaceTime Distortion Device**:
  - Reduced the item model scale without changing the multiblock render.
  - Switched the item texture to the requested `22.png` source texture.
- **Steam Solar Boilers**:
  - Adjusted the Mega Pressure Solar Boiler preview orientation to match the horizontal solar-boiler style better.
- **Custom Hatches**:
  - Changed Overclock Hatch behavior to modify the machine's overclock curve per 4x EU/t instead of acting as a final duration multiplier.
  - Kept Accelerate Hatch as a final post-overclock recipe duration reduction.
  - Updated Overclock Hatch and Accelerate Hatch tooltips to explain the difference clearly for players.

### Fixed
- Fixed Nexus Terminal startup/opening crashes caused by incompatible glass predicate handling in the Nexus ME Hypercore pattern.
- Fixed AE2 Crafting CPU screen crashes when Nexus Hypercore storage exceeded AE2's default byte unit formatting range.
- Fixed Nexus ME Hypercore controller opening while formed by removing heavy module recalculation from UI creation and display refresh paths.
- Fixed Nexus ME Hypercore T5 matrix module counting so full transcendent structures report `481/481`.
- Fixed Nexus ME Hypercore transcendent state showing finite AE2 CPU values instead of the infinity symbol.
- Fixed Nexus ME Hypercore / Crafting CPU Interface disconnecting after relog by persisting CPU storage/co-processor values and reannouncing the virtual CPU after grid reload.
- Fixed a relog server crash where Nexus ME Hypercore sync tried to read the GTCEu multiblock cache before it had been rebuilt.
- Fixed missing or overly abbreviated Nexus ME Hypercore, Crafting CPU Interface, and Infinite Cell Component language entries.
- Fixed Primitive Distillation Tower preview/pattern registration issues that caused `Pattern formed checking failed: gtna:primitive_distillation_tower` during client startup.
- Fixed several Large Steam structures incorrectly accepting wireless steam output hatches where only normal outputs or steam inputs should be valid.
- Fixed missing or overly simple tooltip coverage for newly added steam multiblocks.
- Fixed GTCEu electric multiblocks using automatic abilities, such as the Electric Blast Furnace, not accepting GTNA Accelerate Hatches and Overclock Hatches.
- Fixed GTCEu standard electric multiblocks applying Overclock Hatch duration reduction even when no real energy overclock was available.

### Tested
- Ran `compileJava`, `runData`, and `jar reobfJar` after the Nexus ME Hypercore, AE2 CPU, lang, and generated asset changes.
- Confirmed the jar contains the Nexus ME Hypercore machine, Crafting CPU Interface part, AE2 Crafting Service mixin, AE2 Crafting CPU Cluster mixin, CPU Selection List mixin, and Tooltips mixin.
- Ran `compileJava`, `runData`, and `runClient` after the latest multiblock and hatch changes.
- Confirmed the client starts without a Primitive Distillation Tower pattern failure after the upright preview fix.
- Ran `compileJava` and `runData` after adding GTNA performance hatches to GTCEu automatic multiblock abilities.
- Ran `compileJava` after correcting Overclock Hatch scaling on GTCEu standard electric multiblocks.

## [0.3.1] - 2026-04-23

### Added
- **Eye of Wood**:
  - Added the `Eye of Wood` multiblock as a wood-and-bronze early proto-singularity machine.
  - Added dynamic water/lava-fed success logic with steam venting on failed rolls.
  - Added processed ore dust output bundles and an in-machine success chance display.
  - Added crafting recipe, config toggle, and runtime localization for the controller.
- **Steam Expansion Follow-up**:
  - Added `Large Steam Circuit Assembler`, `Large Steam Mixer`, `Large Steam Centrifuge`, `Large Steam Thermal Centrifuge`, `Large Steam Bath`, `Large Steam Storage Tank`, `Large Steam Solar Boiler`, `Dimensionally Transcendent Steam Boiler`, and `Dimensionally Transcendent Steam Oven`.

### Changed
- **Steam Controller Coverage**:
  - Expanded machine recipes and language entries so the newer steam multiblocks are fully exposed in-game.

## [0.3.0] - 2026-04-16

### Added
- **Steam Logistics Expansion**:
  - Added `Wireless Steam Input Hatch` and `Wireless Steam Output Hatch` in bronze and steel variants.
  - Added `Huge Steam Input Bus` and `Huge Steam Output Bus` for higher-throughput steam multiblocks.
  - Added `Infinite Steam Input Bus` for creative and testing workflows.
  - Added `Output Boost Steam Output Bus` with tier-based output multiplication.
- **Infinity Covers**:
  - Added `Steam Infinity Cover` for feeding singleblock steam machines without a conventional boiler chain.
  - Added `Electric Infinity Cover` for singleblock electric machine testing and automation setups.
- **Nexus Machine Expansion**:
  - Added `Nexus Assembly Forge` multiblock.
  - Added pattern-aware internal batching and craft pattern hatch aggregation for the Nexus forge UI and processing flow.
  - Added `Nexus Structure Terminal` to support multiblock structure handling.
- **Large Steam Multiblocks**:
  - Added `Large Steam Hammer`.
  - Added `Large Steam Compressor`.
  - Added `Large Steam Extractor`.
  - Added `Large Steam Ore Washer`.
  - Reused reference-inspired multiblock layouts based on the addon structure files already bundled in the project.
  - Hooked controller models to GTCEu overlays to keep the new steam line visually aligned with the rest of the pack.

### Changed
- **Steam Progression**:
  - Expanded the early steam roster with stronger multiblock options aimed at reducing beginner grind while keeping steam-age identity.
  - Added adjustable parallel controls to the new `Large Steam` machines so throughput can be tuned in-machine.
- **Recipe Coverage**:
  - Added crafting and assembler coverage for the new infinity covers.
  - Added machine crafting recipes for the new `Large Steam` controller blocks using the addon's hydraulic and precision steam component progression.
- **Nexus Forge UX**:
  - Improved the `Nexus Assembly Forge` display text to surface craft-pattern hatch count and loaded pattern totals directly on the machine.
- **Config and Gameplay Controls**:
  - Expanded `gtna` config entries with grouped client, gameplay, machine, and Nexus balancing options.
  - Added restriction messaging for Journey mode and `Self Restraint`-gated items to better surface when recipes are intentionally disabled.

## [0.2.0] - 2026-04-01

### Added
- **Nexus Wireless Energy Network**: 
  - Automated player-binding for wireless hatches upon placement.
  - New shift-right-click unbind mechanic using the Nexus Linker.
  - Synchronized energy storage data between the controller UI and the Quantum Terminal.
  - Visual locator for network connections using a custom Tesselator-based rendering system (replacing Jad/Highlight dependency).

### Fixed
- Fixed data-gen failures on the Wireless Recipes by resolving Registry lookups directly from the `GTMachines` array values instead of strings.
- Added strict backpressure in `NexusEnergyNetwork` and output-hatches to prevent infinite internal buffering or voiding in filled networks. 
- Aligned energy capacity calculations to directly respect GTCEu tier formulas.
- Resolved localized plugin crashes in Jade tooltips (`en_us.json`).

### Changed
- Converted all specific hard-coded item ingredients in Wireless hatch crafting to TagPrefix representations (`circuit`, `cableGtHex`, `plate`).
