# Orbital ME Archive

The existing `gtna:me_storage` controller now previews a fixed **85 × 57 × 90**
archive. Its 29,338 permanent cells include the controller and the single ME
access next to it on the dock. The three rings have 24, 32 and 40 independent
2 × 2 × 2 bays. Leave an upgrade position empty or fit one real GTNA storage
core (T1–T5). A crafting core is not a storage core. The empty shell forms but
does not mount usable storage until a core is installed. Extra cores placed
elsewhere do not add capacity.

There is no new controller, block-entity ID or inventory format. The old
octagonal Data Conduit still matches the original 1–128 repeating slices, and
keeps its own window renderer. Its window and footing distinguish it from the
fixed dock. There is no automatic conversion of a machine, its contents, or a
world save. All three existing access hatch variants still provide the same
AE2 mount; byte capacity, the stack of infinite-cell components and the
infinite threshold use the existing rules.

## Art and real machine state

- The dock, casings, 768 optional core positions and aperture are the actual
  GregTech pattern, not a decorative replacement mesh.
- The renderer adds beveled graphite/steel rails, twin optical fibers and
  metallic cassette faces. One status bar reads the real occupied count in
  each individual bay, including partial bays; the actual tier blocks remain
  visible. The client receives bay counts on formation, not by scanning the
  structure every frame.
- Fitting a core animates the last changed bay’s front carriage into its seat.
  A new face never travels through the real core cubes. Of the 96 sockets,
  one uses a narrower plate to clear a structural rib. A filled archive loaded
  from disk does not replay 96 installations.
- An accepted AE2 insert can light a route along the paired fibers when
  online. A simulated insertion, an extraction, or merely connecting the
  grid does not count as a write. The visualization does not partition the
  mount’s contents between bays. The client draws the three circuits in
  cyan, blue and amber; offline, the occupancy bar is dim.

## Reproduce the grid and check the approved scene

The original review bundle contains `revisao-4-render/quadro-raytrace.json`.
Run from the GTNA checkout:

```sh
python3 tools/import_orbital_archive.py /path/to/quadro-raytrace.json --check
```

Without `--check`, the importer regenerates the text aisles and ordered socket
table from that export. It verifies the complete fixed grid, bounds, controller
and dock access, disjoint 2 × 2 × 2 bays, and searches the complete swept box
of each carriage against the occupied voxels with **all 768 cores installed**.
The direction, stroke and width found for each bay are part of the socket
table. The runtime uses the same table for telemetry and mounting. This check
covers the moving carriages, not arbitrary player blocks in the free space,
frame time, material response in an installed shader pack, or an in-game
visual capture.

Server regression cases: `AutoBuildFormationGameTests.meStorageAutoBuildForms`
(empty-build, mixed tiers, disallowed blocks, wrong location, and missing ME
access), `MEStorageStructureGameTests` (legacy positive/negative), and
`textAislePreviewsShowTheWholeStructure` (registered preview). The auto-build
holder is in the heavy GameTest group.
