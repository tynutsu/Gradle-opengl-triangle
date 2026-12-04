# ADR 0002 — JSON library: Jackson Databind 2.18.2

Status: accepted (Phase 0, Issue 05).

## Context

The project needs one JSON library for the whole project: the
config files now (`config/engine.json`,
`config/user-settings.json`), and later the scene format
(Chapter 02), key bindings (Chapter 06), settings UI (Chapter 07)
and saves (Chapter 16). Using a different parser per phase would
leave the codebase with two JSON dialects and two sets of quirks.

## Decision

**Jackson Databind 2.18.2** (`com.fasterxml.jackson.core:jackson-databind`),
used through the small `core.JsonConfigLoader` helper today and
directly wherever a later phase needs the tree or databind API.
The version is pinned in `build.gradle`; any upgrade is decided
by ADR, not by drifting the build file.

## Consequences

- Config parsing is a tree read into `Map<String, Object>`; typed
  accessors live in `core.Config`.
- Jackson is a runtime dependency of the application.

## Alternatives rejected

- Gson 2.11.0: smaller and simpler, and a fair choice, but
  Jackson's tree model (`JsonNode`) plus databind fits the
  scene/save formats better — scenes need unknown fields
  preserved verbatim (Chapter 02), which is a tree-model job —
  and Jackson is the more widely used library, so more readers
  already know it.
- `org.json` / hand-rolled parsing: no reason to maintain a
  parser; rejected outright.
- One parser per phase: rejected by the plan; see Context.
