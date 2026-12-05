# Materials — `.material.json`

The PBR material format (Chapter 03 §3.4), as implemented in
Phase 2A (Issue 08). One material is one file,
`<name>.material.json` under `assets/materials/`, JSON (the
Phase 0 library, Jackson — ADR 0002), UTF-8. The asset id is
the path under `assets/`, e.g.
`materials/steel.material.json`.

## Format

```json
{
  "format": "material",
  "formatVersion": 1,
  "name": "steel",
  "albedo": [0.56, 0.57, 0.58],
  "metallic": 0.9,
  "roughness": 0.35,
  "alpha": 1.0,
  "wetness": 0.0,
  "albedoTexture": "textures/checker.png",
  "emissive": [0.0, 0.0, 0.0],
  "emissiveIntensity": 0.0
}
```

Every field except `format` / `formatVersion` is optional;
missing fields take the defaults below. `formatVersion` must
be 1 when present; a wrong format or version is a load error
for the material file (which the library then treats as a
missing material — see below).

| Field | Meaning | Default |
|---|---|---|
| `name` | The material's name, for the log | `"unnamed"` |
| `albedo` | Base colour, **sRGB** [r, g, b], each 0..1 — the values a colour picker shows. Decoded to linear when the material is parsed, because the lighting maths runs in linear space (§3.7) | `[1, 1, 1]` |
| `metallic` | 0 (dielectric, e.g. plastic) to 1 (metal). A metal has no diffuse reflection; its base reflectivity is the albedo | `0` |
| `roughness` | 0 (mirror) to 1 (matte). Controls the GGX distribution and the geometry term | `0.5` |
| `alpha` | Opacity, 0..1. Below 1 the material is transparent: it draws after the opaque pass, sorted back to front, with blending on and depth writes off | `1` |
| `wetness` | 0 (dry) to 1 (soaked). A wet surface is darker and smoother — the shader lowers the roughness and darkens the albedo as wetness rises (§3.2.3) | `0` |
| `albedoTexture` | Asset id of the albedo texture (a path under `assets/`, e.g. `textures/checker.png`). Absent means untextured: the albedo colour is used on its own | none |
| `emissive` | Emissive colour, **sRGB** [r, g, b] | `[0, 0, 0]` |
| `emissiveIntensity` | Emissive strength; 0 means no emission | `0` |

Out-of-range values (metallic, roughness, alpha or wetness
outside 0..1, or a colour that is not 3 numbers) are a load
error for the material file.

## The model

Metallic-roughness with a Cook-Torrance BRDF: GGX normal
distribution, Schlick-GGX geometry (Smith's method) and
Schlick Fresnel. The diffuse term is Lambertian, scaled by
(1 − metallic); the specular term is the BRDF divided by
`4 · N·V · N·L`. The CPU reference implementation is
`renderEngine.Brdf` and the shader is `pbr.frag` — the two
must agree, and the unit tests check both against the same
hand-computed numbers. `F0` is 0.04 for a dielectric and the
albedo for a metal.

## Built-ins and the missing-material rule

- `material:white` — albedo 1, dielectric, roughness 1, opaque.
  The Phase 1 default; the material a `MeshRenderer` gets when
  the scene file names no material.
- `material:magenta` — the missing-material fallback: magenta,
  fully rough. A magenta surface in the scene means "the material
  id in the scene file does not exist" — the same rule as the
  magenta cube for a missing mesh.

An unknown material id, or a material file that cannot be read
or parsed, is a load-time WARN (once per id, naming the entity)
and the entity renders with the magenta material — never a crash,
never an invisible entity. A material file changed on disk is
re-read by hot reload; a deleted one drops its cached copy, so
the next frame renders magenta instead of a deleted asset.

## Wetness and weather

The `wetness` field lives on the material: a puddle material can
be wet even on a dry day. The weather (Chapter 21) raises it
further at runtime — `PbrRenderer.setWeatherWetness(float)` sets
the weather wetness, and a material's effective wetness is the
greater of its own wetness and the weather's. Rain makes
everything at least as wet as the rain.

## Shipped materials

- `materials/ground.material.json` — brown-grey, rough, slightly wet.
- `materials/steel.material.json` — metallic 0.9, roughness 0.35.
- `materials/red-plastic.material.json` — red, dielectric, roughness 0.3.
- `materials/lantern.material.json` — warm, emissive (intensity 1.5).
- `materials/glass.material.json` — near-white, roughness 0.1, alpha 0.4.
- `materials/checker-ground.material.json` — white, textured with `textures/checker.png`.
- `materials/calib-0.material.json` … `materials/calib-4.material.json` — the calibration row:
  mid-grey albedo, roughness 0.5, metallic 0, 0.25, 0.5, 0.75, 1.
