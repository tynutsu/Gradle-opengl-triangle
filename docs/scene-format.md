# Scene format — `.scene.json`

The scene format (Chapter 02 §2.4), as implemented in Phase 1
(Issue 06). One scene is one file, `<name>.scene.json`, JSON
(the Phase 0 library, Jackson — ADR 0002), UTF-8.

## Header

```json
{
  "format": "engine-scene",
  "formatVersion": 1,
  "name": "Triangle",
  "entities": [ ... ]
}
```

`formatVersion` is mandatory. A file with a missing or newer
version is rejected with an error naming the version found and
the version supported — never silently loaded. A `format` value
other than `"engine-scene"` is rejected; a missing `format` is
accepted.

## Entities

```json
{ "id": 1, "name": "Triangle_A",
  "components": {
    "Transform": { "position": [0, 0, 0], "rotation": [0, 0, 0], "scale": [1, 1, 1] },
    "MeshRenderer": { "mesh": "primitive:triangle", "material": "material:white", "visible": true, "layer": 0 }
  } },
{ "id": 2, "name": "Triangle_B",
  "components": {
    "Transform": { "position": [0.6, 0, 0], "rotation": [0, 0, 0], "scale": [0.5, 0.5, 0.5] },
    "MeshRenderer": { "mesh": "primitive:triangle", "material": "material:white", "visible": true, "layer": 0 },
    "Parent": { "parentId": 1 }
  } }
```

- `id` is an integer, unique in the file; `name` is a non-blank
  string, unique in the file. Duplicate ids or duplicate names
  are load errors. Ids in the file are stable across saves (the
  editor never renumbers); the runtime id is the file id.
- The name lives on the entity, not in `components`: a `Name`
  entry inside `components` is ignored with a WARN.

## Components (Phase 1)

| Component | Fields | Defaults |
|---|---|---|
| `Transform` | `position` [x, y, z] (metres), `rotation` [x, y, z] (Euler angles, degrees, YXZ order), `scale` [x, y, z] | position `[0,0,0]`, rotation `[0,0,0]`, scale `[1,1,1]` |
| `MeshRenderer` | `mesh` (asset id, required), `material` (asset id), `visible` (boolean), `layer` (integer) | material `"material:white"`, visible `true`, layer `0` |
| `Parent` | `parentId` (integer, required) | — |

Rotation is Euler angles in degrees, applied in YXZ order (yaw
around Y, then pitch around X, then roll around Z). Position is
in metres, right-handed, Y-up. A scale of zero on any axis is a
load error (see ADR 0004 for the plan disagreement behind this).

`Parent.parentId` must name an entity in the same file: a
dangling parent is a load error naming the entity, and a parent
cycle is a load error too. A child’s world matrix is its local
`T * R * S` composed with the parent’s world matrix.

## Rules

- **Load is atomic**: the file is parsed fully and validated
  fully, and only then is the scene built. A failure anywhere
  leaves the caller with an exception and no scene — a previous
  scene, if any, is untouched.
- **Unknown component types are preserved** on load and re-saved
  verbatim (forward compatibility), logged at WARN naming the
  component. Unknown fields inside a known component are ignored
  with a WARN, not an error.
- **Unknown top-level fields** are ignored with a WARN. The one
  exception is the optional top-level `"editor"` block, which is
  preserved verbatim for the editor (Phase 3) — the serializer
  never reads it, never drops it.
- **Save is atomic**: it writes to a temporary file in the same
  directory and renames it over the target.
- **Save output is deterministic**: entities sorted by id,
  components sorted by name, numbers at a fixed precision of 6
  decimal places. A save with no changes produces no diff, and
  the shipped scene files are stored in this canonical form —
  hand-edit them, then load and save once if you want the file
  re-canonicalised.

## Shipped scenes

- `assets/scenes/triangle.scene.json` — one triangle at the
  origin, scale 1. The default scene; `./gradlew run` loads it.
- `assets/scenes/three-triangles.scene.json` — triangles at
  (-0.6, 0, 0) scale 1, (0, 0, 0) scale 0.5, (0.6, 0, 0) scale
  2. Load it with `./gradlew run --args="assets/scenes/three-triangles.scene.json"`.
