# Reference hardware

The machines the triangle is verified against. Add a machine here
when it becomes a verification target; do not claim a machine that
has not actually run the suite.

## CI (primary reference)

- GitHub Actions `ubuntu-latest`, Temurin JDK 21, Gradle 9.9.3,
  tests under `xvfb-run -a ./gradlew test` (see
  `.github/workflows/build.yml`). This is the gate: a phase is not
  green until CI is green.

## Local verification for Phase 0 (Issue 05)

- Ubuntu 24.04.5 LTS VM, Temurin JDK 21.0.13.1, Gradle 9.9.3,
  tests under `xvfb-run -a ./gradlew test`. OpenGL via Xvfb
  (software rendering); the visual golden tests pass within the
  documented tolerance on this setup. Note: this VM has no Java
  or Gradle on `PATH` and no X11 client libraries for AWT, so
  local verification used a downloaded JDK/Gradle in `~/tools`
  and the build's `java.awt.headless=true` test setting — see
  `docs/testing.md`.

## Not yet recorded

Tinu's own development machine (the machine the engine will
actually be built on day to day). Add its OS, JDK, GPU/driver
and OpenGL version here when known.
