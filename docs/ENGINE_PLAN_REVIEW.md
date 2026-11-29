# Engine Plan — Full Critical Review

> This file is the FULL critical review of the engine-plan draft, reproduced verbatim (including §10 story points), with only this header line added. Reviewer: independent critical review (subagent, depth 2). Date: 29 November 2026. Verdict: NO — not publishable as-is. This file is kept whole so the review is not hidden or summarised away.

> **Addendum — 29 November 2026 (status after the second review).** A second independent review (`ENGINE_PLAN_REVIEW_2.md`, 29 November 2026) found that the merged plan did **not** in fact apply this review's Must-Fix items M-1 to M-11 cleanly: 0 of 11 fully applied without residue, 8 partial, M-1 not applied, M-10/M-11 applied in form but contradicted in the body. The Must-fix list from that second review (§11.1) was applied locally on 29 November 2026 to `ENGINE_PLAN.md` and `ACTION_PLAN.md` by editing the original paragraphs (no new corrective subsections were added); `ENGINE_PLAN_REVIEW_2.md` was not edited. The action-plan counts were restated honestly in the same round (Issue 43 is a spike, not a feature: non-spike 434 points, core 288 across 26 issues at that point; grand total 454). **New scope added in the same round at Tinu's request** — none of it was in the draft this review reviewed, and none of it is a review remediation: Chapter 11a (Skeleton / Rigging, Phase 9a), Chapter 12a (NPC / AI, Phase 10a), and §14.11 (voice-dictation generation). Current totals after those additions: 51 issues, 46 non-spike, 523 points, 356-point shippable core across 32 issues, 167-point stretch across 14 issues, 20 spike points, 543 grand total — see `ACTION_PLAN.md` header. **The review body below is the historical record of the draft as reviewed:** its §10 story points (442 / 301), its M-1–M-11 status statements, and its chapter pointers describe the draft at review time, not the current plan. Do not quote them as current figures — the current state is `ENGINE_PLAN.md` front matter and `ACTION_PLAN.md` header.

# REVIEW — Engine Plan Draft (00–24 + action-plan-draft.md)

**Reviewer:** independent critical review (subagent, depth 2)
**Date:** 29 November 2026
**Scope reviewed:** `~/workspace/upgrade/engine-plan/draft/` — all 25 chapter files
`00-overview.md` through `24-appendix.md` plus `action-plan-draft.md`.
**What I actually read:** every chapter file completely, in full, in order 00–24,
then the action plan completely. I did not skim headings only.
Word counts I measured with `wc -w`: chapters total 50,049 words
(25 files, 953–2,974 words each); action plan 5,947 words; grand total 55,996 words.
I did **not** open the GitHub repo, did **not** run a build, did **not** push anything,
did **not** edit any draft chapter. I did run web checks on 29 Nov 2026 for the
most load-bearing external claims (LWJGL, Gradle, LuaJ, JBullet, dyn4j, jolt-jni,
Glasgow sunrise) — results are cited in §3 where they change a verdict.
Where I could not verify something from the draft or the web, I say so; I do not
present a guess as a fact.

---

## 1. Verdict

**NO — not publishable as-is. Publishable after the Must-Fix list in §7.1 is done,
and only as a clearly-labelled aspirational design proposal, not as a verified plan.**

This is a serious, unusually honest draft in places — Chapters 18 (publishing/iOS),
20 (§20.5), 21 (§21.7) and 24 (§24.5) are the best parts of the document, and the
per-chapter grounding notes and "deliberately does NOT do" lists are a genuine
strength. The draft is *not* a hallucination farm: most of its technical core
(PBR, forward renderer, ECS, fixed timestep, OpenAL, GLFW) is sound, and several
claims I expected to be invented turned out to be real (LWJGL 3.4.1, released
3 Feb 2026, and Gradle 9.9.3, released 27 Nov 2026, both verified by web search).

That is not enough to publish, for three structural reasons, any one of which
alone would block publication:

1. **The cross-references are systematically wrong.** The reading guide in
   Chapter 00 (§0.5) describes a different, older outline (Ch. 13 = profiling,
   Ch. 14 = publishing, Ch. 15 = milestones, Ch. 16 = UE5, Ch. 17 = appendix).
   The actual files are 13 = assets, 14 = modelling, 15 = cameras, 16 = save/
   localisation, 17 = profiling, 18 = publishing, 19 = milestones, 20 = UE5,
   24 = appendix. Dozens of in-text "Chapter N" pointers throughout the draft
   point at the wrong chapter (full list in §6). A reader following the plan
   will open the wrong chapter repeatedly. This is a mechanical fix, but it
   must be done by regenerating every cross-reference from the actual file
   list, not by patching the ones I happened to notice.
2. **The ordering is impossible as written.** The editor (Phase 3, Ch. 04) is
   specified as built on the UI system of Phase 7 (Ch. 08); the action plan
   makes this explicit and impossible — Task 06 (editor) *depends on* Task 09
   (video settings / UI widgets) which is ordered *after* it. Animation
   (Task 13) depends on Task 15 (asset pipeline/glTF), which is ordered after
   it. Particles (Task 12) and weather (Task 21) depend on each other. The
   modeller-texture task (Task 18) depends on Task 23 (vegetation) for
   packaging, when packaging is Tasks 26–27. A plan whose dependency graph
   has cycles and backwards edges cannot be followed in order, which is the
   plan's own first rule ("Work in order. Do not start a task whose
   dependencies are not green").
3. **The scope and the "beat UE5" framing over-promise by an order of
   magnitude, and the numbers that would make the promise testable are
   invented.** The milestone table sums to ~93 weekends (~740 focused hours)
   for a forward PBR renderer + editor + SketchUp-like modeller + Lua
   scripting + custom physics + particles + animation + terrain from real
   GIS data + vegetation + weather/daylight + Android GLES port + UE5-parity
   fidelity programme. That is not a 2–4 year spare-time programme; on any
   realistic spare-time cadence with learning, debugging, art, and life
   interruptions it is 4–7 years, and the modeller, terrain, and Android
   items are each a standalone product. Meanwhile the fidelity bar
   (PSNR ≥ 28 dB / SSIM ≥ 0.85 vs a UE5 render, ΔE* ≤ 5, then "beat" at
   PSNR ≥ 32 dB) is presented as a fixed, scientific threshold when it is
   in fact unachievable as stated — because the two renderers do not share
   light units, tone-mapping curves, or exposure, so "identical inputs" is
   false, and because no method is given for producing the UE5 reference
   (no UE5 version, no project, no licence/hosting for it). The honest
   version of this plan keeps the fidelity *method* (reference scene, fixed
   camera, per-sphere comparison) and drops the "beat UE5" headline and the
   pseudo-precise thresholds until the first measurement exists.

Fix those three things — regenerate cross-references, repair the dependency
graph and re-sequence the editor/UI and asset/animation work, and re-scope +
de-fang the fidelity claims — plus the Must-Fix items in §7.1, and this becomes
a publishable, genuinely good plan. Without them, publishing it would damage
trust: a reader who finds the third wrong chapter pointer, or who tries to
follow the task order and hits a cycle, will stop believing the (good) technical
content too.

---

## 2. Top criticisms

### 2.1 The chapter/phase numbering is two different systems pretending to be one, and both are stale in places

There are 25 files, numbered 00–24, but the *phase* numbers run 0–14 plus
ungated chapters, and the two systems diverge after Chapter 09: Ch. 09 = Phase 8,
Ch. 10 = Phase 8B, Ch. 11 = Phase 9, Ch. 12 = Phase 10, Ch. 13 = Phase 11,
Ch. 14 = modelling (no phase number — it is split 14A–14C, which collides
with "Chapter 14"), Ch. 15 = cameras (no phase), Ch. 16 = Phase 12,
Ch. 17 = Phase 13, Ch. 18 = Phase 14, Ch. 19 = milestones, Ch. 20 = fidelity
(gated), Ch. 21–23 = no phase numbers. Inside the text, authors cite
"Chapter 08/09" for particles (actually Ch. 10), "Chapter 09" for animation
(actually Ch. 11), "Chapter 11" for the asset pipeline (actually Ch. 13),
"Chapter 13" for profiling (actually Ch. 17), "Chapter 14" for publishing
(actually Ch. 18), "Chapter 15" for save/localisation (actually Ch. 16) and
for the milestone table (actually Ch. 19), "Chapter 16" for UE5 (actually
Ch. 20) and for profiling (actually Ch. 17), "Chapter 17" for Android
(actually Ch. 18), "Chapter 19" for the UE5 experience (actually Ch. 20),
and "Chapter 20" for weather (actually Ch. 21). Chapter 00's §0.5 reading
guide is wrong in *every* entry from Ch. 13 onward. This looks like the
plan was renumbered (new chapters 14–15 and 21–23 inserted) and the
cross-references were never regenerated. **Fix: one canonical map
(file → chapter → phase → milestone), generated once, and every "Chapter N"
in the text replaced by a lookup against it. Do not hand-patch.**

### 2.2 The editor-before-UI ordering is a real dependency cycle, not a scheduling nuance

Ch. 04 §4.2 states the editor "is built with the UI system from Chapter 08
(which is why Chapter 08 is specified before the editor is finished — in
practice Phases 3 and 7 overlap, and the editor uses the earliest usable UI
widgets, with a note in the code where a widget is a placeholder)". That is
a hand-wave over a hard dependency: you cannot build the outliner, details
panel, content browser, gizmos, and play controls — the entire editor — on
widgets that do not exist yet, and "placeholder" widgets for an editor are
the editor. The action plan exposes the contradiction: Task 06 lists
"the UI widgets from Task 09 as they land" as a dependency, while Task 09
is ordered 10th, after Task 06 (6th). The same pattern repeats: Task 13
(animation) depends on Task 15 (glTF import), ordered after it; Task 12
(particles) depends on Task 21 (weather wind), and Task 21 depends on
Task 12; Task 18 (modeller textures) depends on Task 23 (vegetation) for
packaging that lives in Tasks 26–27; Task 20 (fidelity) depends on "Task 17
(profiler)" when Task 17 is Modelling 14B and the profiler is Task 25.
**Fix: move a minimal UI toolkit (buttons, sliders, text, panels — not the
full Ch. 08 screen system) into Phase 3 as an explicit deliverable, or move
the editor to after Phase 7; and rebuild the action-plan dependency graph
so it is acyclic and topologically sorted, with the task order matching it.**

### 2.3 Scope: ~93 weekends is not 2–4 years, and three of the chapters are each a product

Adding the milestone-table midpoints (M0 1 + M1 2.5 + M2 7 + M3 2.5 + M4 7 +
M5 7 + M6 3.5 + M7 7 + M8 7 + M9 9 + M10 10 + M11 3.5 + M12 8 + M13 5 +
M14 10 + M15 3) gives **~93 weeks ≈ 740 hours at 8 focused hours/week**.
That arithmetic already assumes no week is lost to life, no estimate is
missed, and no phase is reworked after its fidelity/profile measurement
fails — and the plan itself says the first fidelity measurement "will almost
certainly fail". A realistic spare-time multiplier for a learning project
of this kind is 2–3× on elapsed time, i.e. **4–7 years**, and the plan's
own rule 4 in Ch. 19 ("if a milestone takes twice its estimate, split it")
will trigger constantly if the estimates are published as they stand.
Worse, the estimates are not commensurate: the SketchUp-like modeller
(Ch. 14, with inference, push/pull Booleans, groups/components, UV painting)
is a product in its own right; real-map terrain (Ch. 22, GIS reprojection,
SRTM voids, OSM overlays, erosion) is another; the Android GLES port
(Ch. 18, a second rendering backend + lifecycle + touch) is a third.
Each of those has swallowed whole teams. **Fix: publish the milestone
table as relative order + size class (S/M/L/XL), not week counts; move
Ch. 14 (modeller), Ch. 22 (terrain), Ch. 23 (vegetation), and the Android
port to explicitly "stretch / after the game ships" status; and define the
shippable core as M0–M6 + M11 + M13 + Windows packaging only (see §6.3).**

### 2.4 The "match, then beat UE5" bar is not testable as written, and the numbers are false precision

Ch. 20 §20.3 / Ch. 03 §3.6 set: ΔE* ≤ 5 per sphere, colour-checker mean
ΔE* ≤ 4 / max ≤ 8, shadow edge within 2 px, PSNR ≥ 28 dB and SSIM ≥ 0.85,
then "beat" at ΔE* ≤ 3, PSNR ≥ 32 dB, SSIM ≥ 0.90. Four problems:
(a) ΔE* 5 is a *clearly visible* colour difference, not a "match" — a
threshold that loose can pass while looking wrong, and one that tight
(ΔE* ≤ 3) is near the just-noticeable difference for saturated colours;
(b) PSNR/SSIM against a UE5 render conflates tone mapping, exposure,
light units, and anti-aliasing — UE5 uses physical light units (lux/
candela) and its own filmic tone mapper, while this engine uses the
arbitrary "physical-ish" units of Ch. 03 §3.3.1 (`1/(1+d²)` is *not*
inverse-square, see H12) — so "identical inputs" cannot be constructed
without a unit-conversion table the plan never provides;
(c) there is no UE5 reference: no UE5 version, no project file, no
machine, no licence, no statement of who builds/runs UE5 or where the
renders are stored beyond a directory name — the test cannot be run by
anyone reading the plan; (d) F7, the "blind A/B" with *three* reviewers,
has no statistical power and is not a measurement. Ch. 20 §20.1 also
contradicts Ch. 00 §0.3.3/§0.6: the overview says "Unreal-like is the
ambition, not a claim of parity" and "will not chase photorealism", while
Ch. 20 says the *minimum bar* is to "at minimum match UE5 in performance,
visualisation, and all its strengths" and the target is to *exceed* UE5.
Both cannot be the plan's position. **Fix: keep the reference-scene method
and the per-sphere/colour-checker measurements as diagnostic tools, delete
the PSNR/SSIM pass thresholds and the "beat" thresholds until the first
measurement exists, and reconcile §20.1 with §0.3.3 in one sentence.**

### 2.5 The OpenGL version story contradicts itself, and two stated facts about it are wrong

Ch. 00 pins OpenGL **3.2 core**; Ch. 03 moves shaders to `#version 330 core`
(which *requires* OpenGL 3.3 — a 3.2 context cannot compile it); Ch. 10
then treats the target as "3.2 / 3.3" interchangeably. Raising the minimum
to 3.3 is a legitimate decision, but it is never stated as a breaking
change, never justified against the hardware it drops, and never carried
into the publishing chapter's hardware survey. On top of that, Ch. 10 §10.2
says "Instancing requires OpenGL 3.3" — **wrong**: `glDrawArraysInstanced`
is core since **OpenGL 3.1**, so instancing is available on the 3.2 target
and the "non-instanced fallback on a 3.2-only driver" is unnecessary.
Relatedly, Ch. 13/14's per-platform texture compression (BC7 on Windows)
requires `ARB_texture_compression_bptc` (OpenGL 4.2+ or the extension),
which is *not* guaranteed on a 3.3 core context — the plan never checks
extension availability for any compressed format it promises to ship.
**Fix: decide 3.2 vs 3.3 once, in Ch. 00, with the hardware cost stated;
correct the instancing claim; and gate every compressed format on a named
extension check (see H16, H22).**

### 2.6 The two most consequential library choices are the two least verified

LuaJ (Ch. 12) and Jolt-via-JNI (Ch. 09) are the plan's only two
"adopt an external engine" decisions, and both are specified as
"to verify" with no version, no coordinates, and no fallback:
- **LuaJ:** the draft never names a version. Web check (29 Nov 2026):
  LuaJ's latest release is **3.0.2, March 2019, implementing Lua 5.2 only**.
  That means no integer division, no bitwise operators, no `goto`, and a
  seven-year-old codebase whose own build is reported broken on modern
  JDKs/ant. The draft also claims Lua's pedigree as "World of Warcraft,
  Roblox's Luau lineage" — Luau is a fork of Lua 5.1 used by Roblox; it
  has nothing to do with LuaJ. The sandbox design (instruction limit via
  a "debug hook", 1 ms/script budget) is asserted without evidence that
  LuaJ exposes the hook needed to implement it, and the plan never says
  to exclude LuaJ's `luajava` library, which is precisely the
  Java-reflection hole the sandbox claims to close.
- **Jolt:** the draft says "Jolt via a Java binding" / "e.g. Jolt Java
  bindings" without naming the binding. The binding that exists is
  **jolt-jni by Stephen Gold** (`com.github.stephengold:jolt-jni-*`,
  e.g. 8.0.0 for desktop, with separate per-platform native artifacts and
  a SnapLoader-based load step) — a real, maintained, but essentially
  single-maintainer project with 8 differently-named desktop JVM artifacts
  and a 10-step setup. The plan never names it, never gives coordinates,
  and never evaluates the obvious alternative (Libbulletjme, the maintained
  native-Bullet binding — whose own docs now say Bullet upstream
  maintenance ceased in Oct 2025 and long-term projects should move to
  Jolt JNI, which strengthens the Jolt case but should be *argued*, not
  assumed). Meanwhile JBullet is listed as a "candidate" when it has been
  dead since **2010 (Bullet 2.72)** — it should not be a candidate at all.
**Fix: name versions + coordinates + the spike that validates each choice
before it is adopted, or defer the choice to the phase that needs it.**

### 2.7 Grounding is good in form, weak in substance — the (a)/(b)/(c) labels blur exactly where they matter

Every chapter opens with a grounding note, which is commendable and rare.
But the labels are applied inconsistently: Ch. 05 (a) claims "LWJGL 3.4.1
bundles OpenAL bindings (per the verified LWJGL baseline)" — that is a
library-content claim, not a repo fact, and it is not verified in the
draft; Ch. 10 (a) claims the baseline is "3.2 core moving to 3.3" as if
settled, when Ch. 00 says 3.2; Ch. 21 (a) treats "the user requires…"
as verified, which is a *requirement*, not a fact about the repo; and
several chapters put numbers that are actually invented (solar-test
azimuth/elevation ranges, treeline formula, vegetation densities, all
performance budgets) under (b) "design decisions" without marking them
as *unmeasured estimates*, while Ch. 24 §24.5 — the consolidated
"claims to verify" list — omits at least ten items that the chapters
themselves flag (LuaJ version, jolt-jni coordinates, BC7/ASTC extension
support, the instancing version, the Windows timer-resolution claim,
the SketchUp glTF export claim, the 2:1 dimetric angle, the December
sunrise time). A reader cannot tell, from the labels, which numbers were
measured, which were copied from a source, and which were made up as
placeholders. **Fix: add a fourth label — (d) unmeasured estimate /
placeholder number — and use it for every budget, threshold, and
"indicative" value; and complete §24.5 (see §7.1, item M-9).**

### 2.8 Gaps the plan does not see: Android audio, macOS OpenGL, and the renderer's threading/GC model

Three omissions that will each cost a phase if discovered late:
(a) **Android audio:** Ch. 05 builds everything on OpenAL via LWJGL,
and Ch. 18's Android port lists a GLES backend, touch, and lifecycle —
but LWJGL's OpenAL bindings do not run on Android. Android audio needs
OpenSL ES / AAudio / Oboe (or OpenAL Soft built for Android), a second
audio backend the plan never mentions. The "null device fallback" does
not cover "the backend does not exist on this platform".
(b) **macOS:** the CI matrix (Ch. 17) requires macOS green, but Apple
deprecated OpenGL in macOS 10.14 and caps it at 4.1; the plan never
discusses whether a 3.3-core renderer is supportable/testable on modern
macOS runners, or what happens when GitHub's macOS runners drop OpenGL.
(c) **Threading/GC:** nowhere does the plan state the threading model
(render thread vs logic thread vs audio thread — Ch. 05 says "one
dedicated audio thread (or the main thread, if the driver requires it —
decide once)", i.e. undecided), the allocation budget (a Java engine that
allocates per frame will GC-stutter, and no chapter sets an allocation
rule), or the Java module story (JPMS vs classpath, `jlink` module list).
These are architecture decisions that must be taken in Phase 0/1, not
discovered in Phase 13. **Fix: add an Android-audio backend decision to
Ch. 18, a macOS/OpenGL note to Ch. 17, and a threading + allocation
section to Ch. 01.**

---

## 3. Hallucination hunt — invented APIs, libraries, versions, and numbers presented as fact

I count **38 items** below. Severity: **H** = wrong as stated, must be
corrected before publication; **W** = unverified / presented with false
precision, must be labelled "to verify" or removed; **N** = naming/
consistency slip that will mislead an implementer. Web checks are dated
29 Nov 2026; where I checked, I say so. Where I did not check, the item
is marked "not verified by me — the draft gives no source".

- **H1 — Ch. 12 §12.2: "Roblox's Luau lineage" as LuaJ pedigree. WRONG.**
  Luau is Roblox's fork of Lua 5.1; it is not LuaJ and LuaJ is not its
  lineage. World of Warcraft uses Lua (C), not LuaJ. Correction: delete
  the Luau clause; the honest pedigree is "Lua is proven in games
  (WoW, etc.); LuaJ is a pure-Java implementation of Lua 5.2".
- **H2 — Ch. 12 (whole chapter): LuaJ adopted with no version.**
  Web check: latest LuaJ is **3.0.2 (March 2019), Lua 5.2 only**. The
  draft never states this, so a reader will assume a current Lua 5.4.
  Consequences: no `//`, no bitwise operators, no `goto`, and the
  "instruction-limit/debug-hook" sandbox (§12.5, 100,000 instructions)
  is asserted without evidence LuaJ exposes a usable debug hook for it.
  Correction: name `org.luaj:luaj-jse:3.0.2`, state Lua 5.2, and make the
  instruction limit a **spike** (prove the hook exists in LuaJ 3.0.2 or
  drop the claim). Also state explicitly that the `luajava` library is
  excluded from the sandbox, or the "no reflection" claim is false.
- **H3 — Ch. 09 §9.2: JBullet as a "candidate for 3D, with eyes open".**
  Web check: JBullet's last release is **201010 (Bullet 2.72, 2010)**;
  multiple sources call it dead / unmaintained for 10+ years. Listing it
  as a candidate in a 2026 plan is misleading even with a warning.
  Correction: remove JBullet from the candidate table; keep one line in
  the ADR: "JBullet evaluated and rejected — dead since 2010".
- **H4 — Ch. 09 §9.2: "Jolt via JNI (e.g. Jolt Java bindings)" — unnamed.**
  The binding exists and is findable: **jolt-jni, Stephen Gold,
  `com.github.stephengold:jolt-jni-*` (desktop e.g. 8.0.0), separate
  native artifacts per platform, SnapLoader-based loading, 10-step setup,
  Android AARs available**. The draft gives no name, coordinates, or
  version, and never mentions the alternative Libbulletjme (whose docs
  now note Bullet upstream maintenance ceased Oct 2025). Correction:
  name jolt-jni + coordinates + version, and record the Libbulletjme
  comparison in ADR 0008.
- **H5 — Ch. 09 §9.2: "dyn4j (actively maintained, 2024–2026 releases)".**
  Web check: this is *broadly* right — dyn4j **6.0.0 was released
  17 July 2026** (after 5.0.2, Mar 2024) — but the draft never names a
  version. Correction: name `org.dyn4j:dyn4j:6.0.0` (verify at
  implementation) instead of a date range; and note the draft's own
  contradiction — dyn4j is 2D-only, so "Use for 2D" in a 3D engine is a
  non-decision unless a 2D mode is actually planned (it is not, anywhere
  else in the plan).
- **H6 — Ch. 10 §10.2: "Instancing requires OpenGL 3.3". WRONG.**
  `glDrawArraysInstanced` / instanced attributes are core since
  **OpenGL 3.1**. Correction: instancing is available on the 3.2 target;
  delete the "non-instanced fallback on a 3.2-only driver" and the
  "3.3 requirement" for particles/vegetation instancing.
- **H7 — Ch. 03 §3.2.3 / Ch. 10 §10.2: the 3.2 → 3.3 move is never declared.**
  `#version 330 core` requires a 3.3 context; a 3.2 context cannot compile
  it. Ch. 00 says 3.2, Ch. 03 silently moves to 330, Ch. 10 says "3.2/3.3".
  Correction: decide once in Ch. 00 ("minimum is OpenGL 3.3 from Phase 2;
  3.2-only hardware is dropped") with the hardware cost, or stay on
  `#version 150 core` and drop the 330 features that need 3.3.
- **H8 — Ch. 15 §15.4: 2:1 dimetric pitch is 30°. WRONG.**
  A 2:1 tile ratio corresponds to elevation `arctan(1/2) = 26.565°`,
  not 30° (tan 30° ≈ 0.577, i.e. ~1.73:1). Correction: 26.565° for
  2:1, or define the dimetric option by its tile ratio and derive the
  angle in code, with the projection test asserting the ratio, not the
  angle.
- **H9 — Ch. 21 §21.7: "sunrise in Glasgow in December is ~08:30". WRONG.**
  Web check: Glasgow sunrise on **21 Dec 2026 is 08:46** (08:28 on
  4 Dec, 08:48 on 27 Dec). Correction: replace "~08:30" with the value
  from the solar reference table once the algorithm is chosen; do not
  assert a time from memory. The *test shape* (06:00 in December is
  still night) survives; the number does not.
- **H10 — Ch. 21 §21.2: "the Solar Position Algorithm … e.g. ±0.01°".**
  The draft conflates two different things: NOAA's solar calculator and
  NREL's Solar Position Algorithm (SPA). SPA's published accuracy is
  **±0.0027°**, not ±0.01°; NOAA's simpler algorithm is less accurate.
  Correction: pick one algorithm by name, cite its source and its own
  stated accuracy, and do not present "NOAA / SPA" as a single algorithm.
- **H11 — Ch. 20 §20.3 / Ch. 03 §3.4: "ACES filmic, the same curve UE5 uses by default".**
  Not verified by me and not sourced in the draft. UE5's default tone
  mapper is an ACES-*approximating* filmic curve, configurable, and not
  bit-identical to any single published ACES curve; UE5 also applies it
  after a different exposure model (EV-based, physical light units).
  Correction: "an ACES-style filmic curve, *approximating* UE5's default;
  the exact curve and exposure conversion must be recorded when the
  reference is built" — and delete "so the reference comparison is
  meaningful" until that conversion exists.
- **H12 — Ch. 03 §3.3.1: point/spot falloff `1 / (1 + d²)` called "candela-like" / "inverse-square".**
  `1/(1+d²)` is a *shaped* falloff chosen to avoid a singularity; it is
  not inverse-square (`1/d²`) and not physical candela. Correction:
  call it what it is — "a shaped falloff, `1/(1+d²)`, chosen for
  stability; it is not physical inverse-square and cannot be compared
  numerically with UE5's physical lights without conversion".
- **H13 — Ch. 07 §7.5: "on Windows the sleep granularity is ~1 ms without a timer-resolution request". WRONG / backwards.**
  Windows' default timer resolution is **~15.6 ms**; ~1 ms is only
  available after a timer-resolution request (`timeBeginPeriod`), which
  the draft says it will *not* make. Correction: the FPS-cap sleep will
  quantise to ~15.6 ms unless the engine requests a higher resolution
  or uses a spin-wait; rewrite the paragraph with the correct numbers
  and the actual design (sleep + spin-wait, with the spin portion stated).
- **H14 — Ch. 14 §14.7 / Ch. 13 §13.3: "SketchUp → Export → glTF/OBJ/COLLADA".**
  SketchUp (desktop) does not natively export glTF; glTF export needs
  an extension/plug-in. OBJ and COLLADA (DAE) are native exports.
  Correction: "SketchUp → export OBJ or COLLADA natively, or glTF via
  a named extension (verify which one, in the user's SketchUp version)".
  The same correction applies everywhere the plan says "SketchUp exports
  glTF" as if native.
- **H15 — Ch. 14 §14.3/§14.4: Move axis-lock "Up = blue/Z, Left = green/Y, Right = red/X".**
  The engine is Y-up (Ch. 02 §2.3.3); SketchUp is Z-up. Mapping blue to
  Z in a Y-up engine swaps the up axis in the user's head and contradicts
  the gizmo colours in Ch. 04 (X red, Y green, Z blue for *translation*,
  where Y is up). Correction: define the modeller's axis colours in the
  engine's Y-up convention and state the SketchUp difference explicitly.
- **H16 — Ch. 13 §13.6 / Ch. 14 §14.8: BC7 on Windows as a shippable format on a 3.3 target.**
  BC7 needs `ARB_texture_compression_bptc` (OpenGL 4.2+ or the extension);
  it is not core in 3.3 and is not guaranteed on the plan's minimum
  hardware. No compressor tool is named either (astcenc / Compressonator /
  basis — none appears). Correction: gate BC7 on an extension check with
  a BC3 fallback *in the renderer*, and name the build-time compressor
  per format, or drop BC7 until the minimum GL version rises.
- **H17 — Ch. 05 §5.8: "headphone mode enables a simple HRTF hint if the OpenAL implementation supports it".**
  There is no such LWJGL/OpenAL API ("HRTF hint") named anywhere; OpenAL
  Soft HRTF is enabled via `ALC_HRTF_SOFT` / `alcResetDeviceSOFT` with
  specific attributes, not a toggle. Correction: either specify the exact
  OpenAL Soft mechanism and spike it, or delete the feature (it is
  currently a fake feature — the thing Ch. 05 elsewhere refuses to ship).
- **H18 — Ch. 05 §5.4/§5.5: "OpenAL Soft default is higher [than 32 sources]".**
  No number, no source. Correction: state the actual OpenAL Soft default
  (verify against the OpenAL Soft version LWJGL 3.4.1 bundles) or delete
  the parenthetical; the 32-source budget itself is fine as a design
  decision, but it must be labelled as one.
- **H19 — Ch. 03 §3.2.4 / Ch. 13: "DDS/KTX2 in Chapter 11".**
  Two errors: the chapter is wrong (assets are Ch. 13, animation is
  Ch. 11), and LWJGL bundles no KTX2 loader — a KTX2 importer would
  need a new library or a hand-written parser, neither named.
  Correction: fix the reference to Ch. 13 and either name the KTX2
  library or drop KTX2 from the format list.
- **H20 — Ch. 16 §16.3: Romanian plurals "1 lanternă, 2–19 lanterne, with the 0 case distinct".**
  Under CLDR Romanian rules, 0 takes the *few* form (0 lanterne), not a
  distinct form; the plan's `{one, few, other}` schema is right but its
  prose description of 0 is wrong, and no `zero` category exists in the
  schema. Correction: "one: 1; few: 0 and 2–19 (and fractional values per
  CLDR); other: the rest" — and verify against CLDR, not a native
  speaker's intuition alone.
- **H21 — Ch. 11 §11.4: "up to 64 bones per mesh as a uniform array".**
  64 × mat4 = 256 vec4 = 1024 floats. The OpenGL 3.3 minimum
  `GL_MAX_VERTEX_UNIFORM_VECTORS` is 256 vec4 *total* for the vertex
  shader — 64 bones exactly fills it, leaving no room for any other
  vertex uniform. Correction: lower the cap (e.g. 32–48 bones with room
  for other uniforms) or move bone matrices to a uniform buffer / texture
  buffer, and state which.
- **H22 — Ch. 14 §14.8 / Ch. 13 §13.6: ASTC on Android/iOS as if universal.**
  ASTC needs the `KHR_texture_compression_astc_ldr` (GLES) / extension
  support on the device; older Android devices (the plan's own ETC2
  fallback admits this) do not have it, and the "Show compressed
  (Android)" preview toggle assumes an ASTC *decoder/previewer* exists
  in the editor, which is not named. Correction: gate on extension
  checks per device, name the preview mechanism, and keep ETC2 as the
  guaranteed baseline, not the fallback.
- **H23 — Ch. 21 §21.7 table: 06:00 June azimuth "50–60°", elevation "5–10°".**
  Presented as a test expectation, but the chapter itself says these are
  "indicative, to be replaced by the algorithm's own published values".
  At 06:00 on 21 June in Glasgow (sunrise ~04:30) the sun is already
  well up; 5–10° is likely too low. Correction: delete the numeric
  ranges from the chapter; the test must assert *only* against
  `tests/daylight/solar-reference.csv` once it exists. (The chapter does
  say this in prose — but then prints the numbers in a table a reader
  will copy into a test.)
- **H24 — Ch. 22 §22.5: treeline formula `treeline ≈ 2000 − 25 × |latitude − 45|`.**
  Invented, and the chapter admits it ("to be tuned and recorded, not
  asserted as a fact") — but it is printed as a formula in a rule table
  that tests will be written against (§22.7 tests the latitude rule).
  Correction: mark it explicitly as a placeholder with a TODO and a
  named source to replace it (e.g. a published treeline/lapse-rate
  reference), and do not write a test asserting its exact output.
- **H25 — Ch. 23 §23.2: vegetation densities/sizes presented as a rule table.**
  E.g. conifers "200–400/ha", broadleaf "10–20 m", "crops 0.5–2 m".
  No source is given; the chapter's own grounding note says "No species
  claim is presented as botanical fact beyond the logical rules" — but
  the table *is* a set of quantitative botanical claims. Correction:
  label every density/size as an unmeasured placeholder and name the
  regional flora reference that will replace it (Ch. 24 §24.5 item 3
  already lists this — move it from the appendix into the chapter).
- **H26 — Ch. 03 §3.6 / Ch. 20 §20.3: PSNR ≥ 28 dB, SSIM ≥ 0.85 ("match"), PSNR ≥ 32 dB, SSIM ≥ 0.90 ("beat").**
  No source, no pilot measurement, no justification that these numbers
  are attainable across two different renderers, and no statement of
  what they are computed over (whole frame including sky/HUD? linear or
  sRGB? which SSIM implementation?). Correction: delete the thresholds;
  keep PSNR/SSIM as *reported diagnostics* on the first measurement,
  and set thresholds only after that measurement exists.
- **H27 — Ch. 03 §3.6 F1/F3: ΔE* ≤ 5 per sphere, mean ΔE* ≤ 4 / max ≤ 8.**
  Same problem as H26, plus ΔE* 5 is visibly different (see §2.4).
  Correction: report ΔE* as a diagnostic; do not call ≤ 5 a "match".
  Also specify the measurement precisely (mean over which pixels?
  specular highlights excluded? which CIEDE2000 implementation?).
- **H28 — Ch. 17 §17.3 / Ch. 03 §3.3.4 / Ch. 09 §9.8 / Ch. 10 §10.9: performance budgets.**
  ≤ 2 ms render CPU, ≤ 8 ms GPU, ≤ 1.5 ms/100 physics bodies,
  ≤ 0.5 ms/1,000 particles, ≤ 0.1 ms profiler overhead, "10,000 trees +
  100,000 grass blades ≤ 3 ms GPU", "2 km² terrain ≤ 4 ms GPU" — none
  measured, and the "reference hardware" they are measured *on* is
  explicitly "a proposal, not a measured machine" (Ch. 17 §17.3).
  A budget without a machine is not a budget. Correction: label every
  budget "(unmeasured placeholder — re-baseline on the real reference
  machine in Phase 13)" and do not fail CI on them until that machine
  exists.
- **H29 — Ch. 20 §20.4: "editor start < 5 s", "hot reload < 2 s", "shipped game < 200 MB, < 1 GB RAM".**
  Unmeasured targets presented in a table of "measures" alongside
  measured ones. A JVM + LWJGL + asset load starting in < 5 s on the
  (undefined) reference hardware is a hope, not a measure. Correction:
  move to a "targets to measure at M6" list, not a "beat UE5" claim.
- **H30 — Ch. 07 §7.3 / §7.9: preset table + auto-detection.**
  "LOW must hold 60 fps on integrated graphics at 720p", "ULTRA …
  2560×1440, MSAA 8×, shadows 4096", "highest preset under 16.6 ms with
  a one-preset safety margin" — the numbers are starting points (the
  chapter says so) but the *acceptance criterion* (§7.10) requires the
  benchmark to pick "a preset that holds ≥ 50 fps on the reference
  scene on the test hardware", i.e. it turns a guess into a pass/fail
  gate on hardware that does not exist yet. Correction: make §7.10
  "the benchmark runs and picks *a* preset deterministically", and defer
  the fps gate until the reference hardware exists.
- **H31 — Ch. 05 §5.2: "LWJGL 3.4.1 already bundles OpenAL (ALC/AL) bindings" as a verified fact.**
  It is *true* that LWJGL ships an OpenAL binding (lwjgl-openal), but
  the draft cites it as "per the verified LWJGL baseline" when the
  baseline in Ch. 00 never lists which LWJGL *modules* the project uses
  (core? glfw? openal? stb? opengl?). Correction: list the LWJGL modules
  actually on the classpath in Ch. 00 §0.2 (verify from the build file),
  and cite that list — not "the baseline" — wherever a binding is relied on.
- **H32 — Ch. 06 §6.2: "a key pressed and released between two frames is still seen if GLFW's callback recorded it".**
  True in principle, but the draft's hybrid design (callback → queue →
  per-frame drain) is specified without saying what happens to *releases*
  that arrive after the drain, or to a press+release of the *same* key
  within one frame (wasPressed must still be true for exactly one frame,
  or the jump is lost — the test in §6.8 does not cover this case).
  Correction: specify the queue semantics for press+release-in-one-frame
  explicitly, and add that test. (Design gap presented as a solved design.)
- **H33 — Ch. 04 §4.3: "zooming toward the cursor is the behaviour users expect from SketchUp and Unreal alike".**
  SketchUp's zoom *does* zoom toward the cursor; Unreal's editor zoom
  does not do so in the same way (it dollies along the view direction).
  The claim overstates the consensus. Correction: "zoom toward the cursor
  (SketchUp-style); state the choice as a design decision, not as what
  'Unreal does'".
- **H34 — Ch. 02 §2.3.3: rotation order — the text still contains its own draft question.**
  "Rotation is Euler angles in degrees, applied in Z-X-Y order? — **decide
  once, document once, never change it**: this plan fixes **YXZ order**…"
  The stray "Z-X-Y order?" is an editing leftover that contradicts the
  sentence it sits in. Correction: delete the question; state YXZ only.
  (Also note: YXZ with the test in §2.6.1 *is* self-consistent — I checked
  the arithmetic: Ry(90°) maps (1,0,0)→(0,0,−1), so the child world
  (1,0,−1) is correct. Keep the test.)
- **H35 — Ch. 15 §15.6: `Layer.ROOF` cutaway.**
  Ch. 09 §9.3 defines layers 0 Default, 1 Player, 2 Enemy, 3 Trigger,
  4 World, 5 Pickup — there is no ROOF layer. Correction: add ROOF to
  the layer table in Ch. 09 (or define cutaway by a tag/component, not a
  physics layer — a roof is not a collision layer).
- **H36 — Ch. 03 §3.3.3: "a small cubemap rendered once from the gradient sky, convolved to an irradiance map and a prefiltered specular map with a BRDF LUT" in Phase 2.**
  This is a *large* piece of work (cubemap capture, convolution shaders,
  mip-chain prefiltering, split-sum LUT generation) presented as one
  sentence inside a paragraph that also promises baked light probes.
  It is not hallucinated — split-sum IBL is real (Karis 2013, correctly
  attributed) — but its cost is understated by an order of magnitude
  and it is listed as a Phase 2 deliverable alongside everything else in
  Phase 2. Correction: split IBL into its own sub-phase (2B-ii) with its
  own acceptance test, or defer the prefiltered specular map to Phase 13.
- **H37 — Ch. 18 §18.4: "no JVM that Apple allows to ship inside an App Store app in the normal way".**
  Broadly true as a summary, but "in the normal way" hides the actual
  state: GraalVM Native Image / Gluon *do* ship Java-derived iOS apps
  (Gluon is a commercial product for exactly this), and the chapter's own
  table then treats GraalVM as the only Java-preserving path without
  naming Gluon as a product or giving any version. Correction: name
  Gluon (and its substrate) explicitly, with version + cost, or delete
  the "GraalVM / Gluon-style" hedge and say "ahead-of-time compilation
  (vendor to be chosen by spike)".
- **H38 — Ch. 01 §1.2.2 / §1.2.3: Gradle tasks `./gradlew testUnit`, `testIntegration`, `testVisual` and the golden tolerance "max channel difference ≤ 4, at most 0.1% of pixels differing".**
  The tasks do not exist in Gradle by default (they must be defined —
  the chapter says "or `-D` includes", which is not a Gradle mechanism
  as written), and the tolerance numbers are invented without a pilot
  run on the CI runner (driver rounding on xvfb/Mesa vs a real GPU can
  exceed 4/255 on a gradient). Correction: specify the tasks as *new
  tasks to define* with their exact filtering mechanism, and label the
  tolerance as a placeholder to be calibrated on the CI runner in Phase 0.

**Items I checked and found *correct* (so the fix list does not wrongly
"correct" them):** LWJGL 3.4.1 (3 Feb 2026) and Gradle 9.9.3 (27 Nov 2026)
both exist; dyn4j 6.0.0 (17 Jul 2026) exists; Jolt is used by Horizon
Forbidden West; JBullet is dead (2010); SRTM 30 m/90 m and OSM ODbL are
broadly as described; Glasgow is ~55.865° N, −4.258° W (the draft's
55.86/−4.25 is a fair rounding); 16-bit heightmap precision (~6 cm over
4 km) is arithmetically right; `#version 150` = GLSL for OpenGL 3.2 and
`330` for 3.3; transform feedback is core since 3.0; MP3 patents expired
(2017); the isometric angle 35.264° = arcsin(tan 30°) is right.


---

## 4. Per-chapter notes

I read each file in full. Notes below are in file order. "Strong" means keep
as-is; everything else needs a named change (the change is in §7).

### 00 — Overview
Strong in intent; broken in references. §0.2's grounded starting point is the
best paragraph in the draft — *but I did not verify it against the repo*, and
neither, apparently, did the draft's author in this pass: it asserts package
names, test names, golden PNG filenames, and the stale README without a
commit hash or a date. Add both ("verified on `main` at <commit>, <date>").
§0.3.1's goal sentence promises Android + "as close to iOS as Java/LWJGL can
realistically get" while citing "Chapter 14" for the limits — the limits are
in Ch. 18. §0.3.3 says the UE5 definition is "in full in Chapter 16" — it is
in Ch. 20. §0.3.4 says the game "is defined in Chapter 15" — Ch. 15 is
camera modes; the game is defined here and in Ch. 19. §0.3.4 also says the
game is "a small third-person exploration game" while Ch. 15 §15.1 says
"'First play' … means first-person" — third-person vs first-person is
contradicted in the draft's own first pages; decide one default. §0.4's
module map omits `modelling`, `weather`, `terrain`, `vegetation`, `camera`,
`profiling` — the appendix map (Ch. 24 §24.1) has them; the two maps must
be identical. §0.5's reading guide is wrong from Ch. 13 on (see §2.1).
§0.6's non-goal "will not build a full 3D modelling tool" directly
contradicts Ch. 14, which *is* a full 3D modelling tool (just not a Blender
replacement) — reword to "will not replace Blender for organic/sculpted work".

### 01 — Foundations (Phase 0)
The strongest phase in the draft; keep the shape. Problems: (1) §1.2.2's
Gradle tasks (`testUnit` etc.) do not exist by default — see H38;
(2) §1.2.4/§1.2.6 defer *both* the logging and JSON library choices to ADRs
without naming a single version — a Phase 0 that does not pin its two
foundational dependencies is not done; name SLF4J/Logback and Jackson/Gson
versions now, or Phase 0's acceptance criterion 6 ("ADRs 0001–0003") is
unverifiable; (3) §1.3's "a class over ~400 lines is a smell / a method over
~40 lines is a smell" is a style rule presented as architecture — move it
to a style guide, it does not belong in a binding phase chapter;
(4) the day-by-day plan (§1.4) is a 5-day plan for work that includes
rewriting a README, reorganising tests, adding logging, a config system,
a resource tracker, and three ADRs — plausible for a focused week, but
only if the library decisions are already taken; (5) missing entirely:
threading model, allocation/GC rule, JPMS vs classpath, and the LWJGL
module list (see H31, §2.8).

### 02 — Scene & ECS (Phase 1)
Technically the soundest chapter. ECS-over-scene-graph is well argued; the
serialisation rules (atomic load, temp+rename save, deterministic output,
unknown-component preservation) are excellent. Issues: (1) the stray
"Z-X-Y order?" (H34); (2) the component table (§2.3.2) lists `Rigidbody /
Collider` as "Phase 8", `Animator` as "Phase 9", `Script` as "Phase 10" —
those are *phase* numbers, but the chapters are 09, 11, 12; a reader
looking for "Phase 8" in the file list will not find it (files are
numbered by chapter). Use chapter numbers everywhere or phase numbers
everywhere, not both; (3) contradiction on duplicate names: §2.3.2 says
`Name` is unique and duplicates get " (2)", §2.4.1 says duplicate names
are a *load error*, §2.9 says the loader de-duplicates — pick one
(recommend: loader errors, editor de-duplicates on rename, and say so in
one place); (4) "10,000 entities cost ~0" (§2.3.3) is asserted, not
budgeted — it needs the same "unmeasured placeholder" label as §3;
(5) the scene file's `"editor": {...}` sidecar (Ch. 04 §4.3) is not
mentioned here — state whether the serializer preserves it (it must, per
the unknown-field rule) or the game loader will WARN on every editor-saved
scene.

### 03 — Rendering (Phase 2)
The largest and most consequential chapter; it tries to do too much in one
phase (camera + meshes + PBR + textures + lights + shadows + fog + sky +
split-sum IBL + probes + HDR post + bloom + sprites + SDF text). The
fidelity section (§3.6) duplicates Ch. 20 and the two copies already
disagree in emphasis (Ch. 03 says "recorded as the Phase 2 target, with
the explicit note that the first measurement will almost certainly fail";
Ch. 20 turns the same numbers into a pass/fail bar). Issues beyond §3:
(1) the light budget (1 shadowed directional + 4 shadowed point/spot +
16 total) is *enforced* by rendering "the first N lights in scene order"
— silently dropping lights the artist placed is worse than a WARN; make
over-budget a load error in the editor, not a silent runtime cut;
(2) point-light shadows are both budgeted *and* "only if time permits"
(§3.3.2) — decide before Phase 2 starts; (3) "HDR framebuffer
unsupported → fall back to LDR" (§3.10) — RGBA16F renderability is
universal on 3.3 hardware; the fallback is dead code that will never be
tested — delete it or name the hardware it is for; (4) no mention of the
`RenderBackend` interface that Ch. 18 later claims "Chapter 03's renderer
is written against … from the start" — if the GLES backend depends on it,
the interface is a Phase 2 deliverable and must be specified *here*,
not asserted retroactively in Ch. 18; (5) the magenta-cube/magenta-
checkerboard rule is good, but the same chapter also says a missing mesh
is a "load-time WARN" — decide whether the failure is detected at load
or at render, because the test differs.

### 04 — Level Editor (Phase 3)
Good UX specification (gizmos, snapping, undo as commands, play/stop
snapshot) undermined by the UI dependency (§2.2) and by over-claiming:
(1) "press Play … the game camera at the player start (in Phase 3 the
camera is the fixed default; walking arrives with input in Chapter 06)"
— so the Phase 3 "play" is not playable; the worked example (§4.8) and
the acceptance test ("builds a lit room … in < 10 min and plays it")
overstate what Phase 3 delivers; (2) play/stop "restores the scene
byte-identically" is claimed for the *scene JSON* only — scripts' runtime
state, audio state, physics RNG, and particle state are not in the JSON,
so "exactly" is false for any scene with scripts or physics; scope the
claim to "scene file byte-identical"; (3) §4.4's Content Browser
"Reimport (Chapter 13/11)" — the chapters are 13 (assets) and the
reference is meaningless as written; (4) §4.10 says "no material editor
(Chapter 19…)" — there is no material-editor chapter; the material
editor is a *sentence* in Ch. 20 §20.2 with no phase, no owner, and no
task; (5) thumbnails in `assets/.thumbnails/` are generated files inside
the asset tree the watcher scans (Ch. 13) — state that the watcher
ignores them, or every thumbnail write will trigger a re-import loop.

### 05 — Audio (Phase 4)
Solid, honest chapter (the EFX fallback, the null-device fallback, and
the "stereo positional → downmix with WARN" rule are all correct
instincts). Issues: H17 (HRTF), H18 (source count), H31 (which LWJGL
modules); plus (1) §5.3's threading is undecided ("one dedicated audio
thread (or the main thread, if the driver requires it — decide once)")
— this is a Phase 4 *entry* decision, not a footnote; (2) §5.5 reserves
`AudioSource.occlusion` as "a float the physics system will write" —
physics (Ch. 09) never mentions it; either wire it or delete the
reservation; (3) the ducking rule (music → 60%) and the 50 ms fades are
fine, but the "Test sound" button per bus (§5.8) needs a reference clip
that does not exist in the asset list — name it; (4) music "30 MB decoded"
for a 3-minute stereo track at 44.1 kHz is arithmetically ~31.7 MB for
16-bit — correct, keep it.

### 06 — Input (Phase 5)
Precise and testable; the dead-zone maths, the edge semantics, and the
conflict dialog are good. Issues: H32 (press+release in one frame);
(1) the "Left-handed" profile remaps movement to arrow keys but the
chapter admits mouse-handedness is hardware — the profile is then just
a key remap, and should be presented as a *saved remap*, not a
first-class profile; (2) §6.5's calibration ("move each stick in a full
circle over 3 seconds") has no GLFW API behind it for "maximum
deflection" beyond the −1..1 axis range — state what is actually
measured (rest offset, observed max) and what is not; (3) rumble is
both "a one-call API in Phase 5" (§6.9) and "tuned per event later" —
name the call (`rumble(strength, seconds)`) in the API list or delete it;
(4) the chapter never says which GLFW gamepad buttons exist on the
"standard" mapping (A/B/X/Y vs Cross/Circle/…) — the binding JSON uses
`"button": "A"` with no mapping table for PlayStation-style controllers.

### 07 — Video Settings (Phase 6)
Good safety-net design (15-second revert + backup file). Issues: H13
(Windows timer), H30 (preset fps gate), plus (1) the preset table (§7.3)
puts ULTRA at 2560×1440 with MSAA 8× and 4096 shadow maps on the same
"modest hardware" the plan targets — ULTRA as specified will not run at
60 fps on any integrated GPU and probably not on the undefined dedicated
reference machine either; label the table "starting points, to be tuned
against the reference scene" in the table itself, not only in prose;
(2) §7.4 says window position is "persisted on desktop only (on Android
there is no window — Chapter 17)" — Android is Ch. 18; (3) §7.9's
3-second benchmark measures the *menu* scene and then applies a
"one-preset safety margin" — a margin chosen without data; the benchmark
should measure the reference scene, which is the scene the presets are
tuned against (§7.3 says so); (4) "FPS cap 240" on a 60 Hz monitor with
VSync off is listed without saying what it is for — cut it or justify it.

### 08 — UI (Phase 7)
The decision (immediate-mode, in-house, ImGui-style) is argued, but the
*alternative that was not considered* is the serious gap: a Java Dear
ImGui binding (imgui-java, which sits on LWJGL) exists and would give
the project a proven immediate-mode toolkit instead of a from-scratch
one. Building a full widget set + focus model + gamepad navigation +
docking-less windows + text input + clipboard in-house is a multi-month
project on its own; the chapter budgets it as one phase (3–4 weeks in
Ch. 19) with no spike. Issues: (1) §8.3's `Ui.button(String id, String
text)` API sketch returns `boolean` for a click but `toggle`/`slider`
return the *new value* — the two conventions will collide in real code;
pick one (ImGui returns state change; the chapter mixes both);
(2) §8.5's `GameState` enum gains a `CUTSCENE` state only in Ch. 11 —
state here that the enum is extended later, or Ch. 11's addition looks
like a surprise; (3) §8.6's "F12 hides the HUD for one frame" is a
one-frame hide — a screenshot key that hides the HUD for *one frame*
will not survive the screenshot being taken a frame later; it needs to
be a toggle; (4) §8.7's "missing key renders as `!key!`" is debug-only,
but the CI coverage gate (Ch. 16) already fails the build on a missing
translation — the two mechanisms overlap; pick one owner.

### 09 — Physics (Phase 8)
The build-vs-buy evaluation is the right *shape*, but its contents are
stale (H3, H4, H5). The custom-solver design (fixed 60 Hz, semi-implicit
Euler, sweep-and-prune, sequential impulses, Baumgarte, sleeping,
determinism rules) is sound for the shapes listed. Issues: (1) the
"two-stage" decision keeps the custom engine *and* dyn4j *and* Jolt —
three solvers behind one interface, for a game that needs a capsule
controller and some boxes. That is three physics engines for one game.
Recommend: custom solver only, with Jolt as a *gated spike* (see §6.3);
delete dyn4j unless a 2D mode is actually planned; (2) §9.5 treats a
capsule as "a swept sphere" — capsule–capsule and capsule–box
narrowphase are not specified at all; (3) the determinism test (hash
positions over 10 s) is good, but the chapter never says whether
determinism is required *across machines* (different CPUs/JVMs) or only
across runs on one machine — Java float arithmetic is deterministic
since strictfp became the default, but the chapter should state the
scope; (4) §9.6's coyote time (0.1 s), step-up (0.3 m), slope limit
(45°) are good named values, but the "walk the level" integration test
(penetration > 1 cm fails) will be flaky on a capsule sliding along a
wall corner unless the tolerance is per-axis — flag as a test-design risk.

### 10 — Particles (Phase 8B)
The best-grounded technical chapter on constraints: it correctly states
compute shaders need OpenGL 4.3 and are therefore unavailable, and
correctly identifies transform feedback as the 3.3-era GPU path. Issues:
H6 (instancing), plus (1) the chapter is titled "Phase 8B, alongside
Physics" but the milestone table puts particles in M7 with physics and
the action plan puts them in Task 12 *after* physics — "alongside" is
not a schedule; (2) §10.6's PHYSICS_WORLD collision mode ("one query
per particle per frame") will blow the §10.9 budget for any effect that
opts in — the budget and the feature contradict each other; cap the
mode to a named particle count or delete it; (3) the LOD bands
(FULL < 15 m, REDUCED 15–40 m, OFF > 40 m) are arbitrary and will make
a lantern flame vanish at 41 m in a hall the player can see across —
the defaults need to be per-effect and the chapter should say so in the
table, not only in prose; (4) "radix sort" for 10,000 particles is
specified without saying what the key is (distance quantised to what?) —
a detail the implementer needs.

### 11 — Animation (Phase 9)
Sound scope (clips, 1D blend trees, timelines; no IK/retargeting/motion
matching). Issues: H21 (64 bones), plus (1) §11.4's "two-bone leg IK …
gated on the terrain chapter" is a stretch goal that depends on terrain
(Ch. 22) landing *after* animation — the dependency is backwards and
the IK should be cut, not gated; (2) the placeholder walk cycle
("procedurally generated … sine-based … labelled `placeholder`") is a
good idea, but the chapter never says who replaces it or when — add a
task ("replace placeholder walk cycle with imported glTF cycle") to the
action plan, or the placeholder ships; (3) §11.2's property-path list is
"fixed, documented" but the list itself is never given in full — the
chapter gives examples only; the list is the API and must be enumerated;
(4) timeline scrub determinism (§11.8) is tested, but the chapter never
says timelines are deterministic *with scripts attached* — a timeline
that fires a Lua event on scrub will double-fire; state the rule.

### 12 — Scripting (Phase 10)
See H1/H2 — the chapter's central choice is the least verified in the
plan. Beyond that: (1) the Script API table (§12.3) is genuinely good
(small, versioned, validated, "did you mean" hints), but `Game` is a
*game-specific* namespace (`lanternsCollected`, `collectLantern`) in an
*engine* API — it bakes *Lantern Hall* into the engine. Rename to a
game-script layer, or generalise (`Game.setFlag` / `Game.getFlag`) and
keep lantern counting in `game.lua`; (2) §12.5's budgets (1 ms/script,
5 ms total, 1,000-key `self` cap, 100,000 instructions) are all invented
numbers with no measurement — label them placeholders; (3) hot reload
"preserves plain data fields" (§12.4) but the example (`self.collected`)
is a boolean — state what happens to tables/functions/coroutines, or
the preservation promise will break on the first real script; (4) the
chapter promises a "scripting guide with one example per API function"
(§12.8) but no task owns the guide — add it to Task 14.

### 13 — Assets (Phase 11)
Clear and necessary; the asset-database-as-cache (deletable, rebuildable)
and rename-rewrites-references rules are right. Issues: (1) §13.3's
mesh validation ("missing normals → computed with a WARN; missing UVs
→ zero UVs") will produce a lit-but-black / stretched-texture mesh
that *looks* like a bug — zero UVs should be a named error for a mesh
that has a textured material, not a WARN; (2) §13.6 says texture
compression is "per platform at build time (Chapter 17)" — the chapter
is 18, and the compression step is actually specified in Ch. 14 §14.8,
so the pipeline is described in three places that disagree on who owns
it; pick one owner (recommend Ch. 13, with Ch. 14 referencing it);
(3) the `.assetdb.json` is a single file the editor and the game both
rewrite — state the locking/merge rule for two processes (editor + game)
or for a crash mid-write; (4) FBX: "convert in Blender" is honest, but
the "exact Blender export settings" the chapter promises are never
given anywhere — add them to the chapter or delete the promise.

### 14 — Modelling (SketchUp-like)
The most ambitious chapter relative to its estimate, and the one where
the plan is most likely to fail silently: push/pull that "cuts a hole"
is a Boolean operation, and the chapter never names a B-rep kernel,
a CSG library, or an algorithm for it — it describes the *gesture*
(drag a face) as if the geometry follows. Inference, groups/components,
per-face materials, and UV painting are each specified well as UX, but
the geometry engine underneath them is not specified at all. Issues:
H14 (SketchUp glTF), H15 (axis colours), H16/H22 (compression),
plus (1) the house test (§14.9) is the right acceptance test, but it is
"run on every modeller sub-phase" with no owner and no recorded baseline
— add it to the release checklist (Ch. 17) or it will not happen;
(2) §14.6's "Orient Faces" command and back-face tint assume the
modeller can detect a solid's outward direction — for an open surface
(a single wall) there is no outward; state the rule for open geometry;
(3) §14.8's "direct-to-bundle" contract (texture + material + assetdb
entry in one save) is excellent and should be copied as the pattern for
every other pipeline; (4) the chapter never addresses *performance* of
the modeller itself (a house with 10,000 faces, inference evaluated per
mouse move) — add a budget.

### 15 — Camera Modes
The strongest "contract" chapter after Ch. 02: first-person and isometric
are each specified precisely, and the "same level, both modes, both
winnable" acceptance test is the right bar. Issues: H8 (2:1 angle), H35
(ROOF layer), plus (1) §15.4's click-to-move promises "A* on a grid in a
later phase" with "simple straight-line + wall-slide" now — straight-line
+ wall-slide will get the player stuck behind the hall's furniture on
the first playthrough; either scope isometric movement to "click an
interactable" only, or put grid A* in this phase; (2) §15.3's viewmodel
("hands holding a lantern … a later phase") is mentioned and then never
appears in any milestone or task — delete it or add a task; (3) the
transition (0.8 s, ease-in-out) is specified, but the chapter never says
what happens to *input* during the transition (can the player move
mid-blend?) — state it; (4) §15.8's scene has *two* camera entities with
`isMain` on one and `isMain=false` on the other, but Ch. 03 §3.2.1 says
"exactly one camera may have `isMain = true`" and says nothing about
how many `isMain=false` cameras may exist or how the director chooses
between them — clarify.

### 16 — Save / Localisation / Accessibility (Phase 12)
Careful and humane; the save-safety rules (atomic write, one `.bak`,
corrupt → backup → new game) and the "never lose both copies" bar are
right. Issues: H20 (Romanian plurals), plus (1) §16.2 says the save
stores "the random seed state for deterministic systems" — no chapter
defines a seed-state serialisation format for physics/particles/scripts;
either define it (in Ch. 09) or delete the claim; (2) §16.3's CI gate
("fails the build if coverage drops below 100%") will fail the build
every time a developer adds an English string before its Romanian
translation exists — that is the *normal* order of work; make the gate
"fails on release branches / milestone tags", not on every push;
(3) §16.5's colour-blind modes are specified as "filters on the HUD
lantern icons and on the shadow's colour" — a post-process colour filter
and a per-icon recolour are two different implementations; pick one;
(4) "honours the OS reduced-motion setting where the OS exposes it (to
verify per platform)" — Ch. 24 lists this as to-verify, but no chapter
owns the check; assign it to this phase.

### 17 — Profiling / Testing (Phase 13)
Right discipline, wrong position: the chapter *says* profiling "applies
from Phase 0 onward" but is *scheduled* as Phase 13, after the renderer,
physics, particles, and animation have already been built — and its own
budgets are the numbers those phases were supposed to be measured
against. Issues: H28 (unmeasured budgets), plus (1) §17.4's performance
job ("600 frames headlessly … 10% tolerance for runner variance") will
be flaky on shared GitHub runners, where a neighbour's load can exceed
10% — the chapter's own quarantine policy will then quarantine the
performance test, which defeats it; state the runner (dedicated /
self-hosted) or widen the tolerance and trend instead of gating;
(2) §17.2's "profiler overhead < 0.1 ms" and "numbers match an external
measurement within 10%" are both unmeasured; (3) the chapter never
defines the *reference hardware* it depends on — §17.3 admits it is "a
proposal, not a measured machine" — so every budget in the plan is
ungrounded until someone buys/names the machine. Name the machine(s) now,
even if it is "the developer's current laptop, model X", and record it.

### 18 — Publishing (Phase 14)
The most honest chapter in the draft, and the one that most justifies
publishing the plan at all. The iOS section (§18.4) and the Android
"porting project, not a Gradle flag" framing are correct and should be
protected from softening in any summary. Issues: H37 (Gluon), plus
(1) the Android audio gap (§2.8a) — OpenAL via LWJGL does not run on
Android, and the chapter never mentions it; (2) §18.3's GLES backend
depends on a `RenderBackend` interface that Ch. 03 never specifies —
add it to Ch. 03 as a Phase 2 deliverable (see Ch. 03 note 4);
(3) §18.2's "`jpackage` — to verify the exact flags" is fine, but the
chapter also promises an MSI *and* a ZIP *and* a Start Menu shortcut
*and* an uninstaller — pick the ZIP as the Phase 14 deliverable and
defer the MSI to the first public release; (4) §18.5's "a package built
from failing tests is not shipped" is right, but the packaging tasks
(Task 26/27) list Task 25 (profiling/CI) as a dependency while Task 25
itself depends on "all tasks 01–24" — that makes packaging depend on
itself through the chain; fix the dependency graph (§6.2).

### 19 — Milestones
The table is the plan's best navigational aid and its weakest arithmetic
(see §2.3). Issues: (1) M12 ("Fidelity: match UE5, then beat it") is
"ongoing, 8+ weeks" and is placed *after* M11 but *before* M13/M14 —
fidelity work that is "ongoing from M2" (Task 20) cannot also be a
single milestone at M12; make it a *gated review* at M12, not a block
of work; (2) M10 bundles cameras + weather + terrain + vegetation
(8–12 weeks) — four chapters, three of them stretch goals, in one
milestone; split it; (3) the "What good looks like" column is excellent
and should be kept verbatim — it is the only place the plan says what
a stranger can *run* at each step; (4) rule 3 ("re-estimate at the start
of every milestone, in writing") is the most important rule in the
chapter and has no artefact — name the artefact (`docs/estimates.md`,
one entry per milestone) and the action-plan task that owns it.

### 20 — UE5 Fidelity
See §2.4 and H11/H26/H27. Beyond the numbers: (1) §20.2 promises a
"node-based material editor" and §20.5 rates it "Realistic — after
Chapter 03", but no chapter, phase, milestone, or task owns the material
editor — it is vapourware inside an otherwise careful chapter; either
add it as a task (after Ch. 03, before M9) or delete it from §20.2;
(2) §20.5's Nanite/Lumen rows are exemplary — keep them exactly;
(3) §20.4's "read the renderer in an afternoon" / "explains the render
loop in under a day" test is charming but unmeasurable as a *beat-UE5*
claim; move it to a contributor-onboarding check, not a competitive claim;
(4) the chapter never says *who* runs UE5, on what machine, under what
licence — an individual developer needs a UE5 install, a project, and
hours of setup to produce one reference render; cost that work in the
milestone table or the fidelity test will never be run.

### 21 — Weather & Daylight
Honest about its own limits (§21.7's "indicative, to be replaced" and
the lunar "plausibly placed, not survey-accurate"). Issues: H9/H10/H23,
plus (1) the chapter requires a solar algorithm, a black-body conversion,
a lunar model, a cloud layer, *and* a weather state machine, but never
names any of them — every named algorithm in this chapter is "to verify"
and none is chosen; pick the SPA (NREL) by name now, or the chapter is
a requirements list, not a design; (2) §21.5's wet-surface roughness
modulation is a per-material `wetness` uniform — Ch. 03's `Material`
has no `wetness` field; add it to the material format in Ch. 03 or
delete the feature; (3) the "volumetric-ish" cloud layer is "to verify
against the 3.3 capability set" — raymarched clouds in a 3.3 forward
renderer are a research project; cut the raymarched option and keep the
billboard/scrolling-noise layer only; (4) the 24-hour dial + date picker
+ lat/lon editor panel (§21.6) is specified, but the panel's *persistence*
(where the chosen date/lat/lon are stored — scene file? settings?) is
not stated.

### 22 — Terrain
Careful on licensing (the "check before downloading" rule and the
attribution-in-the-shipped-game rule are correct and important). Issues:
H24 (treeline formula), plus (1) the chapter promises a "transverse-
Mercator or simple equirectangular projection … with the error documented
for areas larger than ~10 km" — no projection library is named (Ch. 24
lists "the coordinate-projection library (name/version)" as to-verify)
and the error budget is never given; name the library or write the
projection as a Phase task with a spike; (2) §22.3's "16-bit PNG or raw
float file" is two formats — pick one; (3) the "cached test SRTM tile in
the repo" (§22.7) needs a licence statement *in the repo* for that tile,
or the repo itself violates the chapter's own licence rule; (4) OSM roads
"imported as splines (flattened onto the terrain)" is a sentence that
hides a road-generation system; scope it to "roads as flat textured
strips" or cut it to a later phase.

### 23 — Vegetation
The rule-based approach is right; the numbers are not (H25). Issues:
(1) the 8-angle billboard (§23.4) is specified as "rendered once at
import (from the 3D model, from 8 angles)" — that requires an offline
renderer in the importer, which is a feature, not a sentence; either
specify it (render target, resolution, lighting) or use single-angle
billboards with the pop accepted and documented; (2) §23.5's budget
("10,000 trees + 100,000 grass blades ≤ 3 ms GPU") is H28 — unmeasured;
(3) grass "FULL < 20 m with a 5 m cross-fade" will visibly pop at the
edge of every meadow the player walks through; the chapter calls the pop
"a named visual test" but gives no acceptance criterion for it — state
one ("no visible pop at walking speed, judged by a human, on the
reference hardware") or accept the pop; (4) the chapter depends on
Ch. 21 (wind) and Ch. 22 (terrain/biomes) but is scheduled in the same
M10 bundle as both — see §6.2.

### 24 — Appendix
The glossary, risks register, and non-goals are good; §24.5 is the most
valuable list in the draft — and it is incomplete. Missing from §24.5:
LuaJ version + debug-hook support (H2), jolt-jni name/coordinates (H4),
the instancing OpenGL version (H6), BC7/ASTC extension support (H16/H22),
the Windows timer-resolution claim (H13), SketchUp glTF export (H14),
the 2:1 dimetric angle (H8), the December sunrise time (H9), the
December/June solar-test numbers (H23), the treeline formula source (H24),
the vegetation density sources (H25), the reference-hardware definition
(H28), the UE5 tone-mapping curve identity (H11), and the Android audio
backend (§2.8a). Also: §24.4's non-goals list says "a full 3D modelling
tool to replace Blender" while Ch. 14 builds a modeller — reconcile with
Ch. 00 §0.6 (see Ch. 00 note). The architecture diagram (§24.1) is the
only complete module map in the draft — make it the *single source of
truth* and delete the (different, shorter) map in Ch. 00 §0.4, replacing
it with a pointer.

### Action plan (28 tasks)
The task format (title + goal + deliverables + acceptance + dependencies +
size, copyable 1:1 into GitHub Issues) is excellent and should be kept.
The dependency graph is not (see §2.2 and §6.2). Specific errors:
- **Task 06** depends on Task 09 (ordered after it) for UI widgets.
- **Task 12** depends on Task 21 (weather wind); **Task 21** depends on
  Task 12 (particles). Cycle.
- **Task 13** depends on Task 15 (glTF import); Task 15 is ordered after
  Task 13.
- **Task 18** depends on Task 23 (vegetation) for packaging; packaging is
  Tasks 26–27.
- **Task 20** depends on "Task 17 (profiler)"; Task 17 is Modelling 14B,
  the profiler is Task 25.
- **Task 25** depends on "all tasks 01–24", which includes Task 20 (which
  depends on Task 25's subject) and Tasks 26–27's prerequisites — the
  graph is not a DAG as written.
- **Task 15** depends on Tasks 12, 13, 14 (particles, animation, scripting)
  for an asset pipeline that those tasks themselves need in order to load
  their assets — at minimum, split Task 15 into 15a (database + texture/
  audio import, early) and 15b (prefabs + mesh/glTF import, later).
- Header: "The engine-plan total (45,000–55,000 words) does not include
  this file." The chapters are 50,049 words, so the range is accurate —
  keep it, but update it if chapters are cut per §6.3.
- No task owns: the material editor (Ch. 20 §20.2), the `RenderBackend`
  interface (Ch. 18), the reference-hardware definition (Ch. 17 §17.3),
  the scripting guide (Ch. 12 §12.8), the Blender export settings
  (Ch. 13 §13.3), the placeholder-walk-cycle replacement (Ch. 11 §11.7),
  or the per-milestone re-estimate artefact (Ch. 19 rule 3). Add them or
  delete the promises.

---

## 5. Grounding check — (a) verified / (b) design decision / (c) to verify

**Form: good. Substance: uneven.** Every chapter has the three-part note,
which is the right discipline, and Ch. 24 §24.5 consolidates the
to-verify items — both should be kept. But:

- **Chapters that blur the labels:** Ch. 05 (a) presents a library-content
  claim (LWJGL bundles OpenAL) as "verified" when Ch. 00 never lists LWJGL
  modules; Ch. 10 (a) presents "3.2 moving to 3.3" as settled fact when it
  is an undecided breaking change; Ch. 21 (a) labels a *user requirement*
  ("the user requires…") as verified, which confuses a requirement with a
  fact; Ch. 03 (b) labels the light budget and the IBL approach as design
  decisions, which is correct, but Ch. 03 §3.6 then presents the fidelity
  thresholds as if they were (a) measurements.
- **Chapters that do it well:** Ch. 18 (every platform claim is either
  argued or explicitly flagged "to verify — mandatory before promising a
  date"); Ch. 21 §21.7 (explicitly "indicative, to be replaced"); Ch. 22
  (licence items flagged before any download); Ch. 24 (states plainly that
  nothing in §24.5 is asserted as fact).
- **Chapters that hide invented numbers under (b):** Ch. 07 (preset table),
  Ch. 09 (budgets), Ch. 10 (budgets + LOD bands), Ch. 17 (budgets),
  Ch. 20 (fidelity thresholds), Ch. 22 (treeline formula), Ch. 23
  (densities). All of these are *unmeasured estimates*, not design
  decisions, and a reader cannot distinguish them from the (genuinely
  decided) architecture choices in the same (b) bucket.
- **Missing label:** add **(d) unmeasured estimate / placeholder** and
  apply it to every budget, threshold, density, and "indicative" number
  in the draft. Until then, the grounding notes give a false sense of
  rigour: the form promises traceability the content does not deliver.

---

## 6. Ordering, scope, and internal-consistency recommendations

### 6.1 Internal contradictions — consolidated list (all must be fixed, not just noted)

1. Ch. 00 §0.5 reading guide vs the actual file list (Ch. 13–17) — see §2.1.
2. Ch. 00 §0.3.4 "third-person game" vs Ch. 15 §15.1 "first-person" default.
3. Ch. 00 §0.6 "will not build a full 3D modelling tool" vs Ch. 14 (a modeller).
4. Ch. 00 §0.4 module map vs Ch. 24 §24.1 module map (different contents).
5. Ch. 02 duplicate-name rule: error (§2.4.1) vs de-duplicate (§2.3.2/§2.9).
6. Ch. 03 light budget: point shadows budgeted *and* "only if time permits".
7. Ch. 03 §3.10 "HDR unsupported → LDR fallback" vs 3.3 hardware reality.
8. Ch. 04 play/stop "byte-identical restore" vs scripts/physics/audio state
   not being in the scene JSON.
9. Ch. 07 §7.3 "LOW must hold 60 fps on integrated graphics" vs ULTRA
   spec on the same hardware class.
10. Ch. 08 `GameState` enum vs Ch. 11's later `CUTSCENE` addition.
11. Ch. 09 three solvers (custom + dyn4j + Jolt) for one game.
12. Ch. 12 `Game.lanternsCollected()` — engine API containing game-specific rules.
13. Ch. 13 compression ownership: Ch. 13 §13.6 vs Ch. 14 §14.8 vs Ch. 18.
14. Ch. 15 two camera entities vs Ch. 03 "exactly one `isMain`" (how many
    non-main cameras? how does the director choose?).
15. Ch. 16 CI gate "100% coverage fails the build on every push" vs the
    normal order (English first, translation second).
16. Ch. 17 profiling "applies from Phase 0" vs scheduled as Phase 13.
17. Ch. 18 `RenderBackend` "written against from the start" vs Ch. 03
    never specifying it.
18. Ch. 19 M12 fidelity as both "ongoing from M2" and a single milestone.
19. Ch. 20 §20.1 "minimum: match UE5 in all its strengths" vs Ch. 00
    §0.3.3 "not a claim of parity" and §0.6 "will not chase photorealism".
20. Ch. 21 `wetness` uniform vs Ch. 03 `Material` (no such field).
21. Ch. 22 "16-bit PNG or raw float" — two formats for one asset.
22. Action-plan dependency cycles/backwards edges — see §4, Action plan.
23. Asset-id schemes: `primitive:triangle` / `material:white` (prefixed)
    vs `textures/brick.png` (path-relative, Ch. 13) vs `audio:sfx/…`
    (prefixed) — no canonical rule; Ch. 13 must define one.
24. Phase vs chapter numbering: the same system is called "Phase 8",
    "Chapter 09", "Phase 8B", "Chapter 10" interchangeably. Pick one
    numbering for files and one for phases, and publish the map.

### 6.2 Recommended re-ordering (dependencies in the right order)

1. **Phase 0 (Ch. 01) first, unchanged in shape** — plus the additions in
   §7.1 (LWJGL module list, threading/allocation rules, library versions
   pinned, reference hardware named).
2. **Minimal UI toolkit moves into Phase 3.** Either (a) split Ch. 08:
   ship `ui-minimal` (button, slider, label, panel, text field) as part
   of the editor phase, and keep the full screen/HUD system for Phase 7;
   or (b) move the whole editor to after Phase 7. Option (a) is better:
   it unblocks the editor without delaying the game. The action plan must
   then order UI-minimal *before* Task 06.
3. **Asset pipeline splits in two.** 15a (early, after Phase 1): asset
   database + texture/audio import + hot reload for textures. 15b (later,
   after animation needs it): mesh/glTF import + prefabs. This unblocks
   Tasks 13/14, which currently depend on a task ordered after them.
4. **Particles and weather de-cycle.** Particles (Task 12) must not depend
   on weather wind; weather must read the particle *interface*, not the
   other way round. Make wind a `core` value (`WindProvider` interface in
   `core`, implemented by weather, defaulting to zero) so particles can
   land before weather exists.
5. **Profiling moves forward, not back.** A *minimal* profiler (frame-time
   graph + per-system timings, no CI gating) lands in Phase 2, when the
   renderer budgets first need measuring. The full Ch. 17 (CI matrix,
   budgets as gates, release checklist) stays at Phase 13. Do not keep
   pretending budgets exist before the profiler does.
6. **Cameras (Ch. 15) move earlier — right after input (Phase 5).**
   First-person is the game's default view; it is needed to *play* the
   game at M5, not as an M10 garnish. Isometric can stay later, but the
   first-person controller and the `CameraDirector` skeleton should land
   with input, and the isometric mode should be a separate task after the
   editor.
7. **Fidelity becomes a gated review, not a milestone.** Move the
   reference-scene *method* into Phase 2 (it is already there in Ch. 03
   §3.5) and make M12 a review point ("first measurement recorded, gap
   named per criterion") with no "beat" target.

### 6.3 What to cut, defer, or shrink — the shippable core

**Shippable core (the plan's promise — keep, and protect):**
M0 foundations → M1 scene/ECS → M2–M3 renderer + post → editor (with
UI-minimal) → audio + input + video settings → UI/menus/HUD → physics
(custom solver only) + particles (CPU backend only) → animation (clips +
1D blend, no skeletal until a model exists) → scripting (Lua, *after*
the LuaJ spike) → asset pipeline 15a → save/localisation/accessibility
→ profiling/CI → Windows packaging. That is a complete, shippable game
engine and a complete game. Everything below is *not* in the core.

**Defer until after the game ships on Windows (explicitly, in the plan):**
- The SketchUp-like modeller (Ch. 14) in full. Ship 14A only (rectangle +
  push/pull + inference) as a stretch goal; defer 14B/14C, or cut the
  modeller entirely and use Blender + glTF, which is the honest
  alternative the plan already names. A modeller is not needed to ship
  *Lantern Hall*.
- Terrain from real maps (Ch. 22) and vegetation (Ch. 23). *Lantern Hall*
  is an interior hall; it needs none of this. These are a second game
  (an outdoor game), not this game.
- Weather/daylight (Ch. 21) beyond the existing fog + procedural sky.
  The full solar/lunar/weather system is a second game's feature set.
- Android port (Ch. 18 §18.3) as a Phase 14 deliverable. Keep the
  *design* constraint (the `RenderBackend` interface, from Phase 2) but
  move the port itself to "after Windows ships", with its own
  re-estimate. The plan currently promises Google Play in the same
  breath as a first game; that is the single largest schedule risk.
- Nanite/Lumen research, ray tracing, deferred renderer, compute-shader
  particles, multithreaded physics, dynamic resolution, DLSS/FSR,
  visual scripting, material editor, IK, retargeting — all already
  labelled "not Phase N" in the draft; move them to a single "Research
  backlog" appendix so they stop reappearing as implied promises in
  Ch. 20.
- dyn4j (2D physics) and JBullet: delete both from the plan.
- The "beat UE5" thresholds (H26/H27) and the blind A/B test (F7): delete.

**Shrink:**
- Ch. 03 Phase 2: split IBL (prefiltered specular + BRDF LUT) into its
  own sub-phase; defer point-light cube shadows to "documented as
  non-shadowing" (the chapter's own fallback) instead of budgeting them.
- Ch. 08: evaluate imgui-java before building a UI toolkit in-house;
  if in-house, cut the widget catalogue to the six widgets the menus
  actually need.
- Ch. 09: one solver (custom). Jolt becomes a spike-gated decision, not
  a second implementation.
- Ch. 12: Lua only after the LuaJ spike (version, debug hook, sandbox
  hole) passes; otherwise evaluate LuaJava / a newer pure-Java Lua
  (e.g. Rembulan — to verify) before committing.

---

## 7. Concrete fix list

### 7.1 Must-fix before publishing the plan

- **M-1 — Regenerate every cross-reference.** Build the canonical map
  (file 00–24 → chapter title → phase → milestone → action-plan tasks),
  put it in Ch. 24 and in the action-plan header, and replace every
  "Chapter N" / "Phase N" in the text by lookup against it. In
  particular fix Ch. 00 §0.5 (whole section), §0.3.1 (Ch. 14 → 18),
  §0.3.3 (Ch. 16 → 20), §0.3.4 (Ch. 15 → 00/19; third-person →
  first-person), and every item in §6.1 that cites a wrong chapter.
  *Acceptance:* `grep -rn "Chapter 1[3-9]\|Chapter 2[0-4]"` returns no
  pointer to a file whose title does not match.
- **M-2 — Repair the action-plan dependency graph.** Make it a DAG,
  topologically sort the task order to match it, and fix Tasks 06, 12,
  13, 15, 18, 20, 21, 25 as listed in §4 (Action plan). Split Task 15
  into 15a/15b. *Acceptance:* no task depends on a later-numbered task;
  no cycle.
- **M-3 — Fix the editor/UI ordering.** Either split Ch. 08 (UI-minimal
  into Phase 3) or move the editor after Phase 7. State the choice in
  Ch. 04 §4.2 and in Task 06. Remove "uses the earliest usable widgets,
  with a note in the code where a widget is a placeholder".
- **M-4 — Correct the hallucination list H1–H15 and H34–H35 in place.**
  Each is a one-paragraph correction in its chapter (LuaJ version +
  Luau deletion; JBullet removal; jolt-jni naming; instancing 3.1;
  3.2→3.3 decision; 2:1 angle 26.565°; December sunrise 08:46;
  SPA vs NOAA; ACES hedge; falloff wording; Windows timer 15.6 ms;
  SketchUp glTF via extension; modeller axis colours in Y-up;
  duplicate-name rule; ROOF layer; rotation-order leftover).
- **M-5 — Reconcile the UE5 position.** Rewrite Ch. 20 §20.1 and Ch. 00
  §0.3.3/§0.6 into one consistent sentence (recommend: "Unreal-like in
  ambition and editor experience; parity is measured only on the fixed
  reference scene, and only as a diagnostic"), and delete the PSNR/SSIM
  and ΔE* pass thresholds (H26/H27) and the "beat" thresholds until the
  first measurement exists. Delete F7 (three-reviewer blind A/B) or
  replace it with a named, powered review protocol.
- **M-6 — Decide OpenGL 3.2 vs 3.3 once, in Ch. 00.** State the minimum,
  the hardware it drops, and the consequence for `#version 330` shaders,
  BC7, and the Android GLES backend. Correct H6/H7 everywhere they appear.
- **M-7 — Re-scope the milestone table.** Replace week counts with size
  classes (S/M/L/XL) + relative order, or keep weeks only with a stated
  multiplier and a named re-estimate artefact (`docs/estimates.md`, one
  entry per milestone, owned by a task). Move Ch. 14 (full modeller),
  Ch. 21–23, and the Android port to "after Windows ships" status in the
  table itself, not only in prose.
- **M-8 — Name the library versions and the spikes.** LuaJ 3.0.2 (Lua 5.2)
  + debug-hook spike; jolt-jni name/coordinates/version + spike;
  dyn4j 6.0.0 (or delete dyn4j); logging + JSON library + versions in
  Phase 0; solar algorithm by name (SPA/NREL); projection library by
  name (Ch. 22); KTX2 library or deletion (H19); BC7/ASTC extension
  gates (H16/H22). Each gets a one-line entry in Ch. 24 §24.5.
- **M-9 — Complete Ch. 24 §24.5 and add label (d).** Add every item in
  §3 marked H/W plus the §4 gaps (Android audio backend, macOS OpenGL,
  threading/allocation). Add the (d) "unmeasured estimate / placeholder"
  label to the grounding-note convention and apply it to every budget,
  threshold, density, and indicative number (H24–H30).
- **M-10 — Fix the asset-id scheme and the `RenderBackend` gap.**
  One canonical asset-id rule in Ch. 13 (prefixed vs path-relative —
  pick one, migrate every example in Ch. 02/03/05/13 to it), and specify
  the `RenderBackend` interface in Ch. 03 as a Phase 2 deliverable so
  Ch. 18's claim is true.

### 7.2 Should-fix (before the first milestone is worked, not necessarily before publishing)

- **S-1 —** Add to Ch. 01: LWJGL module list (verify from the build file),
  threading model, per-frame allocation rule, JPMS vs classpath, and the
  reference hardware (name the actual machine(s)).
- **S-2 —** Add to Ch. 18: Android audio backend decision (OpenAL Soft
  for Android vs Oboe/AAudio), and to Ch. 17: a macOS/OpenGL note.
- **S-3 —** Evaluate imgui-java (or another proven immediate-mode Java
  binding) before building the UI toolkit in-house; record the evaluation
  in ADR 0007.
- **S-4 —** Split the fidelity method from the fidelity thresholds: keep
  the reference scene + fixed camera + per-sphere/colour-checker
  *diagnostics* in Ch. 03, move all pass/fail numbers to "to be set after
  the first measurement" in Ch. 20.
- **S-5 —** Define the missing artefacts: `docs/estimates.md`,
  `docs/reference-hardware.md` (real machine), the scripting guide
  (Task 14), the Blender export settings (Ch. 13), the material-editor
  owner (or delete it from Ch. 20), and the placeholder-walk-cycle
  replacement task.
- **S-6 —** Fix the smaller contradictions in §6.1 items 5–17, 20–23
  (duplicate names, light-budget enforcement, HDR fallback, HUD F12,
  `GameState.CUTSCENE`, `wetness`, heightmap format, CI coverage gate,
  colour-blind implementation).
- **S-7 —** Make Ch. 17's performance CI honest: name the runner
  (dedicated/self-hosted) or change the gate to a trend, and move a
  minimal profiler into Phase 2.
- **S-8 —** Correct the Romanian plural description (H20) against CLDR,
  and the Glasgow solar-test numbers (H9/H23) against the reference
  table once it exists; delete the indicative numbers from Ch. 21 §21.7
  until then.

### 7.3 Nice-to-have

- **N-1 —** A one-page "plan at a glance" (milestones + shippable core +
  stretch list) at the front of Ch. 00, so a new reader does not have to
  read 50,000 words to learn what ships first.
- **N-2 —** Line-level editing pass: delete the remaining draft artefacts
  ("Z-X-Y order?", "Chapter 16 in the new numbering", "Chapter 13/11"),
  and standardise on "Chapter NN" (two digits) everywhere.
- **N-3 —** Add a "how this plan was reviewed" note (this review, its
  date, and which claims were web-checked on 29 Nov 2026) to Ch. 24, so
  the next reviewer does not re-check the same items from scratch.
- **N-4 —** Record the verified starting point (Ch. 00 §0.2) with a
  commit hash and date, and re-verify it if the repo moves before Phase 0
  starts.

---

## 8. What I would cut or defer — summary

**Cut outright:** JBullet; dyn4j (unless a 2D mode is planned); the "beat
UE5" thresholds and blind A/B test; the HDR→LDR fallback; the HRTF
"hint" (until specified); point-light cube shadows as a budgeted Phase 2
feature (document as non-shadowing instead); FPS cap 240; the "volumetric-
ish" raymarched cloud layer; two-bone IK as a gated stretch goal.

**Defer until after Windows ships:** full SketchUp-like modeller (keep 14A
only as a stretch); terrain from real maps; vegetation; full weather/
daylight (keep fog + procedural sky); Android port (keep the
`RenderBackend` interface design constraint); visual scripting; material
editor; Jolt adoption (spike-gated, not a second implementation);
deferred renderer; compute-shader particles.

**Keep and protect:** the grounded starting point; the ECS + serialisation
design; the "never break the runnable game" rule; the "deliberately does
NOT do" lists; the grounding notes (with label (d) added); Ch. 18's iOS
honesty; Ch. 20 §20.5's Nanite/Lumen honesty; Ch. 24 §24.5 (completed);
the action-plan format (with the graph fixed); the *Lantern Hall* test
("does this help the game?") — it is the best scope filter in the draft,
and the plan should use it more ruthlessly, starting with its own
modeller, terrain, vegetation, and weather chapters.

---

## 9. Review method and limits

- Read all 25 chapter files in full (50,049 words) and the action plan
  (5,947 words). Word counts from `wc -w` on 29 Nov 2026.
- Web-checked on 29 Nov 2026: LWJGL 3.4.1, Gradle 9.9.3, LuaJ 3.0.2,
  JBullet (201010), dyn4j 6.0.0, jolt-jni (Stephen Gold), Glasgow sunrise
  21 Dec 2026 (08:46). Other technical claims were judged from the
  draft's own internal consistency and from established OpenGL/Java
  knowledge; where I could not verify a claim I marked it "not verified
  by me" rather than asserting it.
- I did **not** verify Ch. 00 §0.2 against the repo (packages, tests,
  golden PNGs, stale README) — the draft asserts those as verified, and
  that assertion itself needs a commit hash + date before publication.
- I did not push, PR, build, or edit any draft chapter. This file is the
  only file I wrote.

*End of review.*

---

## 10. Action-plan assessment — GitHub issue format and Fibonacci story points

*Added 29 Nov 2026, per the additional requirement. This section assesses
`action-plan-draft.md` (28 tasks) against the standard GitHub issue format
and proposes story points. It does not change the verdict in §1; it adds a
new Must-Fix item (M-11).*

### 10.1 The required template (the standard to judge against)

Every issue, without exception, must contain these ten fields, in this order,
with these headings — so that each `ACTION_PLAN` entry maps 1:1 to one GitHub
Issue to be created later:

```markdown
## Title
`[Phase N] <verb> <deliverable>: <short scope>` — one line, copyable as the issue title.

## Context / Goal
Why this exists, what problem it solves, what chapter(s) it implements.
One paragraph. No implementation detail here.

## Scope
In scope: <bulleted list>. Out of scope (explicitly not in this issue): <bulleted list>.
If an item is not listed, it is out of scope.

## Tasks / Checklist
- [ ] <one verifiable sub-task, with the file/class/asset it touches>
- [ ] … (checkboxes only — no prose paragraphs here)

## Acceptance Criteria
- [ ] <observable, testable outcome — what a reviewer can check without reading code>

## Definition of Done
- [ ] Code merged to `main` via PR, CI green (build + unit + integration + visual as applicable)
- [ ] Tests named in Test / Verification pass on a clean checkout
- [ ] Docs updated (`docs/…` / ADR if a decision was taken) and changelog entry added where user-visible
- [ ] No regression: all previously-green tests still pass
- [ ] Reviewer sign-off (a person other than the author where possible; self-review recorded otherwise)

## Dependencies
Blocked by: <issue numbers/titles, or "None">. Blocks: <issue numbers/titles>.
No issue may depend on a later-numbered issue (see §10.3).

## Labels
`phase-N`, `area:<renderer|editor|audio|input|ui|physics|…>`, `type:<feature|spike|docs|chore>`,
plus `needs-spike` / `stretch` where applicable. Labels are from a fixed list — see §10.4.

## Story Points
<n> — Fibonacci only: 1, 2, 3, 5, 8, 13, 21. No other values. Anything larger than 21
must be split into two or more issues before it is created (see §10.5).

## Test / Verification Steps
1. <exact command or manual step, with the expected result>
2. … (separate from Acceptance Criteria: this is *how* to verify, not *what* must be true)
```

"By the book" means: no issue is created with a missing field, no field is
merged into another (e.g. acceptance criteria are not a substitute for
Definition of Done, and Deliverables are not a substitute for a checklist),
and the same headings appear in every issue.

### 10.2 Does the current action plan fit the template? No — 0 of 28 tasks fit

I checked every task mechanically (`grep` for the field headings, plus a
full read in the main review). Result:

| Required field | Present in current draft? | Verdict |
|---|---|---|
| Title | Yes, all 28 (`**Title:** …`) | **Pass** — keep the `[Phase N] …` style; split tasks need new, distinct titles (§10.5). |
| Context / Goal | Partial, all 28 (`**Goal:** …`) | **Partial** — a one-sentence goal is present, but there is no *context* (why, what chapter, what it unblocks). Rename to "Context / Goal" and add the chapter reference. |
| Scope | **No, 0 of 28** | **Missing everywhere.** No task states what is out of scope. The chapters have "deliberately does NOT do" lists, but none of that is carried into the tasks. This is the single most damaging omission: without an explicit out-of-scope list, each issue will grow in the doing. |
| Tasks / Checklist | Partial, all 28 (`**Deliverables:** …`) | **Partial — fails the template.** Deliverables are prose bullet paragraphs, not `- [ ]` checkboxes, and they do not name the file/class/asset each sub-task touches. A reviewer cannot tick them off. Convert every deliverable bullet into 3–8 checkboxes. |
| Acceptance Criteria | Yes, all 28 | **Pass in form, weak in content.** Several criteria are untestable as written (see §10.3): Task 07/09/10/20/30-style "works on real hardware" with no named hardware; Task 20's thresholds (deleted in §7.1, M-5); Task 25's "CI green on all three OSes" with no runner named. Rewrite each criterion as an observable check. |
| Definition of Done | **No, 0 of 28** | **Missing everywhere.** No task says "merged, CI green, docs updated, no regression". The draft's "All previous tests still pass" line inside Acceptance Criteria is *part* of a DoD, not a DoD. Add the standard DoD block (§10.1) verbatim to every issue. |
| Dependencies | Yes, all 28 | **Present but wrong** — see §10.3. The field exists; its contents contain cycles and backwards edges. |
| Labels | **No, 0 of 28** | **Missing everywhere.** No task has any label. Propose the label set in §10.4 and apply it per issue. |
| Story Points | **No, 0 of 28** | **Missing everywhere.** The draft has "Estimated order" + "Size" in weeks instead. Only 16 of 28 tasks even mention a Size (Tasks 01, 02, 03, 05, 06, 07, 10, 11, 13, 16, 19, 24, 25, 26, 27, 28 — and four of those only say "part of … weeks with …", not a size of their own); Tasks 04, 08, 09, 12, 14, 15, 17, 18, 20, 21, 22, 23 give no Size at all. Week estimates are not story points and must not be carried into the issues as points. |
| Test / Verification Steps | **No, 0 of 28 as a separate field** | **Missing everywhere.** Test ideas are embedded inside Acceptance Criteria (e.g. Task 01 "unit layer runs in < 5 s") or inside Deliverables, but no task has numbered verification steps with commands and expected results. Add the section to every issue; at minimum: `./gradlew test`, the named test class(es), and the manual check with its expected result. |

Count: **0 of 28 tasks contain all ten fields; 0 contain Labels, Story
Points, Definition of Done, Scope, or Test/Verification Steps as separate
fields.** The header claim ("Each task below is formatted so it can be
copied 1:1 into a GitHub Issue") is therefore **false as written** — the
tasks are copyable as *draft issue bodies*, not as issues in the standard
format. The fix is mechanical (rewrite each task into the §10.1 template),
but it must be done for all 28 (39 after splits, §10.5) before any issue is
created, or the issues will drift from the template from the first one.

Per-task missing-field flag (abbreviations: S = Scope, C = Checklist
checkboxes, D = Definition of Done, L = Labels, P = Story Points,
T = Test/Verification Steps; A = Acceptance Criteria needs rewrite):

- Tasks 01–28, **all**: missing S, D, L, P, T; C present only as prose Deliverables (convert to checkboxes).
- Additionally: Task 04 — A needs rewrite (IBL + point-shadow contradiction, §4 Ch. 03); Task 06 — A needs rewrite ("plays it" overstates Phase 3, §4 Ch. 04) + D blocked by the UI dependency; Task 07 — no Size given (only "part of 6–8 weeks with Tasks 08–09"); Task 08 — no Size; Task 09 — no Size; Task 12 — no Size + dependency cycle with Task 21; Task 13 — dependency on later Task 15; Task 14 — no Size; Task 15 — no Size + dependency on Tasks 12–14 (which need it); Task 17 — no Size; Task 18 — no Size + wrong dependency (Task 23 for packaging); Task 20 — A needs rewrite (thresholds deleted, M-5) + wrong dependency ("Task 17 (profiler)"); Task 21 — no Size; Task 22 — no Size; Task 23 — no Size; Task 25 — A needs rewrite (CI runner/tolerance, §4 Ch. 17) + dependency "all tasks 01–24" is not a usable dependency list; Task 27 — Size is "multi-month", which is not a pointable size (hence the split in §10.5).

### 10.3 Dependency errors that also break the 1:1 issue mapping

An issue cannot be created 1:1 from a task whose Dependencies field is
wrong, because the issue's "Blocked by" will be wrong on day one. The
errors (already listed in §4/§6.1, repeated here because they block the
GitHub migration) are:

1. Task 06 blocked by Task 09 (UI widgets), but Task 09 is numbered after Task 06.
2. Task 12 blocked by Task 21 (weather wind); Task 21 blocked by Task 12 (particles). Cycle.
3. Task 13 blocked by Task 15 (glTF import); Task 15 is numbered after Task 13.
4. Task 18 blocked by Task 23 (vegetation) "for packaging"; packaging is Tasks 26–27.
5. Task 20 blocked by "Task 17 (profiler)"; Task 17 is Modelling 14B; the profiler is Task 25.
6. Task 25 blocked by "all tasks 01–24" — that includes Task 20, which is blocked by Task 25's subject. Cycle by inclusion.
7. Task 15 blocked by Tasks 12, 13, 14 — which themselves need the asset pipeline to load their assets. Split 15a/15b (§10.5) resolves this: 15a (database + texture/audio import) moves early; 15b (mesh/glTF + prefabs) stays late.

**Rule for the rewrite:** renumber issues after the splits so that every
"Blocked by" points to a lower-numbered issue, and re-check with a script
(no issue may list a higher-numbered issue in "Blocked by").

### 10.4 Proposed labels (fixed list — apply to every issue)

- `phase-0` … `phase-14`, `phase-15` (one per issue, from its phase; camera/weather/terrain/vegetation/fidelity issues use `phase-14` only if they are in the M10 bundle — otherwise `stretch`).
- Area (one, occasionally two): `area:renderer`, `area:editor`, `area:audio`, `area:input`, `area:ui`, `area:physics`, `area:particles`, `area:animation`, `area:scripting`, `area:assets`, `area:modelling`, `area:cameras`, `area:weather`, `area:terrain`, `area:vegetation`, `area:save-i18n-a11y`, `area:profiling-ci`, `area:publishing`, `area:fidelity`, `area:foundations`.
- Type (one): `type:feature`, `type:spike` (Tasks 28 and the LuaJ/jolt-jni/RenderBackend spikes — see below), `type:docs`, `type:chore`.
- Modifiers where applicable: `stretch` (Ch. 14 full modeller, Ch. 21–23, Android port until re-scoped — see §6.3), `needs-spike` (Tasks 14, 20, 27a), `blocked` (only while a dependency is open — do not pre-label).

Spikes that must exist as their own issues before the feature issues that
depend on them (each 2–5 points, not in the 28): LuaJ debug-hook/sandbox
spike; jolt-jni coordinates/setup spike; `RenderBackend` interface spike;
imgui-java evaluation spike (Ch. 08). Without these, Tasks 14, 11/27, 03/27,
and 10 are unpointable — their points below assume the spike has passed.
If a spike fails, the dependent issue's points and scope must be re-estimated.

### 10.5 Story points — proposal for every task (Fibonacci only; >21 split)

**Calibration (read before disputing a number):** points are relative
effort + uncertainty for *one developer in spare time*, anchored to the
draft's own week estimates where they exist: 5 ≈ ~1 week of focused work
(Task 01, the only task with a 1-week estimate); 8 ≈ 2–3 weeks;
13 ≈ 4–6 weeks of coherent work on one system; 21 ≈ 6–8 weeks, the
largest size any single issue may carry. These are *not* a conversion
from weeks (weeks in the draft are already unreliable — see §2.3); they
are a re-estimate on a consistent relative scale, and they must be
re-estimated at the start of each milestone (Ch. 19 rule 3) with the
previous milestone's actuals as calibration. No issue is given a value
outside {1, 2, 3, 5, 8, 13, 21}. Where the draft's scope exceeds 21, the
task is split — the split is part of the proposal, not optional.

| Issue | Title (short) | Points | Labels (phase / area / type) | Split / note |
|---|---|---|---|---|
| 01 | Phase 0: Foundations | **5** | phase-0 / foundations / chore | As-is. The only 1-week task; anchor for the scale. |
| 02 | Phase 1: Scene & ECS | **8** | phase-1 / foundations / feature | As-is (2–3 wks). |
| 03 | Phase 2A: Rendering — camera, meshes, PBR, textures | **13** | phase-2 / renderer / feature | As-is; 13, not 21, *only* if the `RenderBackend` spike passes first. |
| 04 | Phase 2B: Lighting, shadows, fog, sky, IBL | **21** | phase-2 / renderer / feature | As-is at the 21 cap — IBL is the bulk. If IBL is split out (recommended, H36), this becomes 13 and IBL becomes a new 8. Do not let it grow past 21. |
| 05 | Phase 2C: Post, sprites, SDF text | **8** | phase-2 / renderer / feature | As-is (2–3 wks). |
| 06a | Phase 3a: Editor shell — layout, viewport, outliner | **13** | phase-3 / editor / feature | **Split of 06.** Was 6–8 wks, >21. |
| 06b | Phase 3b: Editor — details, content browser, gizmos, undo | **13** | phase-3 / editor / feature | **Split of 06.** Depends on 06a + UI-minimal (see M-3). |
| 06c | Phase 3c: Editor — play mode, snapshot restore, autosave | **8** | phase-3 / editor / feature | **Split of 06.** Scope the "byte-identical" claim to the scene file (§4 Ch. 04). |
| 07 | Phase 4: Audio | **13** | phase-4 / audio / feature | As-is; assumes OpenAL spike is trivial (it is — LWJGL module list in M-8). |
| 08 | Phase 5: Input | **13** | phase-5 / input / feature | As-is; remapping + calibration + profiles together justify 13. |
| 09 | Phase 6: Video settings | **8** | phase-6 / ui / feature | As-is; no Size was given in the draft — 8 is my estimate (2–3 wks of settings UI + persistence + revert dialog). |
| 10 | Phase 7: UI system | **13** | phase-7 / ui / feature | As-is at the cap, *only* after the imgui-java spike (S-3). If built fully in-house with the full widget catalogue, this is >21 and must be split (widgets 8 + screens/HUD 8). Flagged as the highest-uncertainty 13 in the list. |
| 11 | Phase 8A: Physics (custom solver + controller) | **13** | phase-8 / physics / feature | As-is; custom solver only (Jolt deferred to a spike). |
| 12 | Phase 8B: Particles | **13** | phase-8 / particles / feature | As-is; CPU backend + transform-feedback + visual editor. Remove the weather-wind dependency (use a `WindProvider` default, §6.2 item 4). |
| 13 | Phase 9: Animation | **13** | phase-9 / animation / feature | As-is; assumes glTF import lands in 15b first (re-order, §10.3 item 3). |
| 14 | Phase 10: Scripting (Lua) | **13** | phase-10 / scripting / feature | As-is, *only* after the LuaJ spike passes (H2). If the spike fails, re-estimate from scratch — do not keep 13. |
| 15a | Phase 11a: Asset DB + texture/audio import + hot reload | **13** | phase-11 / assets / feature | **Split of 15.** Moves early (after Task 02) so Tasks 13/14 can use it. |
| 15b | Phase 11b: Mesh/glTF import + prefabs | **13** | phase-11 / assets / feature | **Split of 15.** Stays late; depends on 13/14. |
| 16 | Modelling 14A: Draw, push/pull, inference | **13** | phase-14 / modelling / feature, stretch | As-is; `stretch` until the game ships (§6.3). |
| 17 | Modelling 14B: Groups, components, materials | **13** | phase-14 / modelling / feature, stretch | As-is; `stretch`. |
| 18 | Modelling 14C: Textures, direct to bundle | **13** | phase-14 / modelling / feature, stretch | As-is; `stretch`. Fix the dependency (Task 23 → Tasks 26–27). |
| 19a | Cameras (a): First/third-person, free, director | **8** | cameras / cameras / feature | **Split of 19.** Move earlier (after input, §6.2 item 6). |
| 19b | Cameras (b): Isometric, top-down, cutaway, click-to-move | **13** | cameras / cameras / feature | **Split of 19.** Includes grid A* if click-to-move is to work (§4 Ch. 15) — if A* is deferred, this drops to 8. |
| 20a | Fidelity (a): Harness + reference scene + UE5 reference | **13** | fidelity / fidelity / chore, needs-spike | **Split of 20.** The "ongoing 8+ weeks" task is unpointable as one issue; this is the harness + reference capture. |
| 20b | Fidelity (b): First measurement + gap report | **8** | fidelity / fidelity / docs | **Split of 20.** No "beat" thresholds (M-5). A report, not a pass/fail gate. |
| 21a | Weather (a): Daylight — solar, sky, moon/stars, ToD panel | **13** | weather / weather / feature, stretch | **Split of 21.** `stretch` (§6.3). |
| 21b | Weather (b): Rain/snow/fog/wind + presets | **13** | weather / weather / feature, stretch | **Split of 21.** `stretch`. |
| 22a | Terrain (a): Real-data import (SRTM/OSM) + heightmap pipeline | **13** | terrain / terrain / feature, stretch | **Split of 22.** `stretch`. Licence check is a checklist item, not an afterthought. |
| 22b | Terrain (b): Procedural + biomes + editor tools + LOD | **13** | terrain / terrain / feature, stretch | **Split of 22.** `stretch`. |
| 23 | Vegetation & tree generator | **13** | vegetation / vegetation / feature, stretch | As-is; `stretch`. |
| 24 | Phase 12: Save/load, localisation, accessibility | **8** | phase-12 / save-i18n-a11y / feature | As-is (3–4 wks). |
| 25a | Phase 13a: Profiler overlay + budgets | **8** | phase-13 / profiling-ci / feature | **Split of 25.** Minimal profiler moves to Phase 2 in practice (§6.2 item 5); this issue is the overlay + budget definitions. |
| 25b | Phase 13b: CI matrix + release checklist | **8** | phase-13 / profiling-ci / chore | **Split of 25.** Depends on 25a; do not list "all tasks 01–24" as a dependency — list the CI jobs it actually gates. |
| 26 | Phase 14: Publishing — Windows | **8** | phase-14 / publishing / feature | As-is; ZIP first, MSI deferred to the first public release (§4 Ch. 18). If MSI stays in scope, this is 13. |
| 27a | Android (a): GLES backend + `#version 300 es` shaders | **13** | phase-14 / publishing / feature, stretch | **Split of 27.** Depends on the `RenderBackend` spike. |
| 27b | Android (b): Module, Activity, lifecycle, GPU re-upload | **13** | phase-14 / publishing / feature, stretch | **Split of 27.** The largest Android risk after the backend. |
| 27c | Android (c): Touch input layer | **8** | phase-14 / publishing / feature, stretch | **Split of 27.** |
| 27d | Android (d): AAB packaging + Play listing + closed testing | **8** | phase-14 / publishing / feature, stretch | **Split of 27.** Includes the non-code Play work (screenshots, rating, privacy policy). |
| 28 | Phase 15: iOS decision spike | **8** | phase-15 / publishing / spike | As-is (2–4 wks). A spike, not a feature — its DoD is "triangle on a real device, or a documented no-go", not a shipped game. |

**Result of the splits: 28 tasks → 39 issues.** Split tasks: 06 (→3),
15 (→2), 19 (→2), 20 (→2), 21 (→2), 22 (→2), 25 (→2), 27 (→4).
**Total: 442 story points across 39 issues** (sum of the table above:
5+8+13+21+8+13+13+8+13+13+8+13+13+13+13+13+13+13+13+13+13+8+13+13+8+13+13+13+13+13+8+8+8+8+13+13+8+8+8 = 442).
No issue exceeds 21. The largest single-issue values (21) are Task 04
only; every other issue is 13 or less. Treat 442 as a *relative* total
for planning (e.g. velocity calibration), not as a schedule: at a
spare-time velocity of, say, 5–8 points per focused week, 442 points is
55–88 weeks of focused work *before* re-estimation, interruptions, and
the stretch items — which is consistent with, and no more optimistic
than, the §2.3 scope criticism. If the stretch issues (16, 17, 18, 21a,
21b, 22a, 22b, 23, 27a–27d = 141 points) are excluded, the shippable
core is **301 points across 27 issues**.

**What would change a number:** Task 04 drops 21 → 13 if IBL is split
out; Task 10 rises 13 → split (8+8) if the in-house UI decision stands
without the imgui-java spike; Task 14 is void if the LuaJ spike fails;
Task 19b drops 13 → 8 if click-to-move A* is deferred; Task 26 rises
8 → 13 if MSI stays in scope. Record any change as a re-estimate with
the reason, per Ch. 19 rule 3 — do not silently edit a point value.

### 10.6 Must-fix for the action plan (adds M-11 to §7.1)

- **M-11 — Rewrite the action plan into the §10.1 template before any
  issue is created.** Every one of the 39 issues (28 tasks + 11 split
  issues) must contain all ten fields; no field may be missing or merged.
  Apply the §10.5 points and the §10.4 labels verbatim; renumber issues
  so "Blocked by" only points to lower-numbered issues (fixing §10.3);
  and add the four spike issues (LuaJ, jolt-jni, `RenderBackend`,
  imgui-java) as separate 2–5-point spike issues. *Acceptance:* a script
  (or a manual check) confirms every issue file/section contains the ten
  headings, every point value is in {1, 2, 3, 5, 8, 13, 21}, no issue
  exceeds 21, and the issue count is 39 (plus 4 spikes). Until M-11 is
  done, the header claim "formatted so it can be copied 1:1 into a
  GitHub Issue" must be removed from `action-plan-draft.md`, because it
  is not true.
