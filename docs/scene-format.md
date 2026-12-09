# Scene format — `.scene.json`

The scene format (Chapter 02 §2.4), as implemented in Phases 1–2C
(Issues 06, 08–10 and 50). One scene is one file, `<name>.scene.json`, JSON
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

## Components

| Component | Fields | Defaults |
|---|---|---|
| `Transform` | `position` [x, y, z] (metres), `rotation` [x, y, z] (Euler angles, degrees, YXZ order), `scale` [x, y, z] | position `[0,0,0]`, rotation `[0,0,0]`, scale `[1,1,1]` |
| `MeshRenderer` | `mesh` (asset id, required), `material` (asset id), `visible` (boolean), `layer` (integer) | material `"material:white"`, visible `true`, layer `0` |
| `SpriteRenderer` | `texture` (asset id, required), `pixelsPerUnit` (positive number), `billboard`, `visible` (booleans), `layer` (integer) | pixels per unit `100`, fixed orientation, visible `true`, layer `0` |
| `TextRenderer` | `text`, `worldHeight` (positive metres), `colour` (linear RGB), `billboard`, `visible` (booleans), `layer` (integer) | empty text, height `0.25`, colour `[1,1,1]`, fixed orientation, visible `true`, layer `0` |
| `Parent` | `parentId` (integer, required) | — |
| `Camera` | `projection` (`"perspective"` or `"orthographic"`), `fovDegrees` (number), `orthoHalfHeight` (number, metres), `near` (number, metres, > 0), `far` (number, metres), `isMain` (boolean), `mode` (`"first_person"`, `"third_person"`, `"free"`, `"isometric"` or `"top_down"`) | projection `"perspective"`, `fovDegrees` 60, `orthoHalfHeight` 5, `near` 0.1, `far` 100, `isMain` `false`, mode `"first_person"` |
| `Tags` | `tags` (array of non-blank strings, lower-case normalised on load; `"roof"` marks a roof for the cutaway, Chapter 15 §15.6) | no tags |
| `Light` | `type` (`"DIRECTIONAL"`, `"POINT"` or `"SPOT"`, required), `colour` (linear RGB), `intensity`, `range`, `innerConeDegrees`, `outerConeDegrees`, `castShadow`, `shadowMapSize` | colour `[1,1,1]`, intensity 1, range 10, cones 25°/40°, no shadow, map size 1024 |
| `IrradianceProbe` | `influenceRadius` (positive number), `coefficients` (27 finite numbers: nine RGB spherical-harmonic coefficients; omitted until baked) | influence radius 3 metres, unbaked |

Example sprite and Romanian text components:

```json
{
  "SpriteRenderer": {
    "texture": "textures/ui-icon.png",
    "pixelsPerUnit": 64,
    "billboard": true,
    "visible": true,
    "layer": 1
  }
}
```

```json
{
  "TextRenderer": {
    "text": "Școala înțeleaptă",
    "worldHeight": 0.4,
    "colour": [1, 1, 1],
    "billboard": true,
    "visible": true,
    "layer": 1
  }
}
```

Sprites and text render unlit after the material passes. Sprite dimensions
come from the source texture dimensions divided by `pixelsPerUnit`.
Text uses the bundled DejaVu Sans SDF atlas; atlas coverage and rendering
details are in `docs/rendering.md`.

A camera looks down its entity's local −Z axis, right-handed,
Y-up — the same convention as `Transform` rotation. The
projection matrix uses the framebuffer aspect ratio (width /
height), never the window size. The camera's position and
orientation come from its entity's `Transform`; the component
holds only the projection.

- **At most one camera may be main.** Two `isMain: true`
  cameras is a load error naming both. A scene with cameras but
  no main camera renders through the first camera in id order,
  with a WARN. A scene with no camera at all renders through the
  documented default camera — a perspective camera at (0, 1.6, 5)
  looking at the origin, fov 60°, near 0.1, far 100 — with a WARN.
  See `scene.Camera` and `scene.CameraSystem`.
- **`near` must be greater than 0.** A non-positive `near` (or a
  `far` not greater than `near`) is clamped to the default with a
  WARN, never a load error — a scene that fails to load over one
  number is worse than a scene that loads with a warned-about
  default.
- **Orthographic** cameras use `orthoHalfHeight` (half the
  visible height in metres); the visible width is
  `2 * orthoHalfHeight * aspect`. An isometric view is an
  orthographic camera at a fixed angle.
- Light direction comes from the entity's transformed local −Z
  axis; point/spot position comes from its world transform.
  `range` and cone settings affect point/spot lights. Shadow map
  sizes must be powers of two from 64 through 4096. Point lights
  cannot cast shadows in Phase 2.
- A scene may have at most 16 lights, one shadowed directional
  light and four shadowed spot lights. Exceeding any budget is a
  load error.
- A scene may have at most 8 irradiance probes. Each probe entity
  requires a `Transform`; `influenceRadius` controls the smooth
  spatial fade. A probe without `coefficients` is authorable but
  does not affect rendering until baked.
- The `MeshRenderer` mesh ids understood today are the built-in
  primitives — `primitive:triangle`, `primitive:quad`,
  `primitive:cube`, `primitive:plane`, `primitive:sphere`,
  `primitive:cylinder`. An unknown mesh id is a load-time WARN
  and the entity renders as a magenta cube (Chapter 03 §3.3.1),
  never a crash and never silently skipped. The material ids are
  documented in `docs/materials.md`.

Rotation is Euler angles in degrees, applied in YXZ order (yaw
around Y, then pitch around X, then roll around Z). Position is
in metres, right-handed, Y-up. A scale of zero on any axis is a
load error (see ADR 0004 for the plan disagreement behind this).

`Parent.parentId` must name an entity in the same file: a
dangling parent is a load error naming the entity, and a parent
cycle is a load error too. A child’s world matrix is its local
`T * R * S` composed with the parent’s world matrix.

## Scene-level fog

The optional top-level `fog` object configures exponential height
fog. Colours are linear RGB; omitted values use these defaults:

```json
"fog": {
  "density": 0.02,
  "heightFalloff": 0.1,
  "baseHeight": 0,
  "colour": [0.5, 0.6, 0.7]
}
```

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
- `assets/scenes/reference-pbr.scene.json` — the Phase 2B
  reference scene (Chapter 03 §3.8): a checkerboard ground plane,
  five calibration spheres with metallic 0, 0.25, 0.5, 0.75 and 1
  at roughness 0.5, a red plastic cube, a steel cylinder, an
  emissive lantern orb, and a transparent glass pane in front of
  the middle sphere, with a point lantern light and shadowed
  directional sun. The main camera sits at (0, 1.6, 5). Load it
  with `./gradlew run --args="assets/scenes/reference-pbr.scene.json"`.
  It is also the visual test's scene (`ReferenceSceneVisualTest`).
- `assets/scenes/spatial-probes-source.scene.json` — the authoring
  scene for the probe example, with warm/cool emitters and three
  unbaked probe placements.
- `assets/scenes/spatial-probes.scene.json` — the same scene with
  deterministic baked coefficients. Recreate it with
  `.\gradlew.bat bakeIrradiance "-Pscene=assets\scenes\spatial-probes-source.scene.json" "-Poutput=assets\scenes\spatial-probes.scene.json"`
  and view it with
  `.\gradlew.bat run --args="assets\scenes\spatial-probes.scene.json"`.
