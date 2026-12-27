# City Planner → Road Builder JSON, schemaVersion 1

City Planner 0.4.0 exports UTF-8 JSON as a **planning interchange contract**.
It does not invoke Road Builder, place blocks, run commands, authorize demolition,
or claim that Road Builder 0.4.1 already imports this format. An importer is a
separate Road Builder feature. Treat every export as untrusted input and validate
schema, dimensions, coordinates, materials, permissions and current world state.

Files are written to `<gameDir>/dejvax-city-planner/exports/city-planner-<uuid>.json`.
Approving a road variant also stores a permanent local planning record under
`<gameDir>/dejvax-city-planner/approved/<world-and-dimension-hash>/plan-<uuid>.json`.
The tablet's approval history lists these records and can export them again.
Records are separate from surveys; deleting/replacing a survey does not remove
the history. History is scoped to the current world and dimension.

## Road document

```json
{
  "schemaVersion": 1,
  "format": "dejvax-city-planner/road-builder-plan",
  "producerModId": "dejvax_city_planner",
  "producerVersion": "0.4.0-beta",
  "id": "9d1c659a-6b80-40eb-af1d-cfa5e33b83a6",
  "title": "Nejkratší",
  "kind": "road",
  "approvedAt": "2026-12-28T00:00:00Z",
  "planningOnly": true,
  "demolitionAuthorized": false,
  "context": {
    "worldId": "opaque-world-hash:minecraft:overworld",
    "dimension": "minecraft:overworld",
    "surveyCreatedAt": 1798416000000,
    "surveyRevision": 500
  },
  "width": 3,
  "heightReference": "block-top-y",
  "objective": "SHORTEST",
  "route": [
    {"x": -10, "y": 65.0, "z": 20},
    {"x": -9, "y": 65.25, "z": 20},
    {"x": -8, "y": 65.5, "z": 20}
  ],
  "waypoints": [],
  "length": 2.0,
  "maxSlopePercent": 25.0,
  "materialProfile": {"asphalt": "dejvax_road_builder:asphalt_dark"}
}
```

| Field | Contract |
| --- | --- |
| `schemaVersion` | Integer `1`. Reject unsupported major schemas. |
| `format` | Exact discriminator `dejvax-city-planner/road-builder-plan`. |
| `producerModId`, `producerVersion` | Origin metadata, not permission to build. |
| `id` | UUID for the approval record. Re-export keeps the same UUID. |
| `title` | Human-readable label; do not use it as a file path or enum. |
| `kind` | `road` or `reconstruction`. Only `road` has a continuous route. |
| `approvedAt` | UTC ISO-8601 time when the user explicitly approved the planning record. |
| `planningOnly` | Always `true`. |
| `demolitionAuthorized` | Always `false`, including reconstruction. |
| `context.worldId` | Opaque local world/server identity plus dimension, **not** a seed or server address. World paths/addresses are hashed before inclusion. Importers must ask users to map an identity they do not recognize. |
| `context.dimension` | Exact dimension registry ID, e.g. `minecraft:the_nether`. |
| `context.surveyCreatedAt` | Survey capture timestamp, epoch milliseconds. |
| `context.surveyRevision` | Revision in the current planning session. Not a globally stable world version. |
| `width` | Odd total corridor width in blocks, 1–15 for a road. |
| `heightReference` | `block-top-y`: Y is the designed **top surface** of the road. A flat survey with top block at Y=64 exports Y=65.0. |
| `route` | Ordered full polyline including first and last point. X/Z are integer block-column coordinates; Y is finite double. Interpret the centerline at X+0.5/Z+0.5, not a block placement instruction. |
| `waypoints` | Ordered user-selected mandatory points between endpoints, up to 16. Route alternatives pass through all of them. |
| `objective` | `SHORTEST`, `EARTHWORK` or `BUILDINGS`. |
| `length` | Horizontal centerline length in blocks. |
| `maxSlopePercent` | Maximum absolute grade of the designed linear segments, percent. |
| `materialProfile` | Optional object. `asphalt` is an exact block registry ID; it may be absent from the recipient's registry. A profile is a suggestion, not a state string or command. |

Alternative paths are approved/exported separately. Three objectives can produce
the same geometry. For waypoint routes, per-leg impact estimates may count
overlapping corridors more than once; length and maximum grade refer to the full
ordered route. Smooth tangent continuity at a waypoint is not guaranteed.

## Reconstruction document

Uses the common metadata above, `kind: "reconstruction"`, `route: []`, and:

```json
{
  "reason": "Human-readable explanation",
  "width": 1,
  "heightReference": "block-top-y",
  "changes": [
    {
      "x": 12,
      "y": 65.0,
      "z": 18,
      "beforeCategory": "LAND",
      "afterCategory": "SIDEWALK",
      "beforeDirection": 0,
      "afterDirection": 0
    }
  ],
  "limitation": "Conceptual proposal; manually assess feasibility."
}
```

`changes` is an unordered set of proposed surface cells, **not a centerline**.
`width: 1` is the cell footprint; a road importer must not reconstruct a route
by connecting these cells in array order. Category names are the survey enum
names, not Minecraft block IDs. Direction annotation values are 0 unspecified,
1 east, 2 south, 3 west, 4 north. Before values are the survey snapshot, not an
instruction to replace a matching block in the world. The material profile is
not inferred for reconstruction. The original survey remains unchanged.

## Compatibility and importer requirements

- Schema is independent of `.dcp.gz` survey format (v1/v2/v3). No survey migration
  is needed for 0.4.0. City Planner still reads all existing survey versions.
- Unknown optional JSON fields can be ignored; unknown `kind`, schema or format
  must be rejected. Check finite heights, route bounds, cell limits and exact
  material IDs. Recommended maximum file size: 16 MiB.
- Never execute strings from `reason`, `title`, `limitation` or material IDs.
- Never silently map to another world/dimension, generate chunks, replace
  buildings or bypass protections. Require the recipient's own preview,
  permission checks and explicit construction workflow before any world edits.
- Current Road Builder registry checked against local 0.4.1 source:
  `dejvax_road_builder:asphalt_dark`, `asphalt_standard`, `asphalt_light` and
  its markings/curbs. Import support is **prepared, not implemented in Road Builder**.
