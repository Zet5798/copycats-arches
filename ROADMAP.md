# Copycats+ Arches Roadmap

An addon for **Create: Copycats+** (Minecraft 1.21.1 NeoForge) focused on smooth curved arches, layered arch ribs, and rounded companion copycat blocks.

---

## Phase 1 — Horizontal & Vertical Concave Arches + Layers *(Implemented)*

Core curved concave spandrel arches with multi-radius spans (`1x1`, `2x2`, `3x3`, `1x2`, `2x1`), smooth 8-facet curves (4-facet when Copycats+ Enhanced Models is off), Create `StructureTransform` support, waterlogging, Connected Textures, and wrench/layer interactions.

- **`Copycat Arch` (`copycatsarches:copycat_arch`)**
  - Upright/vertical-opening concave arch (`FACING`, `HALF` top/bottom, `ARCH_PART`).
  - Supports `1x1`, `2x2`, `3x3`, `1x2` (tall), and `2x1` (wide) spans with full-curve auto-placement and Catnip ghost preview.
- **`Copycat Arch Layer` (`copycatsarches:copycat_arch_layer`)**
  - Stackable 2px–16px extrusion thickness (`LAYERS 1..8`, `SIDE LEFT/RIGHT`) for recessed arch trims, stepped Gothic archivolts, and thin arch walls.
- **`Copycat Vertical Arch` (`copycatsarches:copycat_vertical_arch`)**
  - Horizontal-plane concave corner curve (`FACING`, `ARCH_PART`) for rounding corners, pillars, bay windows, and circular rooms.
- **`Copycat Vertical Arch Layer` (`copycatsarches:copycat_vertical_arch_layer`)**
  - Stackable 2px–16px vertical thickness (`LAYERS 1..8`, `HALF TOP/BOTTOM`) for rounded slabs, curved steps, curved balconies, and molding.

---

## Phase 2 — Convex Rounded Blocks & Layered Rounds

Outer quarter-cylinder curves (complementary to Phase 1 concave arches) so builders can round outer edges, columns, cylinders, and vaulted ceilings cleanly:

- **`Copycat Round` (`copycat_round`)** — convex quarter-cylinder block (`1x1`, `2x2`, `3x3`, `1x2`, `2x1`), horizontal orientation (`FACING`, `HALF`).
- **`Copycat Round Layer` (`copycat_round_layer`)** — 2px–16px extruded rounded edges & rims.
- **`Copycat Vertical Round` (`copycat_vertical_round`)** — rounded block corners & quarter-cylindrical pillars (`1x1`, `2x2`, `3x3`).
- **`Copycat Vertical Round Layer` (`copycat_vertical_round_layer`)** — rounded horizontal slabs, disks, and stepped cylindrical bases/capitals.

---

## Phase 3 — Open Arch Ribs / Rings

Free-standing curved arch ribs curved on **both** intrados (inner) and extrados (outer) faces, allowing open bridges, flying buttresses, and curved beams without a solid outer wall:

- **`Copycat Arch Rib` (`copycat_arch_rib`)** — open curved ring spanning `1x1`, `2x2`, `3x3`, `1x2`, `2x1` with configurable band thickness (`LAYERS 1..8` radial thickness or `SIDE/CENTER` extrusion).
- **`Copycat Vertical Arch Rib` (`copycat_vertical_arch_rib`)** — open curved horizontal ring for circular tracks, curved balconies, and ring walkways.
- **`Copycat Centered Arch Layer` / `Arch Beam`** — centered thin arch ribs (`X in [8 - layers, 8 + layers]`) for structural bridge trusses and rib vaults.

---

## Phase 4 — Curved Corners, Vaults & Dome Transitions

3D curved corner & multi-axis transition blocks where perpendicular arches or rounds meet:

- **`Copycat Dome Corner` (`copycat_dome_corner`)** — spherical/ellipsoidal outer corner joining two `Copycat Round` / `Copycat Vertical Round` edges.
- **`Copycat Inner Dome Corner` (`copycat_inner_dome_corner`)** — concave groin/dome corner joining two perpendicular `Copycat Arch` or `Copycat Vertical Arch` curves.
- **`Copycat Arch-to-Slope Transition`** — smooth blend segments connecting straight `Copycat Slope` roofs into curved `Copycat Arch` eaves.

---

## Phase 5 — Polish, Compat & Ponder Scenes

- Create **Ponder** interactive scenes demonstrating multi-radius arch placement, layering, and vertical/horizontal combinations.
- Optional **Sable / Valkyrien Skies** physics property JSONs (`physics_block_properties/*.json`) matching Copycats+.
- **EMI / JEI** recipe viewer hints and schematicannon item-requirement integration verification.
- Optional **Multiloader (Fabric)** port once Create Fabric 1.21.1 stabilizes.
