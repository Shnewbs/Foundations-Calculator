# 26.4.1-0.1.0-rc.7

Release candidate (GitHub prerelease / CurseForge beta), not stable.

## Changed to match the original mod

- Magnetic Flux can be crafted: a Fire Diamond on top, a Redstone Ingot, an Atomic Module and a Redstone Ingot in the middle, and three Stable Stone below. This is the recipe the original left disabled, with an Atomic Module in place of an item from another mod.
- Speed and Energy Upgrades use the original formulas. Each Speed Upgrade cuts 1/17 of the processing time and adds 1/16 to the energy cost; sixteen finish in 8 ticks. Each Energy Upgrade removes 1/16 of the energy cost; sixteen make processing free.
- Hand Cranked Generators need a Crank Handle on top, and using the generator opens its screen. One turn gives 72 FE over 18 ticks instead of 160 at once, and the handle has a 1% chance per turn to break into two sticks.
- Amethyst, Tanzanite, Pear and Diamond leaves no longer decay, and only ripen with at least one side open to the air. Pear leaves ripen 2.5 times slower than before and Diamond leaves about 6 times slower.
- Pears and diamonds can no longer be picked from leaves by hand. Use a Sickle or an Algorithm Assimilator.
- Health and Hunger Modules restore on sneak-use, and a plain use shows the stored points. Used by hand, the Hunger Module also restores saturation. Nutrition Modules only work by themselves while carried.
- A Void Upgrade in an Analysing Chamber discards the two common rewards, and no longer deletes blocked rewards or the circuit.
- Axes use the original damage and attack speed, so they hit more weakly and more slowly.
- The settings `machines.crankEnergyPerUse`, `upgrades.speedBonus` and `upgrades.energyDiscount` are replaced by `generation.crankEnergyPerPulse`, `upgrades.speedTimeReduction`, `upgrades.speedEnergyIncrease` and `upgrades.energyReduction`. Servers that changed the old ones need to set the new ones.

# 26.4.1-0.1.0-rc.6

Release candidate (GitHub prerelease / CurseForge beta), not stable.

## Fixed

- Checking whether a machine can use an item that a pipe offers is now up to 200 times faster. The previous candidate introduced the check, and it could slow down large pipe networks, mostly at Dynamic Calculators.

# 26.4.1-0.1.0-rc.5

Release candidate (GitHub prerelease / CurseForge beta), not stable.

## Fixed

- Calculator Plugs ask for a stable circuit instead of "recipe inputs", and full Calculator Locators no longer claim to be generating.
- Calculator Screens no longer open an empty menu when used.
- Saplings use a flat inventory icon, as in the original, instead of a dark 3D one.
- Pipes and hoppers only insert items a machine can use (recipe ingredients, fuel, food or circuits), as in the original, instead of jamming it with anything.
- Pipes and hoppers no longer push items into Rain Sensors, Scarecrows, Weather Stations, Transmitters and Crank Handles, where they could not be taken out. Hand Cranked Generators and Creative Power Cubes lose an input slot that did nothing. Items already inside drop when the block is broken.
- Broken machines keep their stored energy, greenhouse carbon and assimilator points on the dropped item and get them back when placed, as in the original.

# 26.4.1-0.1.0-rc.4

Release candidate (GitHub prerelease / CurseForge beta), not stable.

## Fixed

- Fix item duplication with the Atomic Terrain Module: it copied double slabs, stacked candles and grown crops whole for the price of one item. It now copies only the direction a block faces.
- Greenhouses, the CO2 Generator, Dynamic Calculator, Module Workstation, Atomic Multiplier, assimilators and Calculator Screens turn to face the way they were placed. Their models always faced north.
- Calculator Screens show their text on the panel instead of floating in front of it.
- Calculator Locators, Calculator Plugs, Rain Sensors and Gas Lanterns look active while they work.
- Held calculators and modules no longer bob in the hand whenever their charge or progress changes.
- Sneak-using a Warp Module on a block that is not stable stone no longer warps you away.
- Warp, ender pearl and grenade modules say why they did nothing, for example a blocked destination or too little energy.
- The upper parts of Conductor Masts, Weather Stations and Transmitters can be picked with the middle mouse button, have a name, and no longer drop the machine in Creative.
- Greenhouses can be built with stairs of any material, including this mod's own.
- This mod's wood counts as wood: its fences connect to vanilla ones, and its planks, stairs, fences, gates and saplings work in recipes and with tools that use the vanilla tags.

## Restored from the original 1.12.2 mod

- Lanterns and Gas Lanterns hang on walls, and Lanterns use their own model instead of the vanilla one.
- Smoke, sparks and portal particles from lit lanterns, working locators, Atomic Multipliers, Fabrication Chambers, transmitters and End Diamond Blocks. The `machineAnimations` client setting turns the machine ones off.
- Optional light beam above working Calculator Locators: set `locatorBeam` in the client config. It is off by default, as in the original.
- Original item names, such as "Circuit 1", "Amethyst Shard" and "Gas Lantern", and the original's Chinese and Russian item and block names.
- JEI and EMI list the Sickle for leaf harvesting.
- Throwing an Ender Pearl through a Flawless Calculator makes a sound.
- Analysed circuits are labelled "A" when stable and "B" otherwise, as in the original.
- Advancement for obtaining a Flawless Calculator.
- Separators, the Reinforced Furnace, Analysing Chamber, nutrition processors and Advanced Power Cube show which sides are set to output. Separators and the furnace light up while they run.
- Rotten Pears work as slime balls in recipes that accept the common slime ball tag.

# 26.4.1-0.1.0-rc.3

Release candidate (GitHub prerelease / CurseForge beta), not stable.

## Fixed

- The Calculator Locator stops causing nausea and blindness from stability 4, and its other random effects and items from stability 6, as in the original.
- Fix behaviour lost to renamed Minecraft methods: installed smelting and nutrition modules work in the background again, connected glass, stone and pipes update when a neighbour changes, and machine energy, progress and lids reach clients. No 26.4.1 build was published with this bug.
- Fix every connected player being kicked when `/reload` adds a recipe that uses a new item tag.
- Fix item duplication or loss when another mod moved items through two faces of one machine in a transaction that was then cancelled.
- Fix Conductor Masts and Weather Stations vanishing while still in view.
- Calculator Screens show storage above 2,147,483,647 FE, and `/foundations power inspect` reports a full receiver as full.
- Greenhouses harvest torchflowers, pitcher plants and sweet berries. They were planted but never collected, which blocked the plot.
- JEI/EMI recipe fill puts extractor ingredients in the feed slot instead of the fuel slot.
- Recipes that name an exact item win over recipes that accept a tag, so stained-glass recipes work again.
- Weather Station dishes point at their mast whichever way the block faces.
- The Mods > Config screen shows readable names, and guide live values keep loading on slow or frozen servers.

## Restored from the original 1.12.2 mod

- Fabrication Chamber: choose the device to build, queue or repeat it, and use circuits from connected Storage Chambers. Automatic mode is unchanged.
- Jump Module: teleports you onto the block you are looking at, up to 500 blocks away in loaded chunks, for 1,000 FE with a 50-tick cooldown. It previously only pushed you upwards. Servers get new `teleportCost`, `teleportCooldown` and `range` settings; the old `cost`, `cooldown` and `velocity` settings are no longer used.
- Dispensers throw grenades, baby grenades, small stone and soil. The server setting that disables grenades also applies here.
- Pear and diamond leaves stop growing at the stage that gives both products, and always give the main one. The Algorithm Assimilator gets the second product from half of its harvests.
- Calculator Screens are thin, have no collision, fall off with their wall and drop the item that places them. Other low or narrow machines have matching outlines.
- Use a circuit or soil on a Calculator Plug to insert it.

# 26.4.1-0.1.0-rc.2

Release candidate (GitHub prerelease / CurseForge beta), not stable.

- Fix the client failing to load when Jade is installed. RC1 for 26.1.2 and 26.3 is affected; release checks now also run the real client with all matching integrations.
- Fix loot conditions ignored since the Minecraft 26.3 loot format change: leaves drop saplings at 5% again and only drop themselves with shears or silk touch; crops only drop produce when mature. The published 26.3 RC1 is affected; 26.1.2 and 1.21.1 are not.
- Add native regressions for all seven affected loot tables and for the operator commands and their suggestions.
- Disable line-ending conversion so the hash-verified sources build from a default Windows clone.
- First Minecraft 26.4.1 build (NeoForge 26.4.1.5-beta or newer, Java 25):
  - Register screens, renderers and item model types through the new client registries.
  - Send menu opening data through the menu provider; declare slot sections for keyboard navigation and narration.
  - Move operator commands to serializable arguments, suggestions and permission checks, which 26.4 requires at server start.
  - Extend the real-client walkthrough to the Field Guide, research, bulk storage, smelting module and portable calculator screens.
  - Matching integrations: JEI 32.5.0.18 (now needs MezzConfig), Jade 26.4.3, AE2 26.4.1-alpha and GuideMe 26.4.3-alpha.

# 0.1.0-rc.1

Release candidate (GitHub prerelease / CurseForge beta), not stable. See docs/RC1_AUDIT.md.

- Preflight player terrain, soil/stone, screen, sickle, leaf and obsidian-key world writes through protection events; recheck callback changes before committing resources.
- Respect disabled nutrition/carrier items and open portable calculations; stop disabled manual cranking.
- Invalidate storage menus when selected module changes.
- Avoid idle smelting data writes, unchanged nutrition component writes and filtered analysis/nutrition recipe lists.
- Stop allocating 16 empty module slots for ordinary calculator energy queries, and register client lid tickers only for chests.
- Consolidate duplicate leaf yields and remove unreachable duplicate energy routing.
- Preserve existing recipes, defaults, chances, timing, output paging and all R6 rendering fixes.
- Add actual runtime cancellation/resource conservation/config/menu/idle-module regressions on all supported targets. Full player-world/multiplayer/long soak acceptance remains open.

# 26.3-0.1.0alpha.R6 — separate native vertex tint and outline requests

- Corrects the R5 model-part rendering regression: the neutral vertex tint is -1 (opaque white), while outline color zero disables outlines. R5 had treated the model-part tint argument as an outline argument, producing black chamber frames.
- Uses each Minecraft version's explicit model-part submission signature. Keeps normal models untinted with NO_OVERLAY and no outline, and forwards genuine item outlines independently.
- Client regressions now assert overlay, neutral vertex tint, normal outline and explicit colored-outline forwarding for chambers and chests.
- Retains the performance pass, translated names and verified wider NeoForge ranges. All three versions remain alpha.

# 26.3-0.1.0alpha.R5 — normal native model outlines

- Fixes forced white model outlines on the 26.x renderer. Normal world models use outline color zero; actual item outline requests are forwarded from Minecraft. This fixes the solid-white reinforced chest found during R4 screenshot review.
- Extends client regression checks to both chamber geometry and chest model submissions, validating NO_OVERLAY and the absence of a forced outline.
- Includes R4's performance pass, translated block-item names and expanded NeoForge compatibility ranges. All three Minecraft binaries stay on the same revision.
- The 26.x platform unit suites now also run the cached arithmetic's varied-input and validation regressions.

# 26.3-0.1.0alpha.R4 — performance, names and native rendering fixes

- Fixes untranslated block-item names in 26.x with the proper block description prefix; adds English item-key aliases for existing stacks and external item-name queries.
- Fixes the 26.x world renderer using overlay zero, which samples the hurt/red overlay; normal models now use Minecraft's NO_OVERLAY value.
- Broadens NeoForge requirements within each Minecraft target: 1.21.1 starts at 21.1.219, 26.1.2 at 26.1.2.100, and 26.3 at 26.3.0.39-beta. Minimum-version native compile/runtime validation gates publication, separately from current-pin validation.
- Reuses exact upgraded energy costs when the actual cost, upgrade count and discount are unchanged. Changes remain live; decimal rounding and long-valued conservation are preserved.
- Removes repeated overflow-bank scans and capacity-key allocations in chamber output processing/export.
- Machine menus avoid calculating energy/capacity for unrelated telemetry fields; bulk menus share one display inventory instead of allocating one per bin.
- Reuses immutable pipe connection shapes, greenhouse growth tables, direction arrays, machine IDs and renderer texture identifiers; avoids repeated lamp-position construction and unchanged energy-display dirty writes.
- Adds native client checks for every registered item name, untinted model submission and overflow paging on both 26.x ports, plus full connection-shape and exact arithmetic regressions.
- Default recipes, probabilities, timings, energy costs, scan intervals, protection gates and progression remain unchanged. This revision remains alpha.

# 26.3-0.1.0alpha.R3 — configurable chamber outputs

- Extraction Chamber and Precision Chamber each support 6–54 output slots through their own `machine.<id>.outputSlots` server setting. Default capacity stays six.
- Expanded outputs scroll by mouse wheel or the scrollbar. Each viewer selects their own row; shift-clicking and automation use the same saved inventory.
- Existing six output slots, batteries and upgrades retain their saved indices. Extra outputs use a separate save key. Lowering capacity leaves previously saved overflow accessible until collected.
- Process recipes accept up to 54 independently rolled results. The 1.21.1 KubeJS schema and CraftTweaker builder accept larger tables; native ports support datapacks. JEI/EMI layouts accommodate the full table.
- Existing 910 authored recipes, probabilities, timings, energy costs and progression are unchanged. Custom sieve/ore recipes are opt-in pack additions.
- Adds native save, capacity, automation, rollback, menu and codec checks plus a real 1.21.1 client walkthrough for both chamber scroll controls.
- Requires matching client/server versions. This is an alpha revision; broader beta acceptance remains pending.

# 0.0.5a.R2 — native bank transfers and continued 26.3 migration

- Removed the standard FE integer ceiling from direct transfers between Calculator storage banks. Live long-valued sender/receiver limits and exact fill-fraction balancing now apply.
- Preserved FE policy and face direction gates; external standard FE receivers retain bounded integer transfers.
- Added runtime regressions for a single 15-billion-FE balanced transfer, disabled FE ports and output-only receiver faces (134-test floor).
- Cumulative: includes all 0.0.5a.R1 and earlier .5/.4/.3 updates.
- Automatic CurseForge publication uses the exact audited GitHub release binary, project 1734096 and the CURSEFORGE_API_TOKEN repository secret. Candidate names select alpha/beta/release.

Playable platform: Minecraft 1.21.1 / NeoForge 21.1.250 / Java 21. The separate 26.3 branch is migrating to shared-journal machine energy capabilities on Java 25; it remains unfinished and no 26.3 binary is included. 26.4 preparation is platform isolation, not verified compatibility. Manual client, copied-world, multiplayer and performance acceptance remain pending.
