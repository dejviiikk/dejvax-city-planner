# Exact block palettes

`config/dejvax-city-planner-palettes.json`, schemaVersion 1:

```json
{
  "schemaVersion": 1,
  "roads": ["dejvax_road_builder:asphalt_dark", "example:custom_road"],
  "sidewalks": ["dejvax_road_builder:sidewalk_tiles"],
  "signs": ["dejvaxroadsigns:stop", "dejvaxroadsigns:custom_sign"]
}
```

The default file is created on first client startup. The tablet can add/remove
an exact registry ID in one category, or reload a manually edited file. An ID
can belong to only one explicit category. IDs follow lowercase namespaced
registry syntax; unknown mod IDs are allowed so a palette can be prepared before
joining the modded server. No wildcard namespace matching or guessed fake blocks.
Limits: 4096 entries per category, 256 characters per ID, 256 KiB config file.
Invalid configuration preserves the last in-memory palette and shows an error.
Each scan captures an immutable palette snapshot; reloading cannot change a
running scan or reclassify saved maps. Use manual classification corrections or
rescan after changing a palette.

Default verified compatibility:

- **Dejvax Road Builder 0.4.1**: exact mod ID/namespace `dejvax_road_builder`.
  Road cells: `asphalt_*`, `white_marking_*`, `yellow_marking_*`, `crosswalk_*`,
  `stop_line_*`, `turn_arrow_*` for `dark`, `standard`, `light`, plus `storm_drain`.
  Walkway cells: `curb`, `sidewalk_tiles`, `traffic_island`, `median_strip`.
  Tool `road_editor` and block `shoulder` are not treated as roads by default.
- **Dejvax Road Signs**: exact mod ID/namespace `dejvaxroadsigns`, 73 catalog sign
  IDs plus `blank_sign` and `custom_sign`. See the exact built-in list in
  `src/main/resources/cityplanner-dejvax-signs.json`. `sign_post`, `galvanized_post`,
  `dark_post`, `concrete_post` and `sign_wrench` are deliberately not signs.
- Existing Saro's Road Signs heuristic remains for compatibility. It is a
  different namespace (`saros_road_signs_mod`), not a substitute for Dejvax signs.

Explicit material palettes are applied before generic building/material guesses.
Unknown chunks remain UNKNOWN with no height. They are never classified as vacant
land merely because they are absent from the client cache.
