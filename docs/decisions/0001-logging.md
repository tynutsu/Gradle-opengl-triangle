# ADR 0001 — Logging: SLF4J + Logback

Status: accepted (Phase 0, Issue 05).

## Context

Production code had no logging at all. The plan requires log
levels `ERROR/WARN/INFO/DEBUG/TRACE`, a console pattern
`HH:mm:ss.SSS [thread] LEVEL logger - message`, a file appender
writing `logs/engine.log` (git-ignored) with rotation, startup
logs (Java version, LWJGL version, OpenGL version/vendor/renderer,
window size, shader compile results) and shutdown logs (frames
rendered, elapsed time, resources not freed), so a run can be
reconstructed from the log alone.

## Decision

- API: **SLF4J 2.0.17**, used directly via `LoggerFactory` in
  every class. There is no `core.logging.Log` wrapper: a wrapper
  would add an indirection every reader has to learn, for no
  benefit at this size.
- Backend: **Logback Classic 1.5.18**, configured in
  `src/main/resources/logback.xml` (console + size-and-time
  rolling file appender, `logs/engine.log`, one file per day,
  kept 30 days, 10 MB per file, 200 MB total cap).
- The one place that touches Logback directly is
  `Main.applyLogLevel`, which sets the root logger level from
  `Config.logLevel()` at startup. Every other class uses SLF4J
  only, so the backend can change without touching them.
- Never log a full stack trace at INFO; never swallow an
  exception with an empty catch.

## Consequences

- `logs/` is git-ignored; the log is a local diagnostic, not a
  committed artifact.
- Logback is a runtime dependency of the application, not just
  of tests.

## Alternatives rejected

- `java.util.logging`: zero new dependencies, but weaker
  configuration and rotation, and no MDC-style context for later
  phases. The plan allows it; the tradeoff favours Logback.
- Log4j 2: equally capable, but heavier than this project needs
  and a second logging API to learn. Revisit only if Logback
  cannot do something a later phase needs.
