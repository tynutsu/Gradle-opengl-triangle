# Second Independent Critical Review — ENGINE_PLAN.md and ACTION_PLAN.md

**Review of:** `docs/ENGINE_PLAN.md` (54,619 words, 2,106 lines, Chapters 00–24) and
`docs/ACTION_PLAN.md` (19,347 words, 2,907 lines, 43 issues)
**Reviewed against:** `docs/ENGINE_PLAN_REVIEW.md` (first review, 17,508 words) — read **last**,
only to check whether its Must-Fix items were actually applied.
**Date:** 29 November 2026
**Reviewers:** three independent section reviewers (Chapters 00–08; Chapters 09–24 + appendix;
ACTION_PLAN.md in full), none of whom read the first review; synthesised by a coordinator who
verified the contested points independently, including by web search. Section reviewers checked
external claims by web search on 29 November 2026 (see Appendix B).
**Scope of this review:** the final plan files as pushed on branch `docs/game-engine-plan`
(PR #5). This review does **not** edit either plan file and does not push anything.

---

## 1. Verdict: NOT publishable as-is — publishable after the Must-fix list in §11

The plan is a serious, largely honest design document. Its best parts — the grounding-label
system, the candid Chapter 18 on iOS/Android, the demotion of the UE5 thresholds to diagnostics,
the WindProvider de-cycle, the licence handling in Chapter 22 — are real and should survive.
The engineering content of Chapters 01–03, 09, 10, 14, 15 and 22 is mostly sound.

But the plan **cannot be published as-is**, for one systematic reason that dominates everything
else: **the first review's fixes were merged as new subsections pasted next to the original
paragraphs, without editing the originals.** The front matter (lines 1–66) claims the fixes
were applied; in the body, the corrected version and the uncorrected version now sit side by
side and contradict each other. A reader who follows either version will be misled by the
other. This is not a handful of typos. Across the two files this review finds:

- **~30 wrong cross-references** in ENGINE_PLAN.md alone (§4), several of them in the reading
  guide (§0.5) and the goal statement (§0.3.3) — the first places a new reader looks;
- **~20 direct self-contradictions** where a "corrected" subsection says X and the original
  paragraph a few lines away still says not-X (§5);
- **2 new hallucinations introduced by the fixes themselves** (§6): the SPA accuracy figure
  (±0.0027° instead of the correct ±0.0003°) and the jolt-jni coordinates
  (`com.github.stephengold:jolt-jni-*`, an artifact that does not exist);
- **a stale "301 points"** in the milestone table (§19.1, line 1755) plus unreconciled estimate
  premises (M12 counts 8 weekends while being "no work block"; the 4–7 year claim implies a
  cadence that is never stated);
- **in ACTION_PLAN.md:** arithmetic that is fully correct, but a fifth `type:spike` issue
  (Issue 43) counted inside totals the header says exclude spikes; a backwards "Blocks" edge
  (Issue 24 → Issue 22); 20 "Blocks"/"Blocked by" mismatches; an invented "Phase 15"; and
  several acceptance criteria that cannot pass as written.

None of this is fatal to the project. Every Must-fix item is mechanical: delete the stale
sentence, fix the pointer, pick one of two contradictory rules, name the exact artifact,
state the cadence. But the fixes must be done by **editing the original paragraphs**, not by
adding another corrective subsection — the plan already has two §4.2s and two §12.2s, and a
third layer of corrections would make it unreadable. After the Must-fix list (§11.1) is
applied and re-checked mechanically (the grep acceptance test in M-1, applied to *all*
"Chapter N" pointers, not just 13–24), the plan is publishable as a clearly-labelled
aspirational design proposal — which is what the first review also concluded, and which this
review confirms independently.

**Do not merge PR #5 before §11.1 is applied.** The Should-fix items (§11.2) should be done
before the first milestone is worked, not necessarily before publishing.

---

## 2. How this review was done

- **Independence.** Three section reviewers each read their assigned file(s) in full and did
  not read the first review. The coordinator (this document) read the first review **last**,
  only to extract its Must-Fix list (M-1–M-11) and check each item against the final files.
- **Mechanical checks.** Word/line counts, heading inventories, point-total summations (all
  recomputed from the per-issue values, not trusted from the header), "Blocked by"/"Blocks"
  graph analysis by script (DFS for cycles; every edge checked for direction), and grep
  audits of every "Chapter N" pointer against the canonical chapter map in Chapter 00 §0.5.
- **Web verification.** Suspicious external claims were checked by web search on 29 Nov 2026:
  LuaJ 3.0.2, dyn4j 6.0.0, jolt-jni 8.0.0 coordinates, imgui-java, LWJGL 3.4.1, OpenGL
  3.1/3.2/3.3 version facts, BC7/`ARB_texture_compression_bptc`, NREL SPA accuracy, Glasgow
  sunrise 21 Dec 2026, OpenAL distance-model formula. Results are in §6 and Appendix B.
- **Adjudication.** Where section reviewers disagreed, the coordinator re-checked the text
  directly. Two disagreements were resolved against the reviewer who raised them; both are
  recorded in Appendix A so the next reviewer does not re-litigate them.

Canonical chapter map used throughout (Chapter 00 §0.5, lines 33–66, verified against the
chapter headings): 00 Overview · 01 Foundations (Phase 0) · 02 Scene & ECS (Phase 1) ·
03 Rendering (Phase 2) · 04 Level editor (Phase 3) · 05 Audio (Phase 4) · 06 Input (Phase 5) ·
07 Video settings (Phase 6) · 08 UI (Phase 7) · 09 Physics (Phase 8) · 10 Particles
(Phase 8B) · 11 Animation (Phase 9) · 12 Scripting (Phase 10) · 13 Assets (Phase 11) ·
14 Modelling (Phase 12, stretch) · 15 Cameras (M5/M10, no phase) · 16 Save/localisation
· 17 Profiling/testing (Phase 13) · 18 Publishing (Phase 14) · 19 Milestones · 20 UE5
fidelity · 21 Weather/daylight · 22 Terrain · 23 Vegetation · 24 Appendix. Phases 0–14 only;
there is no Phase 15.

---

## 3. First-review fix verification — M-1 to M-11

Each item is judged **Applied**, **Partial**, or **Not applied**, with the evidence. The
front matter's "Changes made after review" (lines 1–66) claims all of M-1–M-11; that claim
is **not sustained** for M-1, M-4, M-5 and M-9, and only partly for M-2, M-3, M-7, M-8.

| # | First-review requirement | Verdict | Evidence |
|---|---|---|---|
| M-1 | Regenerate every cross-reference against a canonical map; fix §0.5, §0.3.1, §0.3.3, §0.3.4 and §6.1 pointers | **Not applied** | §0.3.1 (Ch. 14→18) and §0.3.4 (Ch. 15→19, first-person) are fixed. But §0.3.3 still says "Chapter 16 separates…" (line 123, should be Ch. 20) — the exact item M-1 named. §0.5 still has two bullets both headed "Chapter 20" (one is the milestone table, Ch. 19), still says "Chapters 08–12 are … assets, save/localization" (assets is Ch. 13, save is Ch. 16; particles Ch. 10 omitted), and omits Chapters 13–16, 19, 21–23 entirely. ~30 wrong pointers remain in the body (§4). The M-1 acceptance test (`grep` for Chapter 13–24 pointers to wrong files) **fails**. |
| M-2 | Repair the action-plan dependency graph into a DAG; split Task 15 into 15a/15b | **Partial** | "Blocked by" graph is clean: no cycles, no backwards edges, no self-references (verified by script over all 43 issues). Task 15 is split. But the "Blocks" field contradicts "Blocked by" in **20 places**, including one outright backwards edge (Issue 24 "Blocks: Issue 22", §9). The front matter also mislabels the split as "15a/15b" — assets are Chapter 13 / Phase 11, so it should read 13a/13b (or 11a/11b). |
| M-3 | Fix editor/UI ordering: ui-minimal into Phase 3, or editor after Phase 7; remove the "earliest usable widgets… placeholder" sentence | **Partial** | The decision paragraph was added (first §4.2, line 588: ui-minimal ships in Phase 3). But the exact sentence M-3 required deleted survives **verbatim** in the second §4.2 (line ~604): "the editor uses the earliest usable UI widgets, with a note in the code where a widget is a placeholder". There are now **two sections both numbered §4.2**, and the second also says "Phases 3 and 7 overlap", contradicting the first. |
| M-4 | Correct hallucination list H1–H15 and H34–H35 in place | **Partial, with a new error** | Most items are corrected (LuaJ 3.0.2, dyn4j 6.0.0, 26.565°, sunrise 08:46, instancing 3.1 — all web-verified, §6). But the SPA "correction" is itself wrong: front matter line 20 claims "SPA (NREL, ±0.0027°)"; the NREL SPA accuracy is **±0.0003°** (§6.2). The jolt-jni "correction" names coordinates `com.github.stephengold:jolt-jni-*` (line 2104) — no such artifact exists (§6.2). The H-numbers themselves (H1–H38) are never defined in the plan, so a reader holding only this file cannot check any of them (§5, item C-27). |
| M-5 | Reconcile the UE5 position; delete PSNR/SSIM/ΔE* pass thresholds and the blind A/B | **Partial** | Chapter 20 §20.1 is now honest (thresholds "not fixed until the first measurement exists"; blind A/B deleted and replaced by a labelled qualitative review). But §3.6 still states the thresholds as pass criteria (items 1, 2, 4, 6: "ΔE* ≤ 5", "within 2 px", "≥ 50%", "≥ 60 fps / ≤ 200 draw calls"); §20.3's header says acceptance criteria "**all must hold**" while F1/F3/F5 have no threshold, and its closing paragraph says "the tolerances above are **fixed**"; and risk R10 (line 2085) still lists "blind A/B review" as a mitigation. Three mutually inconsistent positions remain. |
| M-6 | Decide OpenGL 3.2 vs 3.3 once, in Chapter 00 | **Applied, with labelling slips** | §0.2.3 (line 69) correctly states the existing triangle is OpenGL 3.2-era (`#version 150 core`) and 3.3 is a Phase 2 decision, with the hardware consequence stated. But the plan still calls the current triangle "OpenGL 3.3 core-profile" in §0.1/§0.2 and line 73, and lists "OpenGL 3.3 core" among already-verified starting facts in the Chapter 03 grounding note (line 443), Chapter 20 (line 1778) and §24.5 item 6 (line 1985). Also "OpenGL 3.3/3.3" typo at lines 1820 and 2089. |
| M-7 | Re-scope the milestone table: size classes + relative order, or weeks with a stated multiplier and a named re-estimate artefact | **Partial** | Weeks are retained as "original indicative estimates" with re-estimation in `docs/estimates.md` owned by ACTION_PLAN Issue 35 — that satisfies the "or" branch. But: the table lists M9/M10/M14 as size class "L" with **no numbers**, while line 1755 assigns them 9/10/10 weekends from nowhere; **M12 is "Review point, no work block" yet counts 8 weekends** in the sum; and the 4–7 year claim implies a cadence of roughly one focused weekend every 2–4 weeks that is **never stated** (93 weekends at one per week is ~1.8 years). And the stale "301 points" is still at line 1755. |
| M-8 | Name library versions and spikes (LuaJ, jolt-jni, dyn4j, logging, JSON, solar algorithm, projection library, KTX2, BC7/ASTC gates) | **Partial** | LuaJ 3.0.2, jolt-jni 8.0.0, dyn4j 6.0.0 are named (jolt-jni coordinates wrong, §6.2). But logging/JSON versions are **not** pinned — §24.5 item 6a says "name versions in ADR 0001/0002, or Phase 0 acceptance criterion 6 is unverifiable", i.e. the requirement was deferred, not met. The **projection library is never named** anywhere (Chapter 22 says only "a named, tested function"). KTX2 is honestly left as to-verify. |
| M-9 | Complete §24.5 and add label (d); apply (d) to every budget, threshold, density and indicative number | **Partial** | §24.5 is complete and honest (items 1–6a), and (d) is defined (§24.4a) and used correctly in Chapters 12, 17, 23. But the front-matter claim that (d) is "applied to budgets, thresholds, densities and indicative numbers **throughout**" is false for Chapters 01–08: a grep of lines 1–1016 finds **zero** inline "(d)" labels outside the front matter and the Chapter 00 grounding note. Unlabelled (d) numbers there include the §1.2.2 speed budgets, §3.3.4 draw-call/CPU/GPU budgets, §3.3.2 polygon offset 2.0/4.0, §3.2.4 anisotropy 8×, §3.3.3 fog density 0.02, §4.5 undo depth 100 / autosave 5 min, §5.4 32 sources and ducking numbers, §6.5 dead zone 0.15, §7.3 the whole preset table, §7.9 3-second benchmark. (d) numbers also still leak into acceptance criteria (§5, item C-28). |
| M-10 | One canonical asset-id rule in Ch. 13; specify `RenderBackend` in Ch. 03 | **Applied in form, contradicted in body** | §13.1a states the rule (path-relative; prefixed forms are built-in ids only) and §3.1a specifies `RenderBackend`. But §13.1a is contradicted by §13.2 (which gives `audio:sfx/footstep-01.wav` as a *file* asset id while §13.1a lists `audio:sfx/…` among *built-in* forms), by §13.3 (missing UVs → zero UVs with a WARN, vs §13.1a's named error), and by §13.6 (heading says texture compression's "full detail in Chapter 14", vs §13.1a's "owned by Chapter 13"). |
| M-11 | Rewrite the action plan to the 10-field GitHub issue template with Fibonacci points | **Applied in structure; content defects remain** | All 43 issues have all 10 fields, in order, non-empty; all points are Fibonacci (1–21, none above 21); arithmetic recomputes exactly (442 / 146 / 296 / 12 / 454 — §9.1). But Issue 43 is a fifth `type:spike` counted inside the "spike-free" totals; Issue 24 has a backwards "Blocks" edge; 20 "Blocks"/"Blocked by" mismatches; an invented "Phase 15"; `phase-14` used as an unexplained catch-all; and several acceptance criteria are vague or unpassable as written (§9). |

**Score: 0 of 11 fully applied without residue; 8 partial; 1 not applied (M-1); 2 applied in form but contradicted in the body (M-10, M-11).** The pattern is consistent: the merger added corrective text and left the original text in place. §5 lists every resulting contradiction.

---

## 4. Cross-reference audit — wrong pointers surviving in the final plan

Checked against the canonical map (§2). "Must-fix" means a reader following the pointer lands
in the wrong chapter and is misled; "Should-fix" means imprecise or unowned.

### 4.1 ENGINE_PLAN.md — wrong chapter pointers

| # | Location | As written | Correct target |
|---|---|---|---|
| X-1 | §0.5, lines 163, 166–167 | "Chapters 08–12 are … UI, physics, animation, scripting, assets, save/localization"; **two** bullets both headed "Chapter 20" (milestone table; UE5) | Assets is **Ch. 13**, save/localisation is **Ch. 16**; particles **Ch. 10** is omitted entirely. Milestone table is **Ch. 19**; UE5 is Ch. 20. Delete one Ch-20 bullet, fix the other to Ch. 19. Chapters 13–16, 19, 21–23 are not covered by the guide at all. |
| X-2 | §0.3.3, line 123 | "Chapter 16 separates, feature by feature, what is realistic in Java/LWJGL… Read Chapter 16 before judging any rendering chapter" | The realism calibration is **Ch. 20** (§20.5). Ch. 16 is Save/Localisation. |
| X-3 | §1.2.6, line 244 | "…saves (Chapter 12) will all use this library" | Saves are **Ch. 16**; Ch. 12 is Scripting. |
| X-4 | §2.3.2 table, line 341 | "`Animator` \| See Chapter 09 \| Phase 9" | Animation is **Ch. 11** (Phase 9 is right, chapter is wrong — a copy error from the `Rigidbody` row above it). |
| X-5 | §3.9, line 569 | "No Nanite-style virtualised geometry (long-term research, Chapter 16)" | **Ch. 20** (UE5 experience definition / long-term research). |
| X-6 | §3.10, line 574 | Shader hot-reload "(Chapter 11)" | Asset pipeline, **Ch. 13**. Ch. 11 is Animation. |
| X-7 | §4.10, line 665 | "no animation timeline in the editor (Chapter 13), no material editor (Chapter 19…)" | Timeline → **Ch. 11**. Material editor → **no chapter owns one**; name Ch. 03 or delete the pointer. (Also in the same line: "terrain/vegetation are Chapters 21–22" at line 1429 — vegetation is **Ch. 23**.) |
| X-8 | §5.7, line 723 | "adding [an MP3 decoder] is a Chapter 11 decision" | **Ch. 13** (asset pipeline) or a Phase 4 decision. Ch. 11 is Animation. |
| X-9 | §6.1, line 762 | Touch screen "(later, Chapter 17)" | **Ch. 18** (Android/publishing) — which §6.9 itself correctly cites. Ch. 17 is Profiling. |
| X-10 | §7.6 line 915; §7.11 line 937; §8.7 line 996 | Language "(Chapter 15)"; colour-blind modes "(those are Chapter 15, accessibility)"; "Chapter 15 fills in the full [i18n] system" | All three are **Ch. 16**. Ch. 15 is Camera Modes. Three instances of the same wrong pointer. |
| X-11 | §4.8 (worked example, step 4) | "`PlayerStart` … (Chapter 08 wires it up…)" | Player spawn is input/camera/gameplay (**Ch. 06 / Ch. 15**), not the UI system (Ch. 08). |
| X-12 | §10.1, line 1114 | "Phase 10 (in the phase order this is the second half of Phase 8)" | Phase 10 is Scripting (Ch. 12). Particles is **Phase 8B** per the chapter heading and the Ch. 00 map. |
| X-13 | §10.6, line 1177 | PHYSICS_WORLD collision "against the physics world, Chapter 10" | Self-reference; physics is **Ch. 09**. |
| X-14 | §11.4, line 1251 | "ragdoll is Chapter 11's Jolt work" | Self-reference; Jolt/physics is **Ch. 09** / Phase 8B. |
| X-15 | §14.2, line 1442 | "imported as glTF (Chapter 17)" | glTF import is **Ch. 13**. Ch. 17 is Profiling. |
| X-16 | §14.8, line 1500 | "at build time (Chapter 17)… the build/publish pipeline (Chapter 17)" | Packaging/publishing is **Ch. 18** (twice). §13.6 correctly says Ch. 18. |
| X-17 | §17.3, line 1655 | Budget table: "Physics (100 dynamics, Chapter 11)" | Physics is **Ch. 09**; Ch. 11 is Animation (correctly cited on the next line). |
| X-18 | §17.5, line 1674 | "Save/load tests (Chapter 20)"; "the editor's house test (Chapter 18)" | Save/load is **Ch. 16**. The house test is **Ch. 14 §14.9**. (§14.2a, line 1446, compounds this by saying the house test is "owned by the release checklist (Chapter 17)".) |
| X-19 | §18.2, line 1695 | "The Windows build is the first to be automated in CI (Chapter 18)" | Self-reference; CI is **Ch. 17**. |
| X-20 | §18.3, line 1703 | "assets compressed for Android (ASTC/ETC2, Chapter 18)" | Self-reference; compression is **Ch. 14 §14.8 / Ch. 13**. |
| X-21 | §0.6, line 174 | "(a SketchUp-like modeller is Chapter 14, stretch — see §0.6 note)" | There is no separate "§0.6 note" — a self-reference to nothing. Delete "see §0.6 note". |
| X-22 | §5.5, line 715 | Occlusion "documented as a Phase 13 stretch goal" | Phase 13 / Ch. 17 is Profiling/Testing. Occlusion needs physics raycasts (Ch. 09) + an EFX low-pass; no chapter owns it. Assign it or drop the phase label. (Should-fix.) |
| X-23 | §8.1a, line 950 | "`GameState` gains `CUTSCENE` in Chapter 11" | Substance is right (Ch. 11 §11.4 discusses CUTSCENE), but the pointer is to the wrong owner: the state machine is Ch. 08's, extended in Phase 9. Reword to "in Phase 9 (Chapter 11 §11.4)". (Should-fix.) |
| X-24 | Front matter, line 18 (M-2) | "asset pipeline split 15a (early) / 15b (late)" | Assets are Ch. 13 / Phase 11. Should read **13a/13b** (or 11a/11b). |
| X-25 | Ch. 13 map entry (Ch. 00) | "Phase 11 (11a early, 11b late)" | Chapter 13 never defines 11a/11b. Define the split or delete it from the map. (Should-fix.) |

Pointers spot-checked and found **correct** (for balance): Ch. 02→Ch. 13 prefabs (§2.8);
Ch. 03→Ch. 20 fidelity (§3.5, §3.6); Ch. 03→Ch. 17 profiler/hardware (§3.3.4, §7.3);
Ch. 04→Ch. 13 thumbnails/asset watcher (§4.2 note); Ch. 06→Ch. 18 touch (§6.9);
Ch. 08→Ch. 03 SDF (§8.7); Ch. 08→Ch. 12 node graph (§8.2); Ch. 15 §15.4a →
Ch. 03 §3.2.1 (see Appendix A — this pointer is correct; §3.2.1 exists at line 455).

### 4.2 ACTION_PLAN.md — wrong pointers

| # | Location | As written | Correct target |
|---|---|---|---|
| A-1 | Issue 43 title/labels | "[Phase 15]" / `phase-15` | Phases are 0–14 only; iOS is Ch. 18 §18.4, **Phase 14**. Rename to Phase 14, or add a Phase 15 to the plan map and justify it. (Should-fix.) |
| A-2 | Issues 18–19, 41–42 labels | `phase-14` | Ch. 15 (cameras) has no phase in the map (M5/M10); Ch. 20 (fidelity) is the M12 gated review, not Phase 14. Either give honest phase/milestone labels or state in the header that `phase-14` is a deliberate catch-all for post-Phase-13 work — and then Issue 18's own "moved earlier — right after input" claim needs reconciling with a publishing-phase label. (Should-fix.) |
| A-3 | Issue 19 Scope | "cutaway tools (ROOF tag fade — **Chapter 09 layer 6**, …)" | Ch. 09 numbers no layer 6 (its list is 0 Default, 1 Player, 2 Enemy, 3 Trigger, 4 World, 5 Pickup, …). "Layer 6 = ROOF" is defined only inside the action plan itself, in the **later** Issue 20 ("layer 6 ROOF is a cutaway tag, not a collision layer") — which is not in Issue 19's "Blocked by" (18, 11). Cite Ch. 15's cutaway section / Issue 20, and define the ROOF layer in an issue that precedes Issue 19. (Should-fix.) |
| A-4 | Issue 28 AC | "the indicative azimuth/elevation ranges **formerly printed in §21.7 are deleted**" | Only the June 06:00 row's numbers are marked deleted in §21.7; the noon-June row still prints azimuth ~175–185° / elevation ~55–60°, and the 23:00 rows still print numeric ranges. Delete the remaining ranges in §21.7, or soften Issue 28's AC to the rows actually deleted. Also: Issue 28 never names Glasgow/lat-long, though §21.7's tests are Glasgow-specific (55.86° N, 4.25° W). (Should-fix.) |
| A-5 | Issue 09 Context | IBL split-out "(recommended, H36)" | ENGINE_PLAN Ch. 03 records H36 as splitting IBL into **sub-phase 2B-ii with its own acceptance test within Issue 09**, not as recommending a separate issue. And Issue 09's Scope promises "split-sum IBL (sub-phase 2B-ii…, own acceptance test)", yet its Acceptance Criteria contain **no IBL-specific bullet at all**. Correct the parenthetical and add the promised 2B-ii AC bullet — or take the split (13 + new 8-point IBL issue) the Context itself suggests. (Should-fix.) |
| A-6 | Issue 41 labels | `needs-spike` with no spike in "Blocked by" (08, 09, 10, 34) | Which spike? Name it and add the dependency, or drop the label. (Should-fix.) |


---

## 5. The merge pattern — corrections added, originals not edited

This is the single most important finding of this review, because it explains §3 and §4.
The first review's fixes were applied by **inserting a new "corrected" subsection next to the
original text** (`§10.2a`, `§12.2`-corrected, `§13.1a`, `§14.2a`, `§16.2a`, `§17.2a`, `§20.1`,
the first §4.2) **without editing the original paragraph**. The plan now contradicts itself
in place. Every row below is a Must-fix: delete one side or edit the original to match the
correction. (Line numbers are ENGINE_PLAN.md unless stated.)

| # | Correction (new text) | Original (still present) | Fix |
|---|---|---|---|
| C-1 | §4.2 (first, line 588, M-3): ui-minimal ships in Phase 3; the sentence "uses the earliest usable widgets, with a note in the code where a widget is a placeholder" is **deleted** | Second §4.2 (line ~604): "the editor uses the earliest usable UI widgets, with a note in the code where a widget is a placeholder" — verbatim; also "Phases 3 and 7 overlap" | Delete the second §4.2's paragraph; renumber the second §4.2 (duplicate heading). Also: ui-minimal is currently only a parenthetical list (button, slider, label, panel, text field) with no API sketch, no package, no tests of its own — yet the whole editor is built on it. Define it properly. |
| C-2 | §12.2 (line 1294): generalise `Game.lanternsCollected()` / `collectLantern` to `Game.setFlag` / `Game.getFlag`; keep lantern counting in `game.lua` | §12.3 API table, the `lantern.lua` example, `door.lua` and `game.lua` **still use `lanternsCollected` / `collectLantern`** as engine API | Apply the rename everywhere, or revert §12.2. Also: there are **two sections both numbered §12.2** (line 1294 "corrected (H1/H2)" and line 1298 "the decision, with alternatives"), and the Lua row's Pros cell is garbled/duplicated ("Lua's proven use in games (World of Warcraft uses Lua in C; Luau is…)" nested twice). Renumber to §12.2/§12.2a and clean the cell. |
| C-3 | §13.1a (line 1390): missing UVs on a mesh with a *textured* material is a **named error, not a WARN with zero UVs** | §13.3 importer table still says "missing UVs → zero UVs with a WARN" | Edit §13.3 to the §13.1a rule. |
| C-4 | §13.1a: ids are path-relative; prefixed forms are **built-in ids only** — and it promises one table of built-in ids | §13.2 gives `audio:sfx/footstep-01.wav` as an example of a **file** asset id, while §13.1a lists `audio:sfx/…` among the **built-in** forms | Publish the one table of built-in ids §13.1a promises; make §13.2's example `audio/sfx/footstep-01.wav` (path-relative). As written, `audio:sfx/x` is unresolvably both. |
| C-5 | §13.1a: "texture compression is **owned by Chapter 13**… not described in three places that disagree" | §13.6 heading (line 1417): "Textures in the pipeline… (summary; **full detail in Chapter 14**)" | One owner, one pointer: compression detail lives in §13.6; §14.8 references it. |
| C-6 | §14.2a (line 1446): Y-up convention X-red / Y-green(up) / Z-blue; "the old 'Up = blue/Z' mapping is **deleted**" | §14.3 Move tool (line 1458) still says "Up = blue/Z, Left = green/Y, Right = red/X" | Change §14.3 to the engine convention (Up = green/Y). |
| C-7 | §11.4: "two-bone leg IK is **CUT**… (Two-bone IK is not the fix in this plan; it was cut.)" | §11.9: "No IK (**beyond the named two-bone stretch goal**)" | Delete one; if cut, delete from §11.9. |
| C-8 | §16.2a (line 1594): the save's "random seed state" is **deleted** unless Ch. 09 defines a serialisation format (it doesn't) | §16.2 (line 1590) still lists "the random seed state for deterministic systems" in the save contents, and §16.6 (line 1621) unit test still asserts "save round-trip… **including the seed**" | Delete the seed from §16.2 and §16.6. |
| C-9 | §16.2a: the 100% translation-coverage CI gate applies on **release branches / milestone tags only** | §16.3: the coverage task "runs in CI and **fails the build** if coverage drops below 100%" — unqualified | Qualify §16.3 with the §16.2a scope. |
| C-10 | §16.2a: colour-blind modes are **one** implementation — a post-process colour filter, "not a filter *and* a per-icon recolour" | §16.5 table says "filters on the HUD lantern icons and on the shadow's colour", which reads as per-element recolour | Rewrite the §16.5 row as a single post-process filter (+ shape/caption redundancy, already stated). |
| C-11 | §10.2a: "The PHYSICS_WORLD collision mode is **capped to a named particle count or deleted**" | §10.6 still ships it with only a per-particle cap ("one query per particle per frame") and no named count | Name the count in §10.6 or delete the mode. |
| C-12 | §3.1a vs §3.10 (line 577): **HDR fallback deleted** — "RGBA16F renderability is universal on 3.3 hardware" | §3.10: "HDR framebuffer unsupported: fall back to an LDR framebuffer with tone mapping disabled and a WARN" | One must go. The §3.1a "universal on 3.3 hardware" claim is also **unverified** — presented as fact with no (c) label and no citation. |
| C-13 | §3.1a: over-budget lights are "a *load error in the editor*, not a silent runtime cut of 'the first N in scene order'" | §3.3.1 (line 525): "The renderer logs a WARN … and renders the first N lights in scene order" | Pick one rule and delete the other. Also §3.3.1's budget "1 directional + 4 point/spot with shadows + 16 lights total" is ambiguous: is 16 the total including the 5 shadowed lights, or 16 additional? |
| C-14 | §3.1a: "decided — point lights are documented as non-shadowing in Phase 2 (the budgeted point-shadow maps are cut, not 'only if time permits')" | §3.3.2: "point uses a cube map in 2B only if time permits — otherwise point lights do not cast shadows" | Delete the "only if time permits" clause. Related: §3.1a splits IBL into 2B-ii with prefiltered specular "may be deferred to Phase 13", but §3.3.3 presents IBL as the Phase 2 minimum and §3.8 acceptance requires "IBL probes" — if deferred, Phase 2 cannot pass its own acceptance criteria. State which is true. |
| C-15 | §20.1: "thresholds are **not fixed until the first measurement exists**" | §20.3 header: acceptance criteria for 'match' "(**all must hold**)" — but F1/F3/F5 explicitly have **no pass threshold**, so "all must hold" is untestable for 3 of 7 criteria; F2 (2 px), F4 (≥50%), F6 (≥60 fps, ≤200 draw calls) **do** carry thresholds; and the closing paragraph says "the tolerances above are **fixed**, and changing one requires an ADR" | Restate §20.3 as: F1/F3/F5 diagnostics only; F2/F4/F6 provisional targets pending first measurement; delete "tolerances are fixed" until baselined. |
| C-16 | §24.5: UE5 tone mapping is "ACES-*approximating*, **not bit-identical**" (H11) | §20.3: UE5 and engine renders use "the same exposure and tone-mapping curve — **ACES filmic in both**" | Change §20.3 to "ACES-approximating in both, not bit-identical". |
| C-17 | §14.2a: push/pull that cuts a hole **is a Boolean operation** and the geometry engine (B-rep/CSG) is a named spike | §24.2 glossary (line 2050): "BSP / CSG — (Not used)… the modeller uses face-based push/pull, **not CSG**" | Fix the glossary: hole-cutting push/pull *is* a Boolean/CSG operation; the spike is to name the kernel. (Also §5, C-26: line 1446 says "the geometry engine underneath (B-rep kernel / CSG library / algorithm) is a named spike in ACTION_PLAN issue 16" — Issue 16 is "[Phase 6] Video settings". No standalone B-rep/CSG spike exists; the spike is only a checklist item inside Issue 25 (14A). Fix the pointer.) |
| C-18 | §15.2: `Camera.setMode(...)` is "**added to the Lua API, Chapter 12**" | §12.3: its table is "**the complete list for Phase 10 — nothing else is exposed**" and contains **no `Camera` namespace** | Add `Camera` to §12.3 or delete the promise in §15.2. (Same pattern in ACTION_PLAN Issue 18: "Lua `Camera.setMode`" appears before Scripting (Issue 24) exists — §9, A-7.) |
| C-19 | §17.2a: until `docs/reference-hardware.md` exists, **every performance budget is (d)** and "**CI does not fail on it**" | §17.4: the performance job "**fails the build**" on regression beyond 10% tolerance; §17.7 acceptance: "budgets hold" | Make §17.4 a trend-only job until the reference hardware is named and budgets re-baselined, per §17.2a. |
| C-20 | §20.1 / front matter M-5: blind A/B **deleted**, replaced by a labelled qualitative review (≥10 reviewers) | Risk R10 mitigation (line 2085) still lists "blind A/B review" | Delete from R10. |
| C-21 | §2.8 (decided after review): duplicate names — **loader errors, editor de-duplicates** with " (2)", " (3)" | §2.3.2 table: duplicates get " (2)", " (3)" (implies runtime de-duplication); §2.4.1: duplicate names are load errors; §2.9 bullet: "the editor (later) and the loader (now) de-duplicate with ` (2)`; the loader treats a duplicate name in the file as an error" — self-contradictory *within one bullet* | Apply the §2.8 decided rule verbatim to §2.3.2 and §2.9 and delete the contradictory sentences. |
| C-22 | §3.6 (items 3, 5) converted to diagnostics-only | §3.6 items 1, 2, 4, 6 still read as pass thresholds: "ΔE* ≤ 5 per sphere", "shadow edge within 2 px", "≥ 50% [aliasing] reduction", "≥ 60 fps … ≤ 200 draw calls" | Convert 1/2/4/6 to diagnostics (with the calibration note) or withdraw M-5. Note §3.8 then says fidelity numbers must be "measured and recorded (even if the first measurement misses the target)" — the right stance, but it conflicts with §3.6 reading as pass thresholds. |
| C-23 | Ch. 00 grounding note (line 69): "§0.2 was **not re-verified** against the repo in this pass: record the commit hash and date when Phase 0 starts" | §0.2's own intro: "Everything in this section was verified on the `main` branch" | Both cannot stand. The grounding note is the honest one — keep it, delete/reword the §0.2 claim, and record the commit hash as instructed. |
| C-24 | §0.2.3: audio threading "decided in Phase 4 — not 'or the main thread, decide once' left open" | §5.3 (line 703): "OpenAL calls happen on one dedicated audio thread (or the main thread, if the driver requires it — decide once, document it … but the engine still funnels all audio work through `AudioManager.update()` on the main thread plus a short-lived decode thread" — three models in one paragraph | Decide one model (e.g. dedicated audio thread owning all AL calls; `update()` enqueues commands) and delete the alternatives. |
| C-25 | §18.2a (line 1699): MSI is **deferred to the first public release** | §18.2 (line 1695): the installer produces **both** ZIP and MSI; §18.5 (line 1719) defines `./gradlew packageWindows` as "(ZIP + MSI)" | Pick one: make `packageWindows` ZIP-only in Phase 14, MSI a separate task/gate. (Same contradiction in ACTION_PLAN Issue 36: title promises "ZIP + MSI" while Scope defers MSI and lists it in both Scope and Out-of-scope; its AC covers only the ZIP — and a ZIP is not normally "installed/uninstalled".) |
| C-26 | §14.2a: "the geometry engine underneath … is a named spike in ACTION_PLAN issue 16" | ACTION_PLAN Issue 16 is "[Phase 6] Video settings". No standalone B-rep/CSG spike exists; the spike is only a checklist item inside Issue 25 (14A) | Fix the pointer, and decide: either create the standalone spike issue or stop calling it "a named spike in ACTION_PLAN". |
| C-27 | §24.5 item 6a (line 2104): cites "H1–H38", "§2.8a/b/c", "H13", "H21", "H37" | **None of these identifiers is defined anywhere in the plan document.** There is no H-definition table; §2.8 is "What Phase 1 deliberately does NOT do" (line 424) — there are no §2.8a/b/c. (The front-matter line 29 summarises H16–H33 topics without defining each number.) | Replace each H-reference with a plain-language description, or add a definitions table. The substantive gap: "32-bone cap (H21)" has no justification anywhere in the plan (Ch. 11 §11.4 says only "(see correction above)" — there is no correction above). State the justification (uniform-array size) or delete the cap. |

### 5.1 (c)/(d) items leaking into acceptance criteria

The (d) label is a genuine improvement where used — but (d) numbers are still the test oracle
in five places. Each is a Must-fix where a CI gate is involved, Should-fix elsewhere:

- **Ch. 17 §17.2a vs §17.4/§17.7** (Must-fix): see C-19 above.
- **Ch. 23 §23.2 vs §23.6:** §23.2 honestly banners all densities/sizes as **(d) unmeasured
  placeholders** — but §23.6's integration test asserts "tree count is within 20% of the
  expected density × area", i.e. a (d) number is the test oracle, and acceptance says "the
  counts hold". The test must use a fixed, named test density, not the placeholder table.
- **Ch. 12 §12.5/§12.8:** §12.2 labels all §12.5 budgets (1 ms/script, 5 ms total,
  1,000-key cap, 100,000 instructions) as **(d) placeholders**, and the instruction limit
  itself is a spike — yet §12.8 tests "instruction-limit abort (an infinite loop is stopped
  within the frame budget)" as acceptance. Gate that test on the spike passing.
- **Ch. 09 §9.8 / Ch. 10 §10.9 / Ch. 11 §11.5:** budget tables are presented as
  decision-grade ("If the custom engine exceeds these budgets… that is the trigger to bring
  Phase 8B (Jolt) forward — the budget, not enthusiasm, decides"), but per §17.2a/§24.4a
  they are (d) until re-baselined on real hardware. Label each budget table (d) inline.
- **Ch. 23 §23.5/§23.6:** "10,000 trees + 100,000 grass blades ≤ 3 ms GPU" is a (d)
  budget; acceptance "budgets hold" treats it as measured. Same fix.
- **Ch. 16 §16.6:** the save round-trip test asserts the seed (see C-8) — a deleted (c)
  item leaking into a test.

---

## 6. Hallucination hunt

### 6.1 Verified correct (web-checked 29 Nov 2026, or verified by inspection)

| Claim | Verification |
|---|---|
| LuaJ 3.0.2 (March 2019) implements Lua 5.2 only; debug-hook support exists | Confirmed (LuaJ docs: 3.0.x supports Lua 5.2.x; release notes discuss errors/yielding in debug hooks). The instruction-limit spike is plausible, not proven — the plan is right to label it a spike. Corroboration: a LuaJ fork notes building 3.0.2 with modern Ant/JDK 8+ "seems no longer possible", matching the plan's "build reported broken" warning. |
| dyn4j 6.0.0, "actively maintained, 2024–2026 releases" | Confirmed: GitHub releases v6.0.0 (17 July 2026) and v5.0.2 (16 Mar 2024); `org.dyn4j:dyn4j:6.0.0` on Maven Central. Caveat: dyn4j.org itself still displays 5.0.2 as latest — verify the version on Maven Central at implementation time, not on the website. |
| jolt-jni 8.0.0 by Stephen Gold, Maven Central, Java 11+, Android AARs | Version confirmed; **coordinates wrong** — see §6.2. |
| Glasgow sunrise 21 Dec 2026, 08:46; 55.86° N, −4.25° W | Confirmed (multiple sources give 08:46; one gives 08:45 — 1-minute rounding/location difference; actual coordinates 55.864, −4.252). |
| imgui-java (SpaiR/imgui-java, JNI Dear ImGui binding with LWJGL3 backend and docking) exists | Confirmed. |
| LWJGL 3.4.1 exists (3 Feb 2026, bundles GLFW 3.4) | Confirmed. |
| `glDrawArraysInstanced` core since OpenGL 3.1 | Confirmed. Nuance: per-instance attributes via `glVertexAttribDivisor` are core only since **3.3** (`ARB_instanced_arrays`) — the plan should name the divisor, not just the draw call (§7, N-7). |
| BC7 needs `ARB_texture_compression_bptc`, core in OpenGL 4.2; BC3 fallback | Confirmed. |
| GLSL `#version 150` = OpenGL 3.2, `#version 330` = OpenGL 3.3 | Confirmed. |
| Isometric angle `arcsin(tan 30°) = 35.264°`; dimetric `arctan(1/2) = 26.565°` | Correct by inspection. |
| Restitution 0.5 from 1 m rebounds to ~0.25 m (`e²h`); 16-bit heightmap over 4 km ≈ 6.1 cm precision; compute shaders need OpenGL 4.3; instancing core since 3.1; transform feedback since 3.0 | Correct by inspection. |
| SRTM ~30 m / 90 m; OSM ODbL + attribution | Correct, and honestly labelled to-verify. |
| SketchUp tool conventions (L/R/C/A/P/M/Q/S/E/T/B, left-to-right vs right-to-left selection, tape-measure resize) | Accurate SketchUp behaviour. |
| Jolt used by Horizon Forbidden West | Correct. |
| `GL_SRGB8_ALPHA8`, `glGenerateMipmap`, `glfwGetVideoModes`, `glfwSetWindowMonitor`, `glfwSwapInterval`, `AL_INVERSE_DISTANCE_CLAMPED`, split-sum/IBL citing Karis 2013, Cook-Torrance GGX/Schlick/Smith set | All real names/concepts — no invented API found in Chapters 00–08. |
| PBR transform test (§2.6): parent (1,0,0) rotated 90° about Y, child local (1,0,0) → world (1,0,−1) | Hand-checked, correct. |

**Not verified by this review** (all correctly labelled (c) in the plan, so they are gaps, not
hallucinations): JBullet's last-activity date; the exact `.skp`/SketchUp-export position in the
user's SketchUp version; KTX2/LWJGL loader absence; GraalVM/LWJGL iOS support.

### 6.2 Wrong — including two new errors introduced by the fixes

| # | Location | Error | Fix |
|---|---|---|---|
| H-1 Must-fix | Front matter, line 20 (M-4) | "SPA (NREL, **±0.0027°**)" | The NREL Solar Position Algorithm (Reda & Andreas 2004, NREL/TP-560-34302) accuracy is **±0.0003°** (verified: NREL, solarposition.org, docs.rs). ±0.0027° belongs to a different algorithm in a comparison paper. Fix to ±0.0003° or drop the number. The wrong figure appears only in the front matter, not in Chapter 21 itself — the fix introduced the error. |
| H-2 Must-fix | Ch. 09 §9.2; §24.5 item 6a (line 2104) | jolt-jni coordinates `com.github.stephengold:jolt-jni-*` 8.0.0 | **No single artifact `jolt-jni-*` exists.** The author's own docs (stephengold.github.io) use per-platform JVM libraries (`jolt-jni-Windows64`, `jolt-jni-Linux64`, `jolt-jni-Android`, … — 8 interchangeable desktop JVM artifact names) plus separate native libraries with classifiers (e.g. `DebugSp`; Android AARs use classifier `SpDebug`). The wildcard as written **will not resolve** in Gradle/Maven. List the exact artifacts per platform, with the native-library classifier scheme. (Verified by web search 29 Nov 2026; independently confirmed by the coordinator.) |
| H-3 Should-fix | §5.5, line 715 | "doubling distance roughly **quarters** intensity" for `AL_INVERSE_DISTANCE_CLAMPED` | The spec formula (verified) is gain = `ref / (ref + rolloff·(d − ref))` — doubling distance roughly **halves gain** (amplitude); *power* quarters, but OpenAL gain is amplitude. Reword to "gain falls approximately as 1/d", and make §5.10's test name the formula, not the prose. |
| H-4 Must-fix | Lines 1820, 2089 | Typo "**OpenGL 3.3/3.3**" | Fix to the intended version pair (3.2/3.3). |
| H-5 Should-fix | §0.2.3, line 97 | "pre-2010-era GPUs / drivers that never shipped 3.3 are out of scope" | Imprecise: OpenGL 3.3 shipped March 2010, and DX10-class GPUs from 2006–07 later received 3.3 drivers. The cutoff is *capability* (GL 3.3-capable hardware/driver), not manufacture year. Reword. |
| H-6 Nice-to-have | §12.2 | "no bitwise operators" (Lua 5.2) | True for Lua 5.2 *operators*, but Lua 5.2 has the `bit32` library — say "no bitwise operators (bit32 library only)". |

---

## 7. New issues the first review missed

### 7.1 Ordering and phase structure

- **N-1 (Must-fix) — Phases 4–6 describe UIs that do not exist yet.** Audio settings "live
  in the settings menu (Chapter 08)" (§5.8), remapping is a "Controls tab" in the settings
  menu (§6.6), and the Video tab is a full UI spec (§7.7) — but the UI system ships in
  **Phase 7**, *after* Audio (Phase 4), Input (Phase 5) and Video Settings (Phase 6). No
  chapter says what the Phase 4–6 interim is (JSON-only editing? ui-minimal?). As written,
  Phase 5 acceptance ("every action is remappable") and Phase 6 acceptance ("every control
  in 7.7 exists") cannot be satisfied in their own phases. State the interim explicitly per
  phase, or move the UI-dependent acceptance to Phase 7.
- **N-2 (Must-fix) — Phase 2 is an all-or-nothing mega-phase.** Camera, five primitives,
  PBR, textures, 3 light types, shadows, fog, procedural sky, IBL/probes, HDR post chain
  (tone mapping, bloom, vignette, FXAA *and* MSAA), sprites, SDF text — with §3.8 acceptance
  requiring *all* of them. The 2A/2B/2C split helps, but there is no per-sub-phase
  acceptance gate, so a stall in e.g. SDF text blocks "Phase 2 done". Split §3.8 into
  2A/2B/2C acceptance lists. This is the single largest solo-developer schedule risk in
  Chapters 00–08.
- **N-3 (Should-fix) — The editor depends on systems that do not exist yet, beyond UI.**
  §4.3 editor fly-camera (WASD + QE, F-focus) needs the Input system (Phase 5); §4.4
  Content Browser "Reimport (Chapter 13)" and the §4.2 thumbnail/asset-watcher note need
  the asset pipeline (Phase 11). The chapter never says what the Phase 3 stand-ins are
  (filesystem listing? no reimport?). Name the stand-in or defer those browser features.
  Related: §4.1's goal ("press Play, walk around") contradicts §4.2's own scope note
  ("Phase 3 Play is a *preview*, not a playable game" — walking arrives in Ch. 06). Fix
  §4.1 to match §4.2.
- **N-4 (Should-fix) — The imgui-java spike is pre-decided.** §8.1a orders an evaluation
  spike (heading says **S-3**, body says **S4** — inconsistent spike IDs; the correct one is
  S4, ACTION_PLAN Issue 04), but §8.2 already decides "immediate-mode … implemented
  in-house in package `ui`" and §8.3 specifies the full in-house widget catalogue. If the
  spike recommended imgui-java, §§8.2–8.3 would be waste. Either make the spike genuinely
  gate §8.2, or delete the spike. Also §8.1a says "cut the widget catalogue to the six
  widgets the menus actually need" while §8.3 ships 11+ widgets — the six are never named.
- **N-5 (Should-fix) — API-convention contradiction.** §8.1a: "`toggle`/`slider` return the
  *new value* — pick one convention … and do not mix both." §8.3's table already mixes
  them: `button` returns click-state (bool), `toggle`/`slider` return the new value. Apply
  the §8.1a rule to the §8.3 table (ImGui-style: all return "changed" bool with value via
  out-param, or all return the new value) and pick one.
- **N-6 (Should-fix) — ADR 0003 is double-booked.** §0.2.3 records threading/allocation/
  JPMS/`jlink` in "ADR 0003"; §1.2.7/§1.5 say Phase 0 writes ADRs for logging, JSON, and
  **test taxonomy** (0001–0003). 0003 cannot be both test taxonomy and threading. Renumber
  one of them.
- **N-7 (Should-fix) — Phase 0 "week" is not a spare-time estimate.** Day 1–5 each deliver
  a full workstream (README + verification, test reorganisation + `TestGlContext` + golden
  discipline, logging, `core.Config` + config files + corrupt-file tests, resource tracker +
  lifecycle doc + ADRs + CI + tag). No hours-per-day is stated, and no chapter in 00–08
  carries a per-phase hour/weekend estimate — so the front matter's "~93 weekends / ~740
  hours" total is **unverifiable from these chapters**. Add per-phase size classes in the
  chapters or stop citing the total as if it derives from them.
- **N-8 (Should-fix) — Chapter 15 phasing is unenforceable.** The Ch. 00 map says cameras
  are "first-person with input (M5), isometric later (M10)", but Chapter 15 is written as
  a single delivery with acceptance demanding **both** playthroughs. Split §15.9
  acceptance by milestone (first-person at M5, isometric + cutaway + A* at M10a).
- **N-9 (Should-fix) — Chapter 13 "Phase 11 (11a early, 11b late)" is undefined** (see
  X-25). Chapter 13 never defines 11a/11b; either define the split or delete it from the
  map. This matters because the asset pipeline is on the critical path of the editor
  (N-3) and of scripting (Ch. 12→13 ordering).

### 7.2 Testability of acceptance criteria

- **N-10 (Should-fix) — Vague / unmeasurable acceptance criteria.** §0.7(2) "a new user
  can … build a level … without reading source code" (no user, no procedure); §1.5(1) "a
  stranger reaches a running triangle in < 15 minutes" (no defined stranger/machine);
  §4.8–4.9 "first-time user, under 10 minutes, no instruction beyond tooltips"; §5.10
  "listen … verify … audible and balanced" (no loudness/balance criterion); §3.6(2) "no
  visible acne or peter-panning (human sign-off)"; §7.8 weak-laptop story as acceptance.
  These are fine as manual checks, but they should be labelled qualitative, not listed
  alongside pass/fail acceptance criteria. Also §7.9 vs §7.10 disagree on the bar: §7.9
  picks the highest preset under **16.6 ms** (60 fps) with a one-preset margin, §7.10
  acceptance requires only **≥ 50 fps** (20 ms) — pick one number.
- **N-11 (Should-fix) — Two unverified claims presented as fact with no (c) label.**
  (a) "OpenAL Soft … is thread-safe for the calls used here" (§5.3, line 703); (b) a key
  "pressed and released between two frames is still seen if GLFW's callback recorded it"
  (§6.2) — this assumes GLFW delivers both edges before the next `glfwPollEvents`, which
  is not established anywhere in the plan and is exactly what §6.7a's press+release test
  depends on. Mark both (c) / spike.
- **N-12 (Should-fix) — sRGB output is specified without its enable step.** §3.4 says
  sRGB output is "handled by the framebuffer's sRGB encoding, not a shader hack" — but
  the plan never says to enable `GL_FRAMEBUFFER_SRGB` or use an sRGB framebuffer format.
  Without that, the tone-mapped output will be double-gamma'd or linear. Add the
  enable/format requirement and a test, or the §3.6 colour acceptance is unachievable as
  specified.
- **N-13 (Nice-to-have) — §6.7a press+release semantics.** Press+release in one frame
  sets *both* `wasPressed` and `wasReleased` true for exactly one frame. That is a
  defensible decision, but its consumer semantics are unstated: a jump system reading
  `wasPressed` will fire for a tap that already ended, while `isDown` is false at frame
  end. Add one sentence stating what edge-triggered consumers must do with a same-frame
  press+release. Similarly §6.6 calls Left-handed a profile while §6.7a says it is "a
  *saved remap*, not a first-class profile" — pick one status.
- **N-14 (Nice-to-have) — Test-task inventory.** §1.2.2 names four test layers
  (unit/integration/smoke/visual) but only three Gradle tasks (`testUnit`,
  `testIntegration`, `testVisual`) — no `testSmoke`. Also the sentence itself is garbled:
  "Add `@Tag…` and Gradle tasks new Gradle tasks to define". Clean up and add the fourth
  task or state smoke runs under `test`.
- **N-15 (Should-fix) — §3.8 "five primitives".** §3.2.2 adds quad, cube, plane, sphere,
  cylinder (five *new*) on top of the existing triangle, i.e. **six** primitives total.
  Clarify "five new primitives (six including the triangle)".

### 7.3 Cross-chapter defects correctly surfaced but left open

- **N-16 (Should-fix) — Ch. 21 §21.5 `wetness`.** "Chapter 03's `Material` has **no
  `wetness` field**; add it to the material format in Chapter 03 or delete this feature"
  — an open cross-chapter defect correctly surfaced; it must be resolved before weather
  work starts, not left as an inline ultimatum.
- **N-17 (Should-fix) — Ch. 11 §11.7 door-pivot rule.** "the mesh's origin is at the
  hinge — a modelling rule from Chapter 14, **enforced by the importer with a WARN**" —
  neither Chapter 14 nor Chapter 13 states this rule. Add it to Ch. 13/14 or delete the
  enforcement claim.
- **N-18 (Should-fix) — Ch. 11 §11.7a timeline/Lua rule.** "a timeline that fires a Lua
  event on scrub must not double-fire — state the rule in the implementation" is an open
  determinism rule; §11.6 claims timelines are deterministic without scoping out scripted
  events. State the rule in §11.6 now.
- **N-19 (Should-fix) — Ch. 22 treeline formula.** `treeline ≈ 2000 − 25 × |latitude − 45|`
  is labelled placeholder/to-tune, which is honest — but it is numerically wrong in the
  direction that matters: at Scotland's latitude (~57°) it gives ~1700 m, above Ben Nevis
  (1345 m), i.e. trees everywhere in Scotland, contradicting §22.7's own test ("the same
  altitude in Scotland is not [Alpine]"). Replace with a sourced treeline dataset or
  delete the formula and keep the rule qualitative.
- **N-20 (Should-fix) — Ch. 09 §9.5 friction.** "The pair with the lower coefficient
  wins" is a nonstandard friction-combination rule (common choices: average, product,
  geometric mean). It is a legitimate design decision, but an implementer will produce
  nonstandard friction; justify it or adopt the geometric mean.
- **N-21 (Should-fix) — Ch. 21 §21.7 numeric assertions.** The June 06:00 row says
  "assert **only** against solar-reference.csv" and "no numeric ranges are asserted in
  this chapter (see H23)" — but the noon row asserts elevation >50° and azimuth within
  10° of south, the June 23:00 row asserts elevation in (−10°, 0°), and both December
  rows assert numeric ranges. Delete the numeric asserts or delete the no-numeric claim.
  (Also A-4: Issue 28 overstates the deletion.)
- **N-22 (Nice-to-have) — Ch. 09 determinism scope.** "Bit-identical positions" should
  be scoped to "same JVM build and binary" — Jolt determinism (§9.2 calls Jolt
  "deterministic") is in fact platform/build-dependent, so the §9.4 test cannot be
  applied unchanged to the Phase 8B Jolt solver.
- **N-23 (Should-fix) — Headphone/speaker toggle (§5.8).** "a toggle that changes the
  distance model slightly (headphone mode: no HRTF feature is promised…)" — the toggle's
  actual effect is never specified, so it is untestable. Either specify the distance-model
  change (numbers) or delete the toggle and keep the honest "no HRTF in Phase 4" note.
- **N-24 (Should-fix) — JBullet example (§1.2.7, line 248).** The front matter says
  "JBullet removed as a candidate (dead since 2010)", yet §1.2.7 still uses JBullet as the
  example of a remembered decision: "why it chose … JBullet over a home-grown 3D solver".
  That reads as if JBullet *was* chosen. Replace the example with the actual Phase 8
  decision (or a neutral example).

---

## 8. Scope and feasibility — solo spare-time developer

### 8.1 Milestones and the 4–7 year claim (Chapter 19)

- **Arithmetic checks out.** The milestone midpoints sum correctly: 1+2.5+7+2.5+7+7+3.5+7+7+9+
  10+3.5+8+5+10+3 = **93 weekends / ~740 h** (93 × 8 h ≈ 744 h). The "301 points" at line
  1755 is the **only** stale figure in ENGINE_PLAN.md — every other count (front matter,
  ACTION_PLAN header and totals) says 296, and the ACTION_PLAN arithmetic recomputes
  exactly (§9.1).
- **Premises do not.** (a) The table lists M9/M10/M14 as size class "L" with no numbers,
  while line 1755 assigns them 9/10/10 weekends from nowhere — put the numeric estimates
  in the table or drop them from the total. (b) **M12 is "Review point, no work block" yet
  counts 8 weekends** in the total. (c) 93 weekends at one weekend per week is ~1.8 years;
  "4–7 years" implies a cadence of roughly one focused weekend every 2–4 weeks, which is
  **never stated**. State the assumed cadence, reconcile M12, and put the numbers in the
  table. (d) The "301 points, ACTION_PLAN" figure is unverifiable inside the plan itself
  (no points system is defined in ENGINE_PLAN.md) — define it or delete it from line 1755.
- **The plan's own mitigations are sound** and should be kept: playable from M5, shippable
  from M6, stop-anywhere design, stretch chapters after Windows ships.

### 8.2 UE5 fidelity bar — mostly honest now

PSNR/SSIM/ΔE* are correctly demoted to diagnostics (F1/F3/F5 in Chapter 20), the
three-reviewer test is correctly deleted, and §20.4 correctly deletes the "beat" thresholds
as gates. What remains dishonest is only the residual in C-15/C-22: the "all must hold"
header, the "tolerances are fixed" paragraph, and §3.6 still reading as pass thresholds.
The honest position (§20.1) is good and should be the only one. One further note: §20.4
says "measure at M6" for the editor, but the editor starts at M4/M13, not M6 — fix the
milestone reference.

### 8.3 iOS/Android — the core text is exemplary; the leaks are in the surrounding chapters

Chapter 18 itself is candid: iOS is a documented no-go for Phase 14 gated on a triangle
spike (M15), Android is a multi-month GLES/lifecycle port, AAB is correctly the Play format
for new apps. But four other places quietly re-promise Android (all Must-fix — qualify each
as "Windows; Android only after the deferred port"):

- §18.5: "first public release is Milestone M6… **Windows + Android closed test**" (the M6
  table says Windows only);
- §18.6: Android acceptance stated unconditionally as Phase 14 acceptance;
- §17.5 release checklist: "the game completes start-to-finish on **Windows and Android**";
- §19.2 M14: "installs it from a store and finishes it on a phone" (the M14 table says
  Android deferred).

### 8.4 Structural risks understated

1. **The modeller's core has no named geometry engine.** §14.2a honestly gates all modeller
   sub-phases on a spike, but the milestone table still dates M9 as if the spike had passed
   — and the spike is not even a standalone issue (see C-26). The Boolean push/pull
   hole-cutting at the heart of the SketchUp-like modeller is the single largest technical
   unknown in the whole plan after the Android/iOS ports, and it is currently a checklist
   item inside Issue 25.
2. **The Android GLES backend + iOS spike are the two largest unknowns and both sit at the
   end** — the right order, but M14's "L" hides a multi-month port behind one letter.
3. **Phase 2 (N-2) is the largest schedule risk in the early plan** — an all-or-nothing
   mega-phase with no per-sub-phase gate.

---

## 9. Action plan assessment (ACTION_PLAN.md)

### 9.1 Arithmetic — VERIFIED in full

Recomputed from the per-issue `### Story Points` values (which agree exactly with the Issue
map table, row for row):

| Set | Count | Sum | Plan claims | Match? |
|---|---|---|---|---|
| All issues 01–43 | 43 | **454** | 454 (442 + 12) | ✅ |
| Spikes S1–S4 (01–04) | 4 | **12** (3+3+3+3) | 12 | ✅ |
| Feature issues 05–43 | 39 | **442** | 442 | ✅ |
| Stretch (labelled `stretch`: 25–27, 28–29, 30–31, 32, 37–40) | 12 | **146** (10×13 + 2×8) | 146 | ✅ |
| Shippable core (05–24, 33–36, 41–43) | 27 | **296** (442 − 146) | 296 | ✅ |

Further checks, all passing: the "Point totals" summation strings (lines 2900–2906) are
term-for-term correct; core + stretch = 27 + 12 = 39 = Issues 05–43, disjoint and exhaustive;
splits arithmetic holds (28 tasks → 39 issues: 06→3 adds 2; 15, 19, 20, 21, 22, 25 each →2
add 1; 27→4 adds 3; total +11); the map "Review ref" column covers 01–28 plus S1–S4 with
no duplicates and no gaps. The **only** occurrence of "301 points" in ACTION_PLAN.md is line
9, where it is explicitly attributed to the first review as the *erroneous* figure being
corrected to 296 (likewise "141" → 146) — correctly handled, not a live error. The
correction's own recomputation (13×3 + 13×2 + 13×2 + 13 + 13+13+8+8 = 146) is also correct.

### 9.2 Story points — Fibonacci: PASS, with one at-cap warning

Every issue's points are in {3, 5, 8, 13, 21}. No non-Fibonacci value, no issue > 21.
**Warning (Issue 09, 21 points):** it sits exactly at the 21 cap and its own Context says
"if IBL is split out (recommended, H36), this becomes 13 and IBL becomes a new 8-point
issue; do not let it grow past 21." The recommended split was not taken (see also A-5 —
the H36 attribution is wrong and the promised IBL acceptance test is missing from its
Acceptance Criteria).

### 9.3 Issue template — PASS on structure; several vague acceptance criteria

- **All 43 issues have all 10 fields, in the stated order, none empty:** Title, Context /
  Goal, Scope, Tasks / Checklist, Acceptance Criteria, Definition of Done, Dependencies,
  Labels, Story Points, Test / Verification Steps (verified programmatically for every issue).
- **But the Definition of Done is byte-identical boilerplate in all 43 issues** (1 distinct
  body). It says "Tests named in Test / Verification pass on a clean checkout" — vacuous
  for Issues 02, 04, 35, 38–43, whose verification steps name no tests (they are
  manual/device steps). It also says "Code merged to `main` via PR, CI green" for Issue 42
  (a `type:docs` report) and Issue 43 (a spike whose own Context defines its DoD as
  "triangle on a real device, or a documented no-go"). Tailor the DoD per issue type
  (spike/docs/device variants). (Nice-to-have.)
- **Vague / unmeasurable acceptance criteria (Should-fix):**
  - Issue 09: "Shadow acne / peter-panning / shimmer checked on the dedicated test
    objects" — "checked" with no threshold or pass/fail rule.
  - Issue 05: "golden tests pass within the documented tolerance (tolerance is a
    placeholder to calibrate on the CI runner, H38)" — no number is documented in the
    issue (ENGINE_PLAN §24.5 records the placeholder as ≤ 4 / 0.1%). Unmeasurable as
    written.
  - Issue 25: "House test (Chapter 14 §14.9) attempted at this stage" — "attempted"
    passes even if the attempt fails; no statement of which parts must succeed.
  - Issue 23: "no foot sliding after stride tuning" — no tolerance (contrast Issue 20,
    which specifies > 1 cm).
  - Issues 10, 20, 21, 31, 32, 34: budget ACs marked "(d) until the reference hardware
    exists" (e.g. Issue 34: "Profiler numbers match an external measurement within 10%
    (unmeasured — (d) until the reference hardware exists)"). The plan is at least
    explicit about the deferral — but as written these AC bullets **cannot pass today**.
    Issue 34's own Scope says "CI does not fail on it", which contradicts having it as
    an acceptance criterion. Reword these as "recorded as diagnostics, no threshold"
    (the wording Issue 09 already uses for fidelity numbers) or make them conditional on
    the hardware existing.

### 9.4 Dependency graph — NO cycles, NO backwards "Blocked by"; "Blocks" is unreliable

- **"Blocked by" graph: clean.** Every "Blocked by" entry points to a lower-numbered issue
  (verified by script over all 43 issues); no self-references; DFS over "Blocked by" edges
  finds **no cycles**. The plan's end-of-file claim ("every 'Blocked by' entry points to a
  lower-numbered issue") is true.
- **"Blocks" field: 20 bidirectional mismatches.** "Blocks" and "Blocked by" are supposed
  to be inverses; they are not. Two patterns: (a) "A Blocks B" but B does not list A in
  "Blocked by" (13 pairs): 07→23, 07→24, 07→25, 07→27, 07→30, 07→32, 07→36; 08→20;
  09→28; 11→18; 14→28; 23→24; **24→22**. (b) "B lists A in Blocked by" but A does not list
  B in "Blocks" (7 pairs): 06 missing 11 and 18; 08 missing 16, 17 and 41; 11 missing 19;
  15 missing 39. Note Issue 07's list is exactly Issue 22's "Blocks" list plus 22 itself
  and 24 — i.e. someone wrote transitive downstream there, while Issue 06's list is *not*
  transitive. The "Blocks" semantics are undefined and applied inconsistently, so GitHub
  issue-linking generated from either field will be wrong somewhere.

### 9.5 Action-plan findings (consolidated)

| # | Location | Severity | Finding | Fix |
|---|---|---|---|---|
| AP-1 | Header L7, L2906; Issue 43 | **Must-fix** | Issue 43 is a 5th `type:spike` counted inside the 442 and the 296 core, contradicting "4 spike issues" / "spikes not counted in the 442". Issues 05–43 by type are actually: 34 `feature`, 3 `chore` (05, 35, 41), 1 `docs` (42), 1 `spike` (43) — not "39 feature/chore issues". | Restate counts (features 434, core 288 across 26 issues, spike total 20 = 12 + 8; grand total unchanged at 454) or de-spike Issue 43. Option (a) is the honest one — a spike whose outcome may be "no-go" does not belong in a "shippable core". |
| AP-2 | Issue 24 Dependencies | **Must-fix** | "Blocks: Issue 22" — backwards edge; 22 lists only 07 as blocker. The likely cause: Issue 22's Context says "Animation and scripting consume it", i.e. the intended relation is the reverse. | Flip to "Blocked by: Issue 22" (and add 24 to Issue 22's Blocks) after confirming intent with the author. This fixes three mismatches at once. |
| AP-3 | Issues 06–09, 11, 14, 15, 23, 24 (20 pairs, §9.4) | Should-fix | "Blocks" ≠ inverse of "Blocked by" in 13 + 7 pairs | Reconcile every pair: add the missing edge or delete the spurious "Blocks" entry; define "Blocks" (direct only) in the header. The ambiguous ones, where the missing edge may be real: 08→20 (does Physics need the renderer, e.g. the Ch. 09 §9.7 debug view?), 11→18 (does the free/editor camera mode need the editor shell?), 23→24 (does Scripting need Animation?), 09→28 and 14→28 (does Weather/Daylight need 2B lighting / Audio?). Resolve each explicitly. |
| AP-4 | Issue 27 AC + verification step 2 | Should-fix | AC requires building the Windows package (Issue 36), which is blocked by 27 — an ordering circle in practice. Its Context even says "packaging is Issues 36–37" as if they were dependencies, yet Dependencies lists neither (and cannot, without a cycle). | Verify compression in isolation in Issue 27; move the in-bundle check to Issue 36. |
| AP-5 | Issue 18 Scope | Should-fix | "Lua `Camera.setMode`" before Scripting (Issue 24) exists; Issue 18 is blocked only by 06, 08, 15. (Its AC "same level, scripts and assets as isometric" has the same forward flavour.) | Move the Lua binding to Issue 24, or define the camera API without the Lua surface in Issue 18. |
| AP-6 | Issue 34 Context | Should-fix | "A minimal profiler (frame-time graph + per-system timings, no CI gating) lands in Phase 2 in practice; this issue is the overlay + budget definitions." No Phase 2 issue (08/09/10) mentions profiler instrumentation in Scope, and Issue 34 is blocked only by Issue 08. | Add the instrumentation to an Issue 08/09/10 task or delete the sentence. |
| AP-7 | Issues 14, 37 | Should-fix | References to non-existent spikes: Issue 14 "Assumes the OpenAL spike is trivial (LWJGL module list in Issue 05)" — there is no OpenAL spike (spikes are only 01–04); Issue 37 (Android GLES) Scope includes "Android audio backend decision (OpenAL Soft… vs Oboe/AAudio — … decided by spike before this issue is estimated)" — again, no such spike issue exists, is numbered, or is pointed. | Add spike issue(s) or fold the decision explicitly into the issue with its own estimate. |
| AP-8 | Issue 19 uses a layer defined in the later Issue 20 | Nice-to-have | See A-3. Also Issue 06's Scope references "The editor sidecar (owned by Issue 11…)" — a forward design dependency on an issue that does not exist yet; harmless if Issue 11 honours the preserved-`"editor"` rule, but worth a cross-check when Issue 11 is written. |
| AP-9 | Issue 36 title vs. scope on MSI; Issue 19 conditional points | Should-fix | Issue 36 title: "[Phase 14] Publishing: Windows desktop package (**ZIP + MSI**, no Java required)". Scope/Context: "ZIP first; **MSI deferred to the first public release**", and MSI appears both in Scope and in Out-of-scope. Its AC only covers the ZIP ("installs the ZIP, runs the game, saves, uninstalls cleanly" — a ZIP is not normally "installed/uninstalled" either). Issue 19 Context: "Includes grid A* if click-to-move is to work — **if A* is deferred, this drops to 8**." A 13-point issue carrying its own conditional re-pointing is not a fixed-scope issue. | Retitle 36 ZIP-first and move MSI to a follow-up issue or to Out-of-scope only; decide Issue 19 now — keep A* at 13, or split A* out and point Issue 19 at 8. |
| AP-10 | Issue 35 Scope/AC | Nice-to-have | Release checklist "house test passes" presumes stretch modeller (25–27) done, but 35 isn't blocked by them; AC "CI green on all three OSes" sits beside a scope note questioning macOS OpenGL supportability. | Scope the house-test check as conditional on stretch; record the macOS decision before asserting green CI. |

---

## 10. What is sound (no finding)

- **Chapter 01:** test taxonomy, golden-image discipline (tolerance + deliberate regeneration
  + diff image), config fallback rules, lifecycle/leak tracker — coherent and appropriately
  small for Phase 0.
- **Chapter 02:** ECS-over-scene-graph rationale, `Parent`-as-component, atomic serializer
  with deterministic output, hierarchy/edge-case handling (empty scene, dangling parent,
  cycles, 100-deep chain) — sound; the transform test case is hand-verifiable and correct.
- **Chapter 03 (technical core):** PBR metallic-roughness, sRGB texture handling,
  Cook-Torrance/GGX, split-sum IBL, light-probe fallback instead of fake real-time GI,
  forward renderer with an explicit light budget, magenta-placeholder failure policy — all
  sound once C-12/C-13/C-14 contradictions are resolved.
- **Chapter 04 (mechanics):** command-pattern undo (one command per drag, transactional
  `execute()`), play/stop snapshot restore, autosave-never-overwrites-real-file — sound
  design; the problems are ordering/pointers (C-1, N-3), not the mechanics.
- **Chapters 05–07 (models):** five-bus mixer with ducking and squared slider law (§5.4),
  action-not-keys with conflict Swap/Replace/Cancel (§6.6), radial dead-zone formula (§6.5),
  Apply+15-second-revert safety net for fullscreen (§7.4), settings migration/clamping rules
  (§7.6) — all sound as designs.
- **Chapter 08:** immediate-mode rationale, focus-ring/gamepad parity, screen state machine
  with push/pop back-stack, theme-as-data — sound; the problems are the spike/decision
  ordering and pointers (N-4, N-5, X-10).
- **Chapter 09 physics design:** the two-stage custom-then-Jolt plan, fixed timestep +
  interpolation, character-controller-not-dynamic-body, and the budget-gated Jolt trigger
  are all sound engineering (apart from N-20 friction and N-22 determinism scope).
- **Chapter 10 OpenGL honesty:** the 4.3/compute-shader exclusion, transform-feedback path,
  and SoA/pooling design are correct and well-argued.
- **Chapter 14 toolset/inference:** the SketchUp conventions, status bar + Measurements
  box, and the 15-minute house test are faithfully specified and testable.
- **Chapter 15 isometric maths:** orthographic projection, 35.264°/26.565° angles, cutaway
  tools, and grid-A* click-to-move are correct and complete.
- **Chapter 18:** the iOS/Android analysis is exemplary — genuinely honest about what Java/
  LWJGL cannot do, with the iOS path costed as a gated spike rather than promised.
- **Chapter 22 licence handling:** SRTM/OSM licensing, offline-only import, attribution in
  the shipped game, and void-flagging are exemplary.
- **Chapter 24 risks/non-goals:** R1–R10 and the non-goals list are consistent with the
  chapters (except the CSG glossary entry, C-17).
- **ACTION_PLAN.md arithmetic, template and Fibonacci discipline:** fully verified (§9.1–
  §9.3) — the counts, the splits, the template conformance and the "Blocked by" DAG are
  all sound; the defects are classification and cross-field consistency, not arithmetic.

---

## 11. Consolidated fix list

**How to apply these fixes:** edit the original paragraphs. Do **not** add another corrective
subsection — the plan already has two §4.2s and two §12.2s. After applying the Must-fix
items, re-run the mechanical checks: (1) every "Chapter N" pointer against the canonical
map; (2) "Blocks" vs "Blocked by" inverse check over all 43 issues; (3) grep for the
deleted sentences ("earliest usable widgets", "blind A/B", "OpenGL 3.3/3.3", "301 points").

### 11.1 Must-fix (blocking — do before merging PR #5)

**ENGINE_PLAN.md**

1. **Rewrite §0.5 and §0.3.3** (X-1, X-2): fix the reading guide — one "Chapter 20" bullet
   (UE5), milestone table → Chapter 19, "Chapters 08–12" → correct chapter list including
   particles (Ch. 10), assets (Ch. 13), save/localisation (Ch. 16); cover Chapters 13–16,
   19, 21–23 in the guide. Fix §0.3.3 "Chapter 16 separates…" → Chapter 20.
2. **Fix all wrong chapter pointers in §4.1** (X-3–X-11, X-22): §1.2.6 saves → Ch. 16;
   §2.3.2 `Animator` → Ch. 11; §3.9 Nanite → Ch. 20; §3.10 hot-reload → Ch. 13; §4.10
   timeline → Ch. 11, material editor → name an owner (Ch. 03) or delete; §5.7 MP3 → Ch. 13;
   §6.1 touch → Ch. 18; §7.6/§7.11/§8.7 language/colour-blind/i18n → Ch. 16 (three
   instances); §4.8 `PlayerStart` → Ch. 06/Ch. 15; §0.6 "see §0.6 note" → delete.
3. **Fix all wrong chapter pointers in §4.1 (Chapters 09–24)** (X-12–X-21): §10.1 "Phase 10"
   → Phase 8B; §10.6 physics → Ch. 09; §11.4 ragdoll → Ch. 09; §14.2 glTF → Ch. 13;
   §14.8 packaging → Ch. 18 (twice); §17.3 Physics → Ch. 09; §17.5 save → Ch. 16, house
   test → Ch. 14 §14.9; §18.2 CI → Ch. 17; §18.3 compression → Ch. 14 §14.8. Also fix
   §14.2a's "house test owned by Chapter 17" → Ch. 14 §14.9, and the front-matter M-2
   "15a/15b" → 13a/13b (X-24).
4. **Delete the surviving stale §4.2 paragraph and renumber** (C-1): remove "the editor
   uses the earliest usable UI widgets, with a note in the code where a widget is a
   placeholder" and "Phases 3 and 7 overlap" from the second §4.2; renumber the duplicate
   §4.2; define ui-minimal properly (API sketch, package, tests).
5. **Resolve every §5 contradiction C-2–C-27** by editing the original paragraph to match
   the correction (or reverting the correction): Lua API rename (`setFlag`/`getFlag`) or
   revert; duplicate §12.2 numbering + garbled Lua cell; §13.3 UV rule; asset-id table and
   `audio:sfx/` ambiguity; compression owner (§13.6 vs §14.8); §14.3 axis colours; two-bone
   IK cut vs stretch; save seed (§16.2, §16.6); translation-coverage scope (§16.3);
   colour-blind implementation (§16.5); PHYSICS_WORLD cap count (§10.6); HDR fallback
   (C-12); light-budget rule (C-13); point-light shadows + IBL deferral (C-14); §20.3
   "all must hold" / "tolerances are fixed" (C-15); ACES wording (C-16); CSG glossary
   (C-17); `Camera.setMode` in the Lua API table (C-18); §17.4 CI gate vs §17.2a (C-19);
   blind A/B in R10 (C-20); duplicate-name rule (C-21); §3.6 thresholds 1/2/4/6 (C-22);
   §0.2 verified/not-verified (C-23); audio threading model (C-24); ZIP+MSI (C-25);
   B-rep/CSG spike pointer (C-26); §24.5 H-references and the 32-bone cap justification
   (C-27).
6. **Fix the two new hallucinations** (H-1, H-2): SPA accuracy ±0.0027° → **±0.0003°**
   (front matter line 20); jolt-jni coordinates `jolt-jni-*` → exact per-platform artifacts
   (`jolt-jni-Windows64`, `jolt-jni-Linux64`, `jolt-jni-Android`, …) with the native-library
   classifier scheme. Fix the "OpenGL 3.3/3.3" typos (H-4, lines 1820, 2089).
7. **Fix the milestone premises** (§8.1): line 1755 "301 points" → 296; put M9/M10/M14
   numbers in the table or drop them from the total; reconcile M12 (8 weekends vs "no
   work block"); state the assumed spare-time cadence behind "4–7 years"; define the
   points system in-plan or delete "301 points, ACTION_PLAN".
8. **Qualify every Android re-promise** (§8.3): §18.5 (M6 "Windows + Android closed
   test"), §18.6 (Android acceptance as Phase 14 acceptance), §17.5 release checklist
   ("Windows and Android"), §19.2 M14 ("installs it from a store") — each becomes
   "Windows; Android only after the deferred port".
9. **Fix the OpenGL 3.3 labelling slips** (§3, M-6): §0.1/§0.2 and line 73, Chapter 03
   grounding note (line 443), Chapter 20 (line 1778), §24.5 item 6 (line 1985) — state
   context version and shader version separately; the current triangle is 3.2-era
   (`#version 150 core`).
10. **Apply label (d) inline in Chapters 01–08** (§3, M-9): tag every budget, threshold,
    density and indicative number listed under M-9, or withdraw the front-matter claim
    that (d) is "applied throughout". Apply (d) to the (d)-leaking acceptance criteria
    in §5.1 (Ch. 23 §23.6, Ch. 12 §12.8, §§9.8/10.9/11.5, §23.5/§23.6, §16.6).
11. **Decide the Phase 4–6 UI interim** (N-1): state what exists before Phase 7 (JSON-only?
    ui-minimal?) for audio settings (§5.8), remapping (§6.6) and the Video tab (§7.7), or
    move the UI-dependent acceptance to Phase 7.
12. **Split Phase 2 acceptance by sub-phase** (N-2): §3.8 into 2A/2B/2C acceptance lists.

**ACTION_PLAN.md**

13. **Fix the Issue 43 classification** (AP-1): restate counts (features 434, core 288
    across 26 issues, spike total 20; grand total 454) or de-spike Issue 43. Also rename
    "Phase 15" → Phase 14 (A-1).
14. **Fix the backwards edge** (AP-2): Issue 24 "Blocks: Issue 22" → "Blocked by: Issue 22"
    (after confirming intent), and add 24 to Issue 22's Blocks.
15. **Reconcile all 20 "Blocks"/"Blocked by" mismatches** (AP-3): define "Blocks" (direct
    only) in the header; add the missing edge or delete the spurious "Blocks" entry for
    each of the 20 pairs.

### 11.2 Should-fix (before the first milestone is worked)

- **ENGINE_PLAN.md:** X-22 (occlusion owner), X-23 (CUTSCENE wording), X-25 (define
  11a/11b or delete from the map); H-3 (OpenAL "quarters" → "halves", 1/d); H-5 ("pre-2010
  GPUs" → capability cutoff); N-3 (editor stand-ins for input/assets; §4.1 vs §4.2);
  N-4 (imgui-java spike genuinely gates §8.2, or delete; fix S-3/S4 IDs; name the six
  widgets); N-5 (one widget-return convention in §8.3); N-6 (ADR 0003 double-booked);
  N-7 (per-phase size classes or stop citing the 93-weekend total as derived); N-8
  (split §15.9 acceptance by M5/M10a); N-10 (label qualitative acceptance criteria as
  qualitative; reconcile §7.9 16.6 ms vs §7.10 ≥ 50 fps); N-11 (mark the two unverified
  threading/input claims (c)); N-12 (add `GL_FRAMEBUFFER_SRGB` enable/format requirement
  + test); N-15 ("five new primitives, six including the triangle"); N-16 (`wetness`
  field — add to Ch. 03 `Material` or delete); N-17 (door-pivot rule — add to Ch. 13/14
  or delete); N-18 (timeline/Lua scrub rule in §11.6); N-19 (treeline formula — replace
  with a sourced dataset or delete); N-20 (friction rule — justify or adopt geometric
  mean); N-21 (§21.7 numeric asserts — delete or delete the no-numeric claim); N-23
  (headphone toggle — specify or delete); N-24 (JBullet example in §1.2.7); M-8 residue
  (pin logging/JSON versions in ADR 0001/0002; **name the projection library** in Ch. 22);
  §20.4 "measure at M6" → M4/M13.
- **ACTION_PLAN.md:** AP-3 (remaining 19 mismatches), AP-4 (Issue 27 in-bundle check →
  Issue 36), AP-5 (Issue 18 Lua binding → Issue 24), AP-6 (profiler instrumentation
  owner), AP-7 (OpenAL + Android-audio spikes — add issues or fold in), AP-9 (retitle
  Issue 36 ZIP-first; decide Issue 19's 13 vs 8), A-2 (`phase-14` catch-all — document it
  or give honest labels), A-3 (ROOF layer — cite Ch. 15 / Issue 20, define before Issue
  19), A-4 (Issue 28 — soften the §21.7 deletion claim; name Glasgow), A-5 (Issue 09 —
  correct H36, add the 2B-ii IBL acceptance bullet or take the split), A-6 (Issue 41
  `needs-spike` — name the spike or drop the label), §9.3 (vague ACs in Issues 05, 09,
  23, 25, 34, 10, 20, 21, 31, 32 — give numbers/thresholds or reword as diagnostics-only).

### 11.3 Nice-to-have

- H-6 (Lua "no bitwise operators" → "(bit32 library only)"); N-13 (§6.7a same-frame
  press+release consumer semantics; Left-handed profile vs remap — pick one); N-14
  (`testSmoke` task or state smoke runs under `test`; fix the garbled sentence);
  N-22 (scope "bit-identical positions" to "same JVM build and binary"); AP-8 (Issue 06
  editor-sidecar forward reference — cross-check when Issue 11 is written); AP-10
  (Issue 35 house test conditional on stretch; macOS decision before "CI green on all
  three OSes"); §9.3 DoD boilerplate — tailor per issue type (spike/docs/device
  variants); Ch. 10 §10.1 "GPU particles" wording vs the CPU-first design; Ch. 20 §20.6
  "(Chapter 20)" self-pointer; Ch. 24 module map — `persistence` depending only on
  `core` understates its need for scene data; front-matter N-1 (a one-page "plan at a
  glance" at the front of Ch. 00); N-3 from the first review (a "how this plan was
  reviewed" note in Ch. 24, so the next reviewer does not re-check the same items).

---

## Appendix A — Adjudication notes (disagreements resolved during synthesis)

1. **Chapter 03 §3.2.1 exists.** The Chapters 09–24 reviewer reported "no §3.2.1 exists"
   and flagged §15.4a's pointer as wrong. That is incorrect: `### 3.2.1 Camera` is at
   line 455 (a third-level heading, not a second-level one). The pointer in §15.4a is
   **correct** and is not listed as a finding. The ACTION_PLAN reviewer's verification
   of the same pointer was right.
2. **"301 points" in ACTION_PLAN.md is not a live error.** The only occurrence (line 9)
   explicitly attributes the figure to the first review as the erroneous figure being
   corrected to 296. The live stale figure is the one in ENGINE_PLAN.md line 1755.
3. **"27 vs 39 issues" in the front matter is reconciled, not an error.** "296 story
   points across 27 issues" (line 5) is the shippable core; "39 issues + 4 spikes"
   (line 18) is the feature-issue count plus spikes. Both are true; they are confusingly
   juxtaposed without labels. Fix: label each count where it appears ("27 core issues
   of 39 feature issues").
4. **CUTSCENE pointer (§8.1a → Chapter 11).** The Chapters 00–08 reviewer flagged it as
   unverified; the ACTION_PLAN reviewer verified CUTSCENE in Chapter 11. Direct check:
   line 1265 (§11.4) discusses the CUTSCENE state and says "the state machine in
   Chapter 08 gains this state in Phase 9". The pointer is substantively right but
   imprecise about ownership — downgraded to a wording fix (X-23).
5. **§24.5 item 6a H-references.** Most H-numbers in item 6a sit next to a plain-language
   description, so the item is usable despite the undefined labels. The genuine gaps
   are the "32-bone cap (H21)" (no justification anywhere) and the "§2.8a/b/c"
   references (§2.8 in the plan is "What Phase 1 deliberately does NOT do" — there are
   no §2.8a/b/c). The fix is to replace the H-numbers with plain language, not to
   delete the item.

## Appendix B — Web-verification log (29 November 2026)

| Claim | Sources consulted | Result |
|---|---|---|
| NREL SPA accuracy | NREL/TP-560-34302 (Reda & Andreas 2004); solarposition.org; docs.rs | **±0.0003°** — the plan's ±0.0027° is wrong (H-1) |
| jolt-jni 8.0.0 coordinates | stephengold.github.io/jolt-jni-docs (author's own "add to project" guide); mvnrepository.com artifacts `jolt-jni-Windows64` / `jolt-jni-Linux64` | Version 8.0.0 confirmed; **no `jolt-jni-*` artifact** — per-platform JVM artifacts + native classifiers (e.g. `DebugSp`; Android AAR classifier `SpDebug`) (H-2) |
| LuaJ 3.0.2 / Lua 5.2 / March 2019 | LuaJ docs; release notes; a LuaJ fork's build notes | Confirmed; debug-hook support exists; build with modern Ant/JDK reported broken |
| dyn4j 6.0.0 | GitHub release notes; Maven Central `org.dyn4j:dyn4j:6.0.0` | Confirmed (17 July 2026); dyn4j.org still shows 5.0.2 |
| Glasgow sunrise 21 Dec 2026 | Multiple sunrise/sunset sources | **08:46** confirmed (one source 08:45 — rounding/location) |
| imgui-java | SpaiR/imgui-java (GitHub) | Confirmed — JNI Dear ImGui binding, LWJGL3 backend, docking |
| LWJGL 3.4.1 / GLFW 3.4 | LWJGL release notes | Confirmed (3 Feb 2026) |
| `glDrawArraysInstanced` core 3.1; `glVertexAttribDivisor` core 3.3 | OpenGL specification / Khronos references | Confirmed, with the divisor nuance (§6.1) |
| BC7 / `ARB_texture_compression_bptc` core 4.2 | Khronos extension registry | Confirmed |
| GLSL `#version 150` = 3.2; `#version 330` = 3.3 | GLSL specification | Confirmed |
| OpenAL `AL_INVERSE_DISTANCE_CLAMPED` gain formula | OpenAL specification | gain = `ref / (ref + rolloff·(d − ref))` — halves on doubling, not quarters (H-3) |

---

*End of second review. Files reviewed: `docs/ENGINE_PLAN.md` (54,619 words) and
`docs/ACTION_PLAN.md` (19,347 words) on branch `docs/game-engine-plan`. No plan file was
edited and nothing was pushed as part of this review.*
