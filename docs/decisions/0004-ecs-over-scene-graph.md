# ADR 0004 — ECS over scene graph, and the Phase 1 scene rules

Status: accepted (Phase 1, Issue 06).

## Context

Chapter 02 of the plan decides the core data model: ECS, with a thin
hierarchy helper, or a scene graph. The core is ECS. Parent/child
relationships are one component (`Parent { long parentEntityId; }`
plus a cached world transform), not the organising principle of the
whole engine. This gives the hierarchy where it is genuinely needed
(a lantern hanging from a post, a sword in a hand) without making
every object pay for tree traversal, and without forcing the
renderer, physics and audio systems to walk a tree to find what
they need.

## Decision

- ECS with the `scene` package: `Entity` (an id, nothing else),
  `Component` (marker; data only), `Scene` (owns ids and names),
  `System` (logic only), `SystemScheduler` (fixed order, dt
  clamped to 0.1 s), `TransformSystem` (world matrices from
  parents, dirty-flagged).
- The scheduler's order is data, not code: a `SystemScheduler`
  builder in `Main` (the plan also allows a list in
  `config/engine.json`; the builder was chosen so no config schema
  change was needed in Phase 1).
- Phase 1 ships the first four components only — `Transform`,
  `Name`, `MeshRenderer`, `Parent`. The rest of the Chapter 02
  catalogue (`Camera`, `Light`, `AudioSource`, …) are reserved
  names, not empty components: an empty component with no system
  is worse than no component, because the editor would display it
  and scene files would contain data nothing reads.
- The name lives on the entity, not as a component entry in the
  file: `Scene` synthesises a `Name` from the entity name, so
  there is exactly one source of truth. Adding a `Name` component
  renames the entity.
- Destroying an entity destroys its descendants with it: a child
  whose parent no longer exists would be a dangling parent, and a
  dangling parent is an invalid state.
- The serializer writes canonical JSON: entities by id, components
  by name, numbers at 6 decimal places. The shipped scene files
  are stored in that canonical form, so a save with no changes
  produces no diff.
- Unknown mesh ids are a WARN and the entity is skipped for that
  frame (Phase 1). The Phase 2 rule — render a magenta cube — is
  not implemented early.

## The zero-scale disagreement (plan §2.3.3 vs §2.6 test 4)

The plan disagrees with itself on a zero scale: §2.3.3 says it is
"rejected on load with a WARN and clamped to 0.0001", while the
Phase 1 test list (§2.6 test 4) says zero scale produces a
`SceneLoadException` naming the problem. This code follows the
test list: a zero scale is a load error. A clamped scale would
silently change what the file says the object is, and a
zero-scale matrix is non-invertible — the load should fail
loudly, not guess. If a future review prefers the clamp, the
change is one line in `SceneSerializer.parseTransform`, plus a
test-list update in the plan.

## The SLF4J substitute-factory race (found while verifying Phase 1)

`Main.applyLogLevel` used to cast the result of
`LoggerFactory.getILoggerFactory()` directly to `LoggerContext`.
SLF4J 2 returns a substitute factory while another thread is
still initialising the logging backend, so the cast threw a
`ClassCastException` before the first log line whenever the test
thread loaded `RenderManager` (and so initialised SLF4J) at the
same moment the app thread loaded `Config`. The app thread died
silently and the SmokeTest only showed a 15 s timeout with no
cause. This was a pre-existing Phase 0 defect on `main` — the
baseline suite failed 23/24 because of it — found here because
Issue 06's acceptance criterion is "all Phase 0 tests still
pass". The fix, in `Main.applyLogLevel`, waits briefly (up to
~2 s) for the real `LoggerContext` instead of casting, and
leaves the level from `logback.xml` in place if it never arrives;
the SmokeTest now also fails fast with the recorded exception
instead of timing out. No behaviour changes when there is no
race: the level is applied exactly as before.

## Consequences

- Later phases add components and systems without touching the
  scene core: a new component is a data class, a new system is
  one `scheduler.add(...)` call.
- The transform system is the only place that writes world
  matrices. Gameplay code reads them; it never computes them.
- Scene files are the source of truth for ids and names; runtime
  ids are the file ids (the plan allows remapping on load, but
  nothing in Phase 1 needs it).

## Alternatives rejected

- A scene graph as the organising principle: rejected — every
  system would walk a tree to find what it needs, and the
  hierarchy would be paid for by objects that never use it.
  Reversal condition (from the plan): if the example game ever
  needs deep skeletal hierarchies as its primary structure,
  revisit — it will not, because animation is a component
  (Chapter 11).
- Remapping entity ids on load: allowed by the plan, not needed
  yet — file ids are kept as runtime ids, which keeps save/load
  byte-identical with no mapping table to maintain.
- Clamping a zero scale instead of rejecting it: rejected, see
  the disagreement note above.
