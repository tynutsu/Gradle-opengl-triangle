# Iteration Log — Engine Plan review rounds

## Iteration 1 — 2026-11-29 (Editor: Muse, subagent)

Three independent Iteration 1 reviews (A, B, C) of `ENGINE_PLAN.md` and
`ACTION_PLAN.md` were compared. **Only changes all three agreed on in
substance were applied.** Everything else is recorded below as not applied,
with the reason. Local only — nothing was pushed to GitHub, no PR or issue
was opened or updated.

### Starting state (before Iteration 1)

- `ENGINE_PLAN.md`: 60,934 words, 2,238 lines.
- `ACTION_PLAN.md`: 23,862 words, 3,452 lines, 51 issues (5 spikes), 543 story points (523 non-spike: 356 core / 167 stretch; 20 spikes).

### Ending state (after Iteration 1)

- `ENGINE_PLAN.md`: **59,084 words** (−1,850).
- `ACTION_PLAN.md`: **23,622 words** (−240), **49 issues**, **517 story points** (497 non-spike: **338 core across 31 issues / 159 stretch across 13 issues**; 20 spikes).
- Issue renumbering after the two merges: old 35 deleted (merged into 34),
  old 36–50 shift down one, old 51 → 49. New numbering is 01–49 contiguous.

### Applied — unanimous (all three reviews agreed in substance)

**ENGINE_PLAN.md**
- Front matter: change-history block (old L13–34) deleted, replaced with a
  short status block (59,084 words; 49 issues; 517 points). "25 draft
  chapters" → 27 (00–24 + 11a + 12a). Stretch "146 points" → 159.
  "39 issues + 4 spikes" → 51 issues + 5 spikes, then superseded by the
  final 49-issue / 517-point totals. Chapter-map order 12a/12 → 12/12a.
  Grounding label (d) "throughout/every chapter" claim withdrawn to
  "applied where used". §0.2 grounding-note reference to the deleted
  history changed to Chapter 24 §24.5.
- §0.2 reordered so 0.2.3 (decisions) prints after 0.2.1/0.2.2.
- §0.3.1 and §0.7(4) qualified: Windows first; Android after Windows ships;
  iOS a decision point, not a deliverable.
- §0.4 short module-map tree deleted (dependency-rule paragraph + pointer to
  §24.1 kept).
- §5.7 asset ids → path-relative (`audio/sfx/footstep-01.wav`,
  `audio/music/menu-theme.ogg`); §12.3 `Audio.play("audio:sfx/collect-chime.wav"`
  → `Audio.play("audio/sfx/collect-chime.wav"`.
- §5.8 headphone/speaker toggle deleted; kept "No headphone/speaker toggle
  is shipped in Phase 4, and no HRTF feature is promised in Phase 4."
- §6.7a heading H-tag removed; §7.3 "in the new numbering" → "(Chapter 17,
  the profiling chapter)"; §8.1a spike id S-3 → S4, six widgets named
  (label, button, toggle, slider, text field, panel/window); §8.3 catalogue
  cut to those six (dropdown, tabs, progressBar, image, separator/spacing
  rows deleted).
- §9.2: dyn4j row deleted; JBullet verdict → "Evaluated, not chosen";
  decision paragraph's dyn4j clause removed.
- §10.2: 3.2-only non-instanced fallback sentences deleted. §10.7 visual
  particle editor section replaced with a short "effects ship as JSON;
  visual editor is a post-Windows tool" section.
- §11.4 "Phase 9a/9b" → "Phase 9a"; §11.7 "Phase 9A" → "Phase 9a"; §11.7a
  folded into §11.7 (Issue 23 owner sentence + property-path sentence) and
  §11.6 (scrub rule: events fire once per forward pass), subsection deleted.
- §11a.5 CCD/FABRIK deleted (two-bone analytic IK kept); heading updated.
- §12.2 heading H-tag removed; Luau clause rephrased ("does not apply");
  scripting-guide owner "issue 14" → Issue 24. §12a.3 sight cone half-angle
  60° → 30°. §12a.6 "(12a.8)" → "(§12a.10)". §12a.5: grid + navmesh graph
  adapters named (A* merge).
- §13.1a sentence clarified (path-relative form contrasted with the prefixed
  built-in form, e.g. `audio:sfx/click`). Note: all three reviews quote the
  sentence as printing the second and third forms identically, but the file
  as found did not reproduce that — the third form was
  `audio:sfx/footstep-01.wav` (with the colon), so the sentence was
  technically correct but easy to misread, which itself proves it is too
  easy to misread. The clarifying rewrite was applied anyway. The §5.7 and
  §12.3 colon-form violations were real and were fixed.
- §14.2a heading H-tag removed; old 'Up = blue/Z' mapping "does not apply";
  house-test pointer → §14.9.
- §15.4/§15.4a: click-to-move uses the shared A* (Issue 44,
  `ai.pathfinding`) via its grid graph adapter. §15.5 trimmed to one
  sentence each for third-person / top-down / free.
- §16.2a folded into parents and deleted (seed → §16.2 parenthetical; CI
  gate and plurals already in §16.3; colour-blind/reduced-motion already in
  §16.5 table); §16.3 "(see §16.2a)" → "(see §16.2)"; §16.6 test wording
  updated.
- §18.2 compression owner → "Chapter 13 §13.6".
- §19.1: M8 6–8 weeks → **10–11 weeks** (midpoint 7 → 10.5); total **93 →
  96.5 weekends / ~770 focused hours, core milestones only** (96.5 × 8 =
  772); cadence 96.5 × 2–4 weeks = 193–386 weeks ≈ 3.7–7.4 years, ~1.9 years
  at one weekend/week; M10a "L (10 wk indicative)", M10b/M10c marked stretch,
  not counted in the core total; core line 356/32 → 338/31; points line
  updated to 497/159/338/20/517. Front-matter scope line updated to ~97
  weekends / ~770 hours, 338 core, 159 stretch.
- §19.2 M9/M10 demo lines rewritten to match the re-scoped table (no modelled
  house at M9; M10 = first-person AND isometric only, garden/sunrise/rain/
  hillside are stretch M10b/M10c).
- §20.2: material-editor paragraph deleted (replaced with "none in this plan
  — JSON + Details panel until an issue owns one"); visual-scripting
  paragraph shortened to a later-phase statement; backlog line added to
  §24.4 non-goals. §20.4 "beat" numbers deleted (kept: beat targets are set
  only after the first measurement exists).
- §21.7 dead "(deleted: …)" placeholders and "see H23" removed. Duplicate
  §23.2 banner heading + paragraph deleted (instruction already in §24.5
  item 3). Edit-history phrasing cleaned: "(H36)" removed, HDR-fallback
  wording, §4.2 old-sentence clause, §5.3 alternative parenthetical, §22
  treeline formula sentence.

**ACTION_PLAN.md**
- Issue 02: `jolt-jni-*` wildcard → per-platform artifacts
  (`jolt-jni-Windows64`, `jolt-jni-Linux64`, `jolt-jni-MacOSX64`,
  `jolt-jni-Android`, 8.0.0; classifiers `DebugSp`/`SpDebug`).
- Spike gating: Issue 03 Blocks adds Issue 08; Issue 04 Blocks adds Issue 17;
  Issue 08 Blocked by → Issue 03; Issue 17 Blocked by adds Issue 04;
  Issue 20 Blocks adds Issue 44 (old numbering; new Issue 43);
  Issue 44 Blocked by adds Issue 20.
- Dependency removals: Issue 36 Blocked by drops Issue 27 (and 35 → 34 after
  merge; its Blocks also drops Issues 40/43, which no longer list it);
  Issue 40 Blocked by drops Issue 36, Blocks drops Issue 43; Issue 43
  Blocked by → None; Issue 27 Blocks → None (and its checklist sentence
  "which is blocked by this issue" removed).
- Issue 17: 13 → 8 points, widget scope cut to the six named widgets.
  Issue 19: 13 → 8 points, A* merge (shared implementation in Issue 44,
  grid adapter; no new algorithm work in Issue 19). Issue 21: 13 → 8 points,
  visual editor removed (title/Context/Scope/Tasks/Acceptance/Test step
  updated to JSON effects). Issue 48 (old numbering; new 47): CCD/FABRIK
  removed from title/scope/tasks (13 points unchanged, retargeting kept).
- Merge Issues 34+35 → one 13-point Issue 34 ("[Phase 13] Profiler overlay +
  budgets + CI matrix + release checklist", Blocked by Issue 08, Blocks
  Issues 35/36/40 in new numbering). Merge Issues 50+51 → one 13-point
  Issue 49 ("[Voice] Dictation pipeline + verify/accept loop", Blocked by
  Issues 06/11/17/23/25/46 in new numbering, Issue 51 acceptance bullets
  folded in).
- Header: "(checked below)" parenthetical deleted; word-range sentence
  replaced with the actual word count (59,084); counts rewritten to the final
  numbers (49 issues, 497 non-spike, 338 core / 31, 159 stretch / 13,
  20 spikes, 517 grand); "How the counts changed" tail updated with the two
  merges and the three re-pricings; "Splits" paragraph updated (25→1, 28
  tasks → 38 issues, new-number ranges); "Labels" paragraph ranges updated
  (fidelity 40–41, publishing 35–39, iOS decision 42); point totals section
  recomputed from the per-issue values.
- Issue map: rows for Issues 17/19/21/34 updated (points/titles), row 35
  deleted, rows added for old Issues 44–50 (Review ref "—", since they were
  added at Tinu's request after the first review and carry no review-ref
  code); map renumbered to 01–49.
- Renumbering applied across both plan files (old 35 → 34, old 36–50 shift
  down one, old 51 → 49), including headings, Dependencies lines (deduped
  and sorted), map rows, and prose references (EP: Issue 45 → 44 in
  §12a.5/§15.4/§15.4a; Issue 47 → 46 in the §11a grounding note; Issue 50 →
  49 in §14.11).

### Verification (Iteration 1, by script, not eyeballing)

- `wc -w`: ENGINE_PLAN.md 60,934 → **59,084**; ACTION_PLAN.md 23,862 →
  **23,622**.
- Story-point totals recomputed from the per-issue `### Story Points` values
  and compared with every front-matter/header/map/total statement: core
  338 (31 issues), stretch 159 (13), non-spike 497 (44), spikes 20 (5),
  grand **517** — all match. All points are Fibonacci values.
- Dependency graph: **0 Blocks/Blocked-by mismatches, no cycles, no
  backwards edges, no self-references**. Agreed edges confirmed: Issue 35
  not blocked by 27; Issue 39 not blocked by 35; Issue 42 blocked by none;
  Issue 08 blocked by 03; Issue 17 blocked by 04; Issue 43 blocked by 20.
- Front-matter consistency: EP status block and scope line carry 59,084
  words / 49 issues / 517 points / 338 core / 159 stretch / ~97 weekends /
  ~770 hours; AP header, map and point totals all carry the same numbers.
  Single `## 23.2`; §0.2 order 0.2.1 < 0.2.2 < 0.2.3. No stale "Issue 50" /
  "Issue 51" tokens; `jolt-jni-*` survives only in the AP sentence stating
  there is no such wildcard artifact.
- One fix found during verification and corrected in place: Issue 35 (new)
  still listed Issues 39/42 in Blocks after their Blocked-by entries had
  been removed; Blocks is now None (0 mismatches after the fix).

### NOT applied — agreed by only 2 of 3 (not unanimous)

- **Left-handed profile status** (A-17/B-M15/C-M15 agree on diagnosis, but
  not on treatment): A and C cut it from the §6.6 list (saved remap wins); B
  only says "decide". 2-of-3 on treatment → not applied.
- **Grounding-note boilerplate collapse** (A and B only) → not applied.
- **§0.5/§24.1 map duplication cut** (B and C only) → not applied.

### NOT applied — proposed by only 1 of 3

- **Issue 44 → Issue 45 edge reversal/removal** (A and C propose it; B does
  not mention it) → not applied. (New numbering: 43 → 44.)
- **Issue 48 → Issue 51 edge** (C only) → not applied.
- **§19.1 "issue 25b" → "Issue 35 (review ref 25b)"** (A Must-fix; B
  downgrades to Should-fix; C silent) → not applied.
- **§20.3 "ACTION_PLAN 20a" → "Issue 41"** (A only) → not applied.
- **Instancing sequencing §3.3.4 vs §10.2** (A only) → not applied.
- **AP header L13 "Correction to the review's arithmetic" paragraph**
  (only A proposed moving it) → kept verbatim.

### NOT applied — disputed / no agreed treatment

- **Foundation edges (Issue 05 blocks consumers) / "justify or delete" edges
  (10→11, 21→24, 14→24/28, 11→18):** all three say "add or state why" /
  "justify or delete" but agree on no specific edge set or justification text
  → not applied.
- **phase-14 label relabelling:** all agree in principle, but no per-issue
  milestone mapping is specified → not applied.
- **Chapters 21–23 compression:** all agree on direction + keep rule tables,
  but depths differ (A −1,500, B −1,900, C −2,500 words, no agreed paragraph
  list) → not applied.
- **M8/M10c alternative branches** (move scope out of M8; give M10b/M10c their
  own week figures) not taken — the concrete branch was applied instead (M8
  grown to 10–11 weeks; total labelled core-only).
- **§24.5 item 6a** left untouched (review-history flavour, but no reviewer
  proposed deleting it).
- **§15.9 acceptance split by milestone, widget-return convention, friction
  rule, §12a.11 threading, and other Should-fix items with branch
  ambiguity** → not applied.
- JBullet verdict uses A/C wording "evaluated, not chosen" (B said
  "Rejected"; substance agreed, wording 2-of-3 — recorded here).
- The (d) fix applied was the **withdraw-claim** branch (tagging would require
  inventing labels for dozens of numbers with no agreed list). The
  3.2-fallback fix applied was the **delete-fallback** branch (no reviewer
  advocated reversing the §0.2.3 drop). The sight-cone fix applied was
  **narrow to 30° half-angle** (the concrete number all three named).

### Disputed — user-required-feature deferrals proposed by a reviewer

These were **not** applied as agreed cuts; any proposal to remove or defer a
user-required feature counts as a disagreement.

- **Review 3 D-5 (voice-dictation deferral to backlog):** rejected by all
  three Iteration 1 reviewers; voice-dictation was instead merged (Issues
  50+51 → Issue 49, 13 points, stretch) and kept.
- **Retargeting deferral (Review A):** B and C keep it — load-bearing for
  dictated characters — → not applied; retargeting kept in Issue 47.
- **CCD/FABRIK cut (§11a.5):** agreed by all three (two-bone analytic IK
  kept). Recorded as a touch on a required feature (rigging) — the cut was
  to a specific algorithm, not to rigging itself.
- **Particle visual editor deferral (§10.7 / Issue 21):** agreed by all three;
  effects ship as JSON, visual editor is a post-Windows tool. The particle
  engine itself is kept (Issue 21, 8 points).
- **§15.5 trim:** agreed by all three; first-person/isometric support kept,
  only the prose was trimmed to one sentence per mode.
- **Chapters 21–23 prose compression proposal:** direction agreed, depth
  disputed (see above) → not applied; weather/daylight, terrain and
  vegetation content untouched.
- **Utility scoring §12a.4 deferral** (C defers; A and B keep) → kept.
- **Groups §12a.9 deferral / Issues 44+46 merge** (treatments differ: A trims
  Issue 46 to 5 pts; B/C merge 46 into 44) → not applied.
- **Terrain costs §12a.10** (A/B delete section + hook; C trims to interface
  + hook) → not applied.

### Remaining disagreements forcing Iteration 2

- Left-handed profile: decide whether it is cut from the §6.6 list or kept
  (A/C cut, B undecided).
- Foundation/justification edges (05 consumers; 10→11, 21→24, 14→24/28,
  11→18): agree a specific edge set or the justification text.
- phase-14 relabelling: agree the per-issue milestone mapping.
- Chapters 21–23 compression: agree a depth and a paragraph list.
- Issue 44 → Issue 45 edge (new 43 → 44): A/C say reverse/remove, B silent
  — needs a decision.
- Groups §12a.9 / Issues 44+46 merge (new 43+45): A trims 46 to 5 pts vs
  B/C merge — needs a decision.
- Terrain costs §12a.10: delete vs trim-to-interface.
- §15.9 acceptance split, widget-return convention, friction rule,
  §12a.11 threading, and the remaining Should-fix items.
- §19.1 "issue 25b" reference and §20.3 "ACTION_PLAN 20a" reference.

### Backups

Pre-iteration copies: `iterations/iteration-01/ENGINE_PLAN.pre-iteration1.md`
and `ACTION_PLAN.pre-iteration1.md`. Working backups in `/tmp`:
`ENGINE_PLAN.orig.md`, `ACTION_PLAN.orig.md` (ephemeral).

## Iteration 2 — 2026-11-29 (Editor: Muse, subagent)

Three independent Iteration 2 reviews (D, E, F — all new reviewers) of
`ENGINE_PLAN.md` and `ACTION_PLAN.md` were compared. **Only changes all
three agreed on in substance were applied.** Everything else is recorded
below as not applied, with the reason. Local only — nothing was pushed to
GitHub, no PR or issue was opened or updated.

### Starting state (before Iteration 2)

- `ENGINE_PLAN.md`: 59,084 words, 51 code fences (odd — the Iteration 1
  §0.4 regression).
- `ACTION_PLAN.md`: 23,622 words, 49 issues, 517 story points (497
  non-spike: 338 core / 159 stretch; 20 spikes).

### Ending state (after Iteration 2)

- `ENGINE_PLAN.md`: **58,843 words** (−241), **50 code fences (even)**.
- `ACTION_PLAN.md`: **23,538 words** (−84), **49 issues**, **514 story
  points** (494 non-spike: **335 core across 31 issues / 159 stretch
  across 13 issues**; 20 spikes). The only point change is Issue 45,
  8 → 5 (groups cut).

### Applied — unanimous (all three reviews agreed in substance)

**ENGINE_PLAN.md**
- §0.4: the Iteration 1 deletion finally completed — the module-map tree
  (15 lines) **and** the orphan closing fence deleted in place
  (16 lines removed). Dependency-rule paragraph and pointer to §24.1
  kept. Fences 51 → 50 (even); §0.4.1–§1.2.5 no longer render inside a
  code block.
- §0.2.3: threading/allocation model renumbered **ADR 0003 → ADR 0010**
  (next free number; 0004–0009 are taken). §1.5's "ADRs 0001–0003" list
  was NOT amended (D only) — it names the Phase 0 deliverables without
  assigning threading to them, so it states no wrong number; see
  "Not applied" below.
- §1.2.2: garbled phrase fixed — "and Gradle tasks new Gradle tasks to
  define" → "and define new Gradle tasks". The `testSmoke` naming
  (D+E only) was NOT added.
- §3.2.3: `wetness` field added to `Material` — JSON example
  (`"wetness": 0`) and Java struct (`public float wetness = 0f; //
  0 = dry, 1 = wet; driven by weather (Chapter 21)`).
- §3.3.4: instancing sentence rewritten — instancing is available from
  the Phase 2 move to OpenGL 3.3 (core since 3.1) and is used by
  particles (Chapter 10, Phase 8B) and vegetation (Chapter 23); *mesh*
  instancing for repeated static meshes is introduced when the profiler
  proves it is needed (Phase 13).
- §6.6: `Left-handed` cut from the shipped-profile list — two shipped
  profiles, `Default` and `Accessible`. §6.7a's "saved remap, not a
  first-class profile" sentence kept verbatim. F's deletion of the three
  stray §6.7a sentences (calibration, rumble) was NOT applied (F only).
- §8.1a: widget-return convention stated once — value widgets return the
  new value, action widgets (button) return whether activated this
  frame; the "pick one convention … and do not mix both" clause deleted.
  (The sentence lives in §8.1a, not §8.2 as F cites it.)
- §12a.9 Groups deleted in full (heading + paragraph). Consequential
  deletions so the cut leaves no dangling reference: the §12a.7
  "alignment + cohesion (for groups — 12a.9)" clause (named by E+F,
  D silent), the §12a.1 "working in groups" phrase (named by E,
  D/F silent), and §12a.13's "beyond groups of 6" (named by no reviewer;
  editor's consequential fix). Separation in §12a.7 is kept — it is a
  steering behaviour, not a group behaviour. §12a.10–§12a.13 were NOT
  renumbered (a §12a.9 gap remains after §12a.8): all three reviewers
  keep §12a.10 as the terrain-costs section, and §12a.6, Issue 31 and
  Issue 44 all reference it by that number. No §12a.8 one-sentence fold
  (D) and no appendix-backlog line (E) were added — the three disagree
  on where groups go after deletion, so groups are deleted outright.
- §12a.10: trimmed to the `TerrainCostProvider` interface paragraph +
  hook (Issue 31 implements it from heightmap/biome data when terrain
  exists; flat cost before then). Cost-multiplier table prose
  (mud 2.0 / road 1.0 / slope 1.5 / water 3.0) deleted from §12a.10.
  The same values in Issue 44's Scope were NOT deleted (D only).
- §12a.11: pathfinding runs on the **logic thread** (§0.2.3), from a
  queue, result applied on the next 10 Hz tick; no worker pool added.
- §15.9: acceptance split by milestone — M5 (first-person, with input;
  all Phase 0–6 tests still pass) and M10a (all five modes; all
  Phase 0–11 tests still pass).
- §19.1: "owned by ACTION_PLAN issue 25b" → "owned by ACTION_PLAN
  Issue 34 (review ref 25b)". §20.3: "the first fidelity issue
  (ACTION_PLAN 20a)" → "the first fidelity issue (ACTION_PLAN Issue 40,
  review ref 20a)". Point numbers in §19.1 re-baselined to 335 / 494 /
  514 as a consequence of the Issue 45 re-price; the "Shippable core"
  sentence itself was NOT rewritten (D+F only, E silent).
- Front matter / status block: core 338 → **335**, grand 517 → **514**,
  words 59,084 → **58,843** (recomputed by `wc -w` after the edits).

**ACTION_PLAN.md**
- Issue 43 Scope: sight cone "half-angle 60° (d)" → **"half-angle
  30° (d)"**, matching ENGINE_PLAN.md §12a.3.
- Issue 45: groups removed — heading and title drop ", groups";
  Context groups clause deleted and its §12a.9 cross-reference fixed
  to §§12a.8, 12a.12; groups scope bullet, groups task and groups
  acceptance bullet deleted; groups test step ("Watch a group patrol
  for 5 minutes") deleted as consequential groups content; **Story
  Points 8 → 5**; map row updated to 5 points. No merge with Issue 43
  (all three reject it — a merged issue would be 18 or 21 points and
  would hide the integration test surface).
- Issue 05 Scope + checklist: threading/allocation model now
  "ADRs 0001–0003 and ADR 0010" (named by D+F; E silent — applied as
  the necessary consequence of the unanimous renumber, otherwise
  Issue 05 would still assert the double-booked number).
- Totals re-baselined everywhere: header counts (494 non-spike /
  335 core / 514 grand), Splits paragraph (494 / 514), Point totals
  (non-spike summation line, 40th term 8 → 5, total 497 → 494;
  core 494 − 159 = 335; grand 514; spike line "(not counted in the
  494)"), and the ENGINE_PLAN.md word count in the header (58,843).

### Verification (Iteration 2, by script, not eyeballing)

- `wc -w`: ENGINE_PLAN.md 59,084 → **58,843** (−241);
  ACTION_PLAN.md 23,622 → **23,538** (−84).
- Code fences: ENGINE_PLAN.md 51 (odd) → **50 (even)**; §0.4 tree and
  orphan fence gone; dependency rule + §24.1 pointer intact.
- Story-point totals recomputed from the per-issue `### Story Points`
  values and compared with every front-matter/header/map/total
  statement: core **335** (31 issues), stretch **159** (13), non-spike
  **494** (44), spikes **20** (5), grand **514** — all match. All points
  are Fibonacci values. Map: 49 rows, points match body for all 49.
- Dependency graph: **0 Blocks/Blocked-by mismatches, no cycles, no
  backwards-by-number edges, no self-references** (unchanged — no edge
  was edited in this round; see "Disputed" below).
- Front-matter consistency: EP status block, scope line and §19.1 and
  AP header, map and point totals all carry 335 / 159 / 494 / 514 and
  58,843 words. Grep: no stale "338", "517", "497" or "59,084" tokens
  in either file; no "12a.9" references in either file; no
  "half-angle 60°" in ACTION_PLAN.md; no "issue 25b" / "ACTION_PLAN
  20a" in ENGINE_PLAN.md.
- Diff against the pre-iteration backups: ENGINE_PLAN.md 57 changed
  lines, ACTION_PLAN.md 32 changed lines — all intended edits above;
  no pasted corrected subsection sits next to an original.

### NOT applied — agreed by only 2 of 3 (not unanimous)

- **Friction rule + slope test** (D+F adopt the geometric mean for
  §9.5; **E keeps** "the pair with the lower coefficient wins" with a
  justification, and keeps the §9.9 numbers unchanged; the 25° slope
  fix is D only and F says §9.9 is unaffected). §9.5/§9.9 untouched.
- **§19.1 "Shippable core" sentence rewrite** (D+F; E silent). Only the
  point numbers inside §19.1 were re-baselined (see Applied).
- **Issue 49 ← Issue 47 edge** (D+E add it; F silent).
- **§21.2 SPA accuracy ±0.0003°** (D+E; F silent).
- **Viewmodel §15.3** — "deleted unless a task owns it" (D+E; F silent).
- **macOS/OpenGL CI-green qualification** (D+E; F silent).
- **Door-hinge rule → §13.3 importer table** (D+E; F silent).
- **§12a.1 "villagers (later)" / §12a.2 behaviour-trees backlog line**
  (D+E; F silent). (The §12a.1 "working in groups" phrase was removed
  as a groups-cut consequence, not as this item.)
- **Definition of Done — three variants** (D+E; F silent).
- **LWJGL 3.4.1 pin recorded as a Phase 0 decision** (D+E; F silent).
- **§3.4 `GL_FRAMEBUFFER_SRGB` (+ §10.2 `glVertexAttribDivisor`, E)**
  (D+E; F silent).
- **§4.3/§4.4 Phase 3 stand-ins named** (D+E; F silent).
- **§6.2 GLFW edge claim (c) + §6.7a same-frame press+release** (D+E;
  F silent).
- **§11a.8 rig-quality pass threshold ≥90% (d)** (D+E; F silent).
- **Voice: 10-phrase-per-language test-list task (Issue 49) + §14.11 →
  §11a.9 T-pose pointer** (D+E; F silent).
- **dyn4j residue clauses** (Chapter 09 grounding note + §24.5 item 1)
  (E+F; D silent).
- **§17.2a "ACTION_PLAN issue 25a" → Issue 34** (E+F; D silent).
- **§13.1a "ACTION_PLAN issue 15b" → Issue 22** (D+E; F silent).
- **Issue 45 wording: "(Issues 46–49)" → "(Issues 46–48)"** (E+F;
  D silent) and **"wires Issues 43–45" → "wires Issues 43–44"** (D+E;
  F silent). Both left as written.
- **M9 "9 wk indicative" = Phase 11 asset pipeline only** (D+F;
  E silent).
- **§1.5 "ADRs 0001–0003 and 0010"** (D only for §1.5; F named Issue 05
  only, E neither).

### NOT applied — proposed by only 1 of 3

- **Front-matter stretch enumeration** (F only — voice-dictation missing,
  "Chapter 14 beyond 14A" wrongly implies 14A is core). Left as written.
- **Stale sentences: §10.1/§10.9 particle editor, §5.11 headphone-toggle
  reference** (E only). Left as written.
- **§10.2 "3.2/3.3 target" → "3.3 target"** (F only).
- **§13.1a file-asset sentence simplification** (F only).
- **AP header "Correction to the review's arithmetic" paragraph trim**
  (F only).
- **jolt-jni `jolt-jni-MacOSX_ARM64` artifact** (F only).
- **§2.8 meta-sentence residue** (E only).
- **§12.7 visual-scripting shorten** (D only); **§20.2 ambition
  sentences** (F only).
- **§21.3 missing 30–50° elevation row** (D only).
- **§20.6 / "Chapter NN.N" style normalisation** (D only).
- **§12a.4 utility-scoring clarifying sentence** (D only; all three
  agree utility scoring is kept, no edit needed).
- **13-point clustering re-price at M0** (D only).
- **Issue 44 Scope cost-multiplier values** (D only — deleted from
  §12a.10 only, where all three agreed).
- **§12a.4 / §24.5 item 6a Android-audio pointer as a standalone
  one-line fix** — folded into the disputed item below instead.

### NOT applied — disputed / no agreed treatment

- **Issue 43 ↔ 44 edge:** D+F **reverse** it (44 → 43); E **removes**
  it (44 drops 43, 43 drops 44, stub-paths sentence in Issue 43).
  F additionally adds Issue 19 ← 44 (F only). No edge changed.
- **Foundation / justification edges:** D+E add Issue 05 → Issues 06,
  07, 08; F adds a header precondition rule instead and no per-issue
  edges. On 21→24 and 11→18, D deletes while E+F keep. On 10→11,
  14→24, 14→28 all three agree the edges are justified, but not on
  where/how the justification is recorded (issue Context per D+E,
  header note per F) — so no justification text was added anywhere.
  No edge changed.
- **phase-14 relabelling:** D keeps the label, mapping recorded only in
  the review; E relabels per issue to `milestone:*` labels; F keeps the
  label and replaces the header sentence with a per-issue milestone
  mapping. No label or header change.
- **Chapters 21–23 compression:** D −1,800 words (itemised), E −1,500,
  F −275 from named paragraphs only. No agreed depth or paragraph list
  — nothing cut. (F's −275 paragraphs and D/E's deeper cuts are all
  unapplied.)
- **Grounding-note boilerplate collapse:** D+E adopt it (~1,500–2,100
  words); **F rejects it outright** (the (c) clauses are the plan's
  per-chapter verification surface). Nothing collapsed.
- **§24.5 item 6a:** D one-line Android-audio fix + Issue 30 projection
  task; E trim to live items only (~150 words); F delete the whole item
  and fold live items elsewhere (~183 words net). All three agree the
  Android-audio clause is stale and Issue 36 owns the decision — but
  the treatments differ, so item 6a is untouched.
- **Vegetation density §23.6:** D changes the test to 20,000 trees/km²
  (200/ha, low end of the §23.2 band); **F keeps 100 trees/km²**
  explicitly (C-10: "the 100 trees/km² test value stands on its own");
  E silent. Untouched.
- **Friction rule** (see also 2-of-3 above): E explicitly keeps the
  lower-coefficient rule; D+F adopt the geometric mean. Disputed.
- **Groups destination:** D folds groups to one sentence in §12a.8;
  E defers groups to the appendix backlog; F deletes outright. Applied
  as plain deletion (no sentence, no backlog line).

### Disputed — user-required-feature deferrals proposed by a reviewer

These were **not** applied as agreed cuts, except where noted; any
proposal to remove or defer a user-required feature counts as a
disagreement. User-required features: SketchUp-like 3D modeller with
attachable textures; physics engine; particle engine; real weather and
daylight (correct sun/lighting by time); terrain from real-world maps;
vegetation varying by location/altitude/climate; first-person and
isometric support; NPC/AI (Dijkstra and A* pathfinding, navmesh); and
voice-dictated creation of meshes/objects including skeleton
structure/rigging.

- **NPC groups (§12a.9 / Issue 45, 8 → 5 pts): APPLIED as a unanimous
  cut, flagged as a narrow-sense disagreement.** Groups (leader,
  formation, alert propagation, cap 6) are a multi-NPC coordination
  sub-feature of NPC/AI, not one of the named user-required items —
  the requirement (NPC/AI with Dijkstra/A* and navmesh) is kept in
  full in §§12a.2–12a.8, 12a.10–12a.12 and Issues 43–44, and *Lantern
  Hall* has a single NPC. All three reviewers flag it in their
  user-required-features sections (D §8 U-D2, E §6 D-E1, F §8) and all
  three propose the same treatment (delete §12a.9, Issue 45 → 5 pts,
  no merge), which is why it was applied. If Tinu wants groups kept,
  the cost is restoring §12a.9, the §12a.7 clause, the Issue 45 groups
  lines, and 3 story points (Issue 45 back to 8; core 335 → 338,
  grand 514 → 517).
- **Terrain-cost table (§12a.10): APPLIED as a unanimous trim, flagged.**
  Only the (d) cost-multiplier prose was cut; the
  `TerrainCostProvider` interface and the Issue 31 hook are kept, and
  terrain itself (Chapter 22, Issues 30–31) is untouched. Flagged
  because the trim touches the seam between two user-required systems
  (NPC/AI + terrain).
- **Chapters 21–23 prose compression (D −1,800 / E −1,500 / F −275):
  NOT applied.** The cut would touch the specification depth of
  user-required weather/daylight, terrain and vegetation, and the
  depths disagree. Rule tables, solar specification, licence handling
  and acceptance criteria are untouched in all three proposals.
- **Voice dictation (§14.11 / Issue 49) and retargeting (§11a.6): NOT
  deferred by any Iteration 2 reviewer.** All three keep voice (merged
  in Iteration 1, 13 pts, stretch) and retargeting (load-bearing for
  dictated characters); all three keep utility scoring §12a.4.
  The voice phrase-list task and T-pose pointer (D+E only) were not
  applied — see 2-of-3 above.
- **Particle visual editor (§10.7 / Issue 21):** deferred to
  post-Windows in Iteration 1; no Iteration 2 reviewer proposes
  changing that. E's stale-sentence fix for §10.1/§10.9 (E only) was
  not applied.
- **Grounding-note collapse and §24.5 item 6a** (above) would touch
  verification text for user-required chapters; both are disputed and
  unapplied.

### Remaining disagreements forcing Iteration 3

- Issue 43 ↔ 44 edge: reverse (D+F) vs remove (E); plus F's
  Issue 19 ← 44 edge.
- Foundation edges (05 → 06/07/08 vs header precondition rule) and
  justification edges (delete 21→24 / 11→18 vs keep; where the
  rationale is recorded).
- phase-14: relabel to `milestone:*` (E) vs keep label + header mapping
  (F) vs keep label, mapping in review only (D).
- Chapters 21–23 compression depth and paragraph list.
- Grounding-note collapse (D+E for, F against) and §24.5 item 6a
  treatment (trim vs delete+fold vs one-line fix).
- Friction rule and §9.9 slope test; vegetation density §23.6
  (100 vs 20,000 trees/km²).
- §19.1 "Shippable core" sentence rewrite; front-matter stretch
  enumeration; M9 9-week figure.
- Issue 49 ← Issue 47 edge; §17.2a "issue 25a" and §13.1a "issue 15b"
  citations; Issue 45 "46–49" / "43–45" wording.
- Stale sentences (§10.1/§10.9 particle editor, §5.11 toggle),
  dyn4j residue clauses, §21.2 SPA figure, viewmodel, macOS CI-green,
  door-hinge owner, villagers/behaviour trees, DoD variants, LWJGL pin,
  `GL_FRAMEBUFFER_SRGB`, Phase 3 stand-ins, GLFW edge claim,
  rig-quality threshold, voice phrase-list task.

### Backups

Pre-iteration copies: `iterations/iteration-02/ENGINE_PLAN.pre-iteration2.md`
and `ACTION_PLAN.pre-iteration2.md`. Edit script (ephemeral):
`/tmp/edit_iteration2.py`; verification script: `/tmp/verify_iteration2.py`.

## Iteration 3 — 2026-11-29 (Editor: Muse, subagent)

Three independent Iteration 3 reviews (G, H, I — all new reviewers) of
`ENGINE_PLAN.md` and `ACTION_PLAN.md` were compared. **Only changes all
three agreed on in substance were applied.** Everything else is recorded
below as not applied, with the reason. Local only — nothing was pushed to
GitHub, no PR or issue was opened or updated.

### Starting state (before Iteration 3)

- `ENGINE_PLAN.md`: 58,843 words, 50 code fences (even).
- `ACTION_PLAN.md`: 23,538 words, 49 issues, 514 story points (494
  non-spike: 335 core / 159 stretch; 20 spikes).

### Ending state (after Iteration 3)

- `ENGINE_PLAN.md`: **59,028 words** (+185), **50 code fences (even)**.
- `ACTION_PLAN.md`: **23,575 words** (+37), **49 issues**, **514 story
  points** (494 non-spike: **335 core / 159 stretch**; 20 spikes) —
  **no point changes**. The plan grew this round because the unanimous
  fixes are mostly additions (justifications, thresholds, rows, the
  phase-14 mapping, DoD variants) while the unanimous cuts are small
  (§2.8 clause, §6.7a sentences, §13.1a simplification, AP header trim,
  dyn4j clauses, Issue 44 cost multipliers); every large cut proposal
  was disputed (see below).

### Applied — unanimous (all three reviews agreed in substance)

**ENGINE_PLAN.md**
- Front matter: stretch enumeration rewritten to name all six stretch
  components — "the SketchUp-like modeller (Chapter 14, Issues 25–27),
  weather/daylight (Chapter 21), terrain (Chapter 22), vegetation
  (Chapter 23), the Android port, and voice-dictation generation
  (Chapter 14 §14.11)" — 159 points. (G said the old list summed to
  146, H to 133 — H reads "beyond 14A" as excluding 14A's 13 points;
  the disagreement is moot once the fix names all six: 39 + 26 + 26 +
  13 + 42 + 13 = 159.)
- §19.1: "Shippable core" sentence rewritten to "every milestone M0–M14
  except the stretch parts (14A in M9; M10b/M10c; the M14 Android
  part)" (G/H exclusion form; I's inclusion form enumerates the same
  milestone set). M9 table row: "L (9 wk indicative — Phase 11 only;
  14A stretch, additional and uncounted)". (Correction to G: M14-Windows
  was never omitted from the old sentence — it said "+ Windows
  packaging only" — the real omissions were M7, M9-assets, M10a, M12,
  84 core points, as H and I state.)
- §9.5/§9.9: friction combination rule is now the geometric mean
  √(μ₁·μ₂) (Box2D's `b2MixFriction` convention, Jolt's default); §9.9
  slope test 30° → **25°** (tan 25° = 0.466 < 0.5, holds; tan 30° =
  0.577 > 0.5, slides). The μ = 0.1 case still slides.
- §23.6: vegetation test now generates a 1 km² **dense-conifer test
  patch** and asserts within 20% of **20,000 trees/km² (d)** (200/ha,
  low end of the §23.2 conifer band); tripwire sentence is now "100
  trees where 20,000 were expected". §23.2 rule table unchanged.
- §21.2: SPA accuracy "e.g. ±0.01°" → **±0.0003°** (NREL SPA; ±0.01° is
  the figure for other algorithms). Number only — I's additional
  instruction to name the algorithm ("Solar Position Algorithm (NREL
  SPA, Reda & Andreas 2004)") was not applied as a separate edit; the
  sentence already names "the Solar Position Algorithm".
- §21.3: missing elevation row added — "Late morning / afternoon (30°
  to 50°) | White (~5000–6000 K) | 2.0–3.0 | Blue sky, short
  shadows".
- §10.1/§10.9/§5.11 stale sentences fixed: §10.1 "editable visually"
  → "editable as data (JSON)", "and a visual particle editor" deleted;
  §10.9 manual test is now "hand-edit a new fire effect in JSON in
  under 5 minutes, and verify the preview matches the in-game look";
  §5.11 "no HRTF beyond the honest toggle in 5.8" → "no HRTF in
  Phase 4".
- dyn4j residue clauses deleted from the Chapter 09 grounding note and
  from §24.5 item 1 (JBullet clauses kept).
- §17.2a "(ACTION_PLAN issue 25a)" → "(ACTION_PLAN Issue 34)";
  §13.1a "(ACTION_PLAN issue 15b)" → "(ACTION_PLAN Issue 22)" — plain
  issue numbers (G+I); H's "(review ref 15b)" parenthetical was not
  added. §13.1a file-asset sentence simplified to one clause, keeping
  the built-in example (G's middle wording; H's version drops it).
- §1.5: "ADRs 0001–0003" → "ADRs 0001–0003 and 0010".
- "3.2/3.3 target" → "3.3 target" in all **four** occurrences (§10.2,
  §10.9, §20.5 table, §24.4). (I counted three and missed §24.4;
  verified four in the file.)
- §15.3 viewmodel: "is a later phase" → "deleted unless a task owns
  it — no milestone or issue owns it as written", matching §15.4a.
  The §24.4 backlog line for the viewmodel (G+H) was NOT added (I
  silent).
- §17.7: "the CI matrix is green on all three OSes" qualified with
  "(or the macOS/OpenGL note (Issue 34 task) records the documented
  exception)". §17.4 and the M13 row (G+I only) were NOT qualified.
- §6.7a: calibration sentence (duplicates §6.5) and rumble sentence
  (duplicates §6.9/§6.10) deleted. The left-handed definition sentence
  stays in §6.7a — moving it to §6.6 is 2-of-3 (G+I) vs H keep.
- §0.2.3: LWJGL pin recorded as a Phase 0 decision — "stay pinned at
  LWJGL 3.4.1 (3.4.2/3.4.3 exist; re-evaluate only by ADR)".
- §9.2 and §24.5 item 1: `jolt-jni-MacOSX_ARM64` added to the
  per-platform list (Apple silicon). §24.5 item 6a was NOT touched
  (disputed treatment).
- §3.4: `GL_FRAMEBUFFER_SRGB` enable step named (explicitly enabled,
  not relied on as a default) and added to the §3.6 test list; §10.2:
  `glVertexAttribDivisor` named alongside `glDrawArraysInstanced`.
- §6.2: GLFW edge claim labelled (c). (§6.7a extra sentence is G-only,
  not applied.)
- §12.2: "no bitwise operators" → "no bitwise *operators* (`bit32`
  library only)". (The same qualification in AP Issue 01's Scope is
  G-only, not applied.)
- §10.2a: "capped to a named particle count or deleted" → "capped at
  1,000 PHYSICS_WORLD particles per frame (§10.6)".
- §12a.4: clarifying sentence added — "Utility scoring chooses between
  simultaneously-true FSM transitions; it does not add states and does
  not replace the FSM."
- §12a.1: "villagers (later)" → "villagers". §24.4: behaviour-trees
  appendix backlog line added ("behaviour trees — after Windows ships,
  unowned — research backlog, Chapter 12a §12a.2").
- §11a.8: rig-quality pass threshold named — ≥90% (d) of vertices whose
  strongest bone is the anatomically nearest one, on each test model,
  to be re-baselined at implementation.
- §14.11: cross-pointer added — dictated characters are generated in a
  T-pose/A-pose (Chapter 11a §11a.9), or the auto-rigger cannot rig
  them.
- §0.3.3: "a material editor; visual scripting" qualified with
  "(backlog, §20.2)". §18.1 first sentence rewritten: "Ship *Lantern
  Hall* as a Windows desktop game first; an Android game on Google Play
  follows after Windows ships; iOS is a decision point, not a
  deliverable."
- §2.8: meta-sentence clause deleted ("§2.3.2, §2.4.1 and §2.9
  previously disagreed — this sentence is the rule"); rule sentence
  kept.
- §20.6 "(Chapter 20)" self-pointer deleted; "Chapter 03.5" →
  "Chapter 03 §3.5", "Chapter 10.8" → "Chapter 10 §10.8", "Chapter
  12.7" → "Chapter 12 §12.7".
- §4.3/§4.4 Phase 3 stand-ins named: the Phase 3 fly camera reads GLFW
  input directly (action maps arrive in Phase 5); the Content Browser's
  Reimport button is present but disabled until Phase 11, with a tooltip
  saying so.
- §13.3 importer table: door-hinge row added ("Door mesh origin at the
  hinge, enforced with a WARN (Chapter 11 §11.7)").
- Word count updated in the status block (58,843 → 59,028).

**ACTION_PLAN.md**
- Header: "No issue may depend on a later-numbered issue" amended to
  the milestone-order rule — "No issue may depend on an issue in a
  later milestone; issue numbers reflect creation order, not sequence.
  The one numbered exception is 19 ← 44 (click-to-move consumes Issue
  44's shared A*; Phase 10a/M8 precedes M10a)". If Iteration 4 reverses
  43↔44, the header gains a second exception.
- Header: "Correction to the review's arithmetic" paragraph (89 words)
  trimmed to the final rule sentence — "Do not silently edit a point
  value."
- Header Labels paragraph: phase-14 sentence replaced with F's complete
  per-issue milestone mapping (18–19 → M5/M10a; 25–27 → M9 stretch;
  28–29 → M10b; 30–31/32 → M10c; 35 → M14 Windows; 36–39 → M14 Android
  stretch; 40–41 → M12; 42 → M15; 49 → stretch). No label changes on
  any issue.
- Foundation edges added: Issue 05 Blocks += Issues 06, 07, 08; Issues
  06, 07, 08 Blocked-by += Issue 05; one-line justification in Issue
  05's Context (G+H location; I put it in Scope). H's additional header
  precondition sentence was NOT added (G rejects it as a substitute, I
  silent).
- Justification lines added in each consumer issue's Context (G+H+I on
  the edges, G+H on the Context location): Issue 11 (10→11: editor text
  uses the Chapter 03 SDF font atlas, §4.2); Issue 24 (21→24:
  `Particles.spawn` acceptance-tested against the real emitter; 14→24:
  `Audio.play` against the real mixer, §12.3); Issue 18 (11→18: FREE
  mode is the Chapter 04 editor camera, §15.5).
- Issue 19 ← 44 edge added (Issue 19 Blocked-by gains Issue 44; Issue
  44 Blocks gains Issue 19) — the graph's one documented numbered
  backwards edge.
- Issue 49 ← 47 edge added (Issue 49 Blocked-by gains Issue 47; Issue
  47 Blocks gains Issue 49).
- Issue 44 Scope: cost-multiplier values deleted ("mud 2.0 / road 1.0 /
  slope 1.5 / water 3.0 (d)"); `TerrainCostProvider` interface kept.
- Issue 45 wording fixed (3 occurrences): Context "wires Issues 43–45"
  → "wires Issues 43–44", "(Issues 46–49)" → "(Issues 46–48)"; Scope
  "(Issues 46–49)" → "(Issues 46–48)".
- Issue 49: checklist task added — "Write the 10-phrase-per-language
  test list (English + Romanian) that the acceptance criteria use".
- Issue 02 Scope: `jolt-jni-MacOSX_ARM64:8.0.0` (Apple silicon) added
  to the per-platform artifacts.
- Issue 34: acceptance "CI green on all three OSes" qualified with the
  macOS/OpenGL-note exception (§17.2a); checklist task added — at the
  M0 re-estimate (`docs/estimates.md`), re-price the 13-point issues
  first, starting with Issue 09 (21 points, at the cap, carrying IBL
  2B-ii). No re-pricing in this round.
- Definition of Done: three variants applied (was one identical body in
  all 49 issues) — spike variant for Issues 01–04 and 42 ("verdict
  written down with evidence; decision recorded in ADR or docs; no code
  merged unless the spike says so"); docs variant for Issue 41
  (type:docs; "document reviewed against the named source; no code
  change required"); feature variant unchanged for the other 43 issues
  (including the type:chore Issues 05 and 40).
- Word count for `ENGINE_PLAN.md` updated in the header (58,843 →
  59,028).

### Verification (Iteration 3, by script, not eyeballing)

- `wc -w`: ENGINE_PLAN.md 58,843 → **59,028** (+185);
  ACTION_PLAN.md 23,538 → **23,575** (+37).
- Code fences: ENGINE_PLAN.md **50 (even)**; ACTION_PLAN.md 0.
- Story-point totals recomputed from the per-issue `### Story Points`
  values and compared with every front-matter/header/map/total
  statement: core **335** (31 issues), stretch **159** (13), non-spike
  **494** (44), spikes **20** (5), grand **514** — all match. All points
  are Fibonacci values (max 21). Map: 49 rows, points match body for
  all 49.
- Dependency graph: **0 Blocks/Blocked-by mismatches, no cycles, no
  self-references**, exactly **1** backwards-by-number Blocked-by edge
  — **19 ← 44** (documented in the header rule). The 43↔44 edge is
  unchanged (Issue 44 still Blocked by Issue 43; Issue 43 still Blocks
  Issue 44).
- Front-matter consistency: EP status block, scope line and §19.1 and
  AP header, map and point totals all carry 335 / 159 / 494 / 514 and
  59,028 words. Grep: no "lower coefficient wins", "30° slope",
  "100 trees/km²", "±0.01°", "editable visually", "the particle
  editor", "honest toggle", "issue 25a", "issue 15b", "3.2/3.3 target",
  "Chapter 03.5/10.8/12.7", "previously disagreed", "wires Issues
  43–45", "(Issues 46–49)", "mud 2.0" in either file; no "dyn4j" in
  ENGINE_PLAN.md (the 3 remaining AP hits are Issue 20's deletion
  records — "dyn4j and JBullet are deleted" — not live to-verify
  items).
- Diff against the pre-iteration backups: ENGINE_PLAN.md 90 changed
  lines, ACTION_PLAN.md 85 changed lines — all intended edits above;
  no pasted corrected subsection sits next to an original.

### NOT applied — agreed by only 2 of 3 (not unanimous)

- **Issue 43 ↔ 44 edge: reverse (H+I) vs remove (G)** — see Disputed
  below; neither treatment applied.
- **14→28 edge: keep with justification in Issue 28 (H+I) vs move to
  14→29 (G, new finding)** — see Disputed below; the edge and the
  justification are both untouched.
- **§24.5 item 6a: delete + fold per F's mapping (G+I) vs trim to live
  items only (H)** — item 6a untouched. All three agree its
  Android-audio clause is stale and Issue 36 owns the decision, but
  the treatments differ.
- **§12.7 visual-scripting shorten (H+I) vs keep (G)** — §12.7
  untouched.
- **§20.2 ambition sentences delete (H+I) vs keep (G)** — §20.2
  untouched.
- **§19.1 M15 note (G Must + I Should-fix; H silent)** — the 96.5-weekend
  sum still includes M15's 3 weekends under the label "core milestones
  only"; the clarifying note ("core milestones + the M15 decision
  spike; spike *time* counted, spike *points* not") was not added.
- **§17.4 / M13-row macOS qualification (G+I; H only §17.7 + Issue
  34)** — only §17.7 and Issue 34 were qualified.
- **Viewmodel §24.4 backlog line (G+H; I silent)** — §15.3 wording
  fixed, no backlog line added.
- **§6.7a left-handed definition moved to §6.6 (G+I; H keeps it in
  §6.7a)** — calibration + rumble sentences deleted; left-handed
  sentence stays in §6.7a.
- **§8.2 in-house pre-decision reword (G+H; I says the dispute is moot
  and §8.2 is closed)** — §8.2 untouched.
- **§1.2.2 `testSmoke` naming / smoke-runs-under-`test` (G+H; I silent,
  calls the item closed)** — §1.2.2 untouched.
- **§12a.9 numbering-gap note in §12a.13 (G only, listed here for
  completeness — H endorses the gap with no note, I says no edit)** —
  no note added.

### NOT applied — proposed by only 1 of 3

- **Issue 29 Scope stale ultimatum** ("or the feature is deleted" —
  G only; the `wetness` field was added in Iteration 2). Left as
  written.
- **§5.7a Android-audio ownership** ("decided by spike before the
  Android port" — I only). Left as written.
- **§12a.7 groups residue** ("so a group does not stack into one body"
  — H only). Left as written. Note: G's §2.1 table claims the §12a.7
  groups clause is "all gone" and I calls §12a.7 separation "clean" —
  both checked the *alignment/cohesion* clause deleted in Iteration 2,
  not this separation sentence, which is a different clause and is
  still live (ENGINE_PLAN.md L1424).
- **Issue 44 Out of scope "groups (Issue 45)"** (I only, new finding).
  Left as written.
- **§16.3 "(see §16.2)" pointer** — all three agree it is wrong, but
  treatments differ (G retargets to §17.4; H retarget-or-delete; I
  deletes) → not applied.
- **(d) labelling** — H softens the front-matter (d) blanket claim;
  I tags the indicative numbers in four budget tables; G neither.
  Two different treatments, each 1-of-3 → not applied.
- **§21.2 SPA naming** (I only, as an explicit edit — see Applied
  above).
- **AP Issue 01 Scope bit32 qualification** (G only — §12.2 itself was
  fixed unanimously).
- **§6.7a extra press+release sentence** (G only).
- **§12a.9 gap note / Issue 08 `wetness` field** (G only — see 2-of-3
  note above for the gap note).
- **Foundation-edges header precondition sentence** (H only, as an
  addition to the edges; G rejects it as a substitute, I silent).
- **11→19 justification line in Issue 19** (H only).
- **§12a.9 renumbering** — no reviewer proposes it; G/H/I all keep the
  gap (G's one-line note is the only proposed text, G-only).

### NOT applied — disputed / no agreed treatment

- **Issue 43 ↔ 44 edge:** G **removes** it (Issue 43's Scope puts
  pathfinding Out of scope; its acceptance is testable on stub paths;
  integration is Issue 45's); H+I **reverse** it (Issue 43's Chase
  acceptance needs a real path; Issue 44's Scope needs no FSM). No
  edge changed. F's additional 19 ← 44 edge was unanimous and was
  applied.
- **Foundation / justification edges:** the 05 → 06/07/08 edges and
  the 10→11, 21→24, 14→24, 11→18 justifications were unanimous and
  were applied. Still disputed: 14→28 vs 14→29 (above), and where a
  justification lives when the edge itself is disputed.
- **phase-14:** resolved this round — keep the label + header mapping
  (all three). E's relabelling to `milestone:*` was not proposed by any
  Iteration 3 reviewer.
- **Chapters 21–23 compression:** G −275 words (F's named paragraphs),
  H −1,500 (D's list with three exemptions), I −1,800 (D's itemised
  list). No agreed depth or paragraph list — nothing cut.
- **Grounding-note collapse:** G rejects outright; H takes a third
  branch (delete (a)/(b) only, ~1,200 words, keep (c) verbatim); I
  adopts the D+E collapse (~2,000 words). Three branches — nothing
  collapsed.
- **§24.5 item 6a:** delete + fold (G+I) vs trim (H) — see 2-of-3
  above; untouched.
- **Friction rule and §9.9 slope; vegetation density §23.6:** resolved
  this round (geometric mean + 25°; 20,000 trees/km²) — all three.
- **§19.1 "Shippable core" sentence; front-matter stretch enumeration;
  M9 9-week figure:** resolved this round — all three (wording forms
  differed, same substance; exclusion form applied for §19.1).
- **§12.7 / §20.2 cuts:** 2-of-3 for delete vs G keep — see 2-of-3
  above; untouched.

### Disputed — user-required-feature deferrals proposed by a reviewer

These were **not** applied as agreed cuts; any proposal to remove or
defer a user-required feature counts as a disagreement. User-required
features: SketchUp-like 3D modeller with attachable textures; physics
engine; particle engine; real weather and daylight (correct
sun/lighting by time); terrain from real-world maps; vegetation varying
by location/altitude/climate; first-person and isometric support; NPC/AI
(Dijkstra and A* pathfinding, navmesh); and voice-dictated creation of
meshes/objects including skeleton structure/rigging.

- **Chapters 21–23 prose compression (G −275 / H −1,500 / I −1,800):
  NOT applied.** The cut would touch the specification depth of
  user-required weather/daylight, terrain and vegetation, and the depths
  disagree. Rule tables, solar specification, licence handling and
  acceptance criteria are untouched in all three proposals — but the
  depth itself is disputed, and all three reviewers flag the trim as
  needing Tinu's explicit agreement.
- **Voice dictation (§14.11 / Issue 49) and retargeting (§11a.6): NOT
  deferred by any Iteration 3 reviewer.** All three keep voice (13 pts,
  stretch) and retargeting; this round *adds* the missing Issue 47 edge,
  the phrase-list task, the T-pose pointer, and the front-matter
  enumeration that previously omitted voice.
- **Particle visual editor (§10.7 / Issue 21):** deferred to
  post-Windows in Iteration 1; no Iteration 3 reviewer proposes
  changing that. This round only fixes the stale §10.1/§10.9 sentences
  that contradicted it (unanimous).
- **NPC groups (§12a.9 / Issue 45, 8 → 5 pts): APPLIED as a unanimous
  cut in Iteration 2, still endorsed by all three Iteration 3 reviewers
  (G §4.9, H §4.12, I-D14).** Two residues of that deletion are now
  disputed as 1-of-3 items, not as the deletion itself: the §12a.7
  separation phrase (H only) and Issue 44's "groups (Issue 45)" (I
  only) — both left as written. Restore cost if Tinu wants groups kept:
  §12a.9, the §12a.7 clause, the Issue 45 groups lines, and 3 story
  points (Issue 45 back to 8; core 335 → 338, grand 514 → 517).
- **Terrain-cost table (§12a.10 / Issue 44):** trimmed in Iteration 2
  (EP only); this round completes it symmetrically in AP Issue 44's
  Scope (unanimous). Only the (d) cost-multiplier prose was cut; the
  `TerrainCostProvider` interface and the Issue 31 hook are kept.
- **§23.6 density change (100 → 20,000 trees/km²):** unanimous, and it
  makes the vegetation specification *stricter*, not weaker — the test
  now validates the §23.2 rule table instead of contradicting it.
- **No Iteration 3 reviewer proposes removing or deferring any
  user-required feature outright.**

### Remaining disagreements forcing Iteration 4

- Issue 43 ↔ 44 edge: reverse (H+I) vs remove (G).
- 14→28 vs 14→29 edge (G's new finding vs H+I keep).
- Grounding-note collapse: reject (G) vs delete (a)/(b) only (H) vs
  full collapse (I).
- Chapters 21–23 compression depth and paragraph list (G −275 / H
  −1,500 / I −1,800).
- §24.5 item 6a: delete + fold (G+I) vs trim (H).
- §12.7 visual-scripting shorten and §20.2 ambition sentences: delete
  (H+I) vs keep (G).
- §12a.7 "a group" residue and Issue 44 "groups (Issue 45)" (H-only
  and I-only respectively — including the factual disagreement over
  whether the Iteration 2 groups deletion left residues).
- §16.3 "(see §16.2)" pointer treatment (retarget vs delete).
- §19.1 M15 note: clarify that the 96.5-weekend total includes M15's
  3-weekend spike time (G+I) vs leave as-is (H silent).
- §6.7a left-handed definition: move to §6.6 (G+I) vs keep in §6.7a (H).
- §8.2 in-house pre-decision (G+H vs I moot); §1.2.2 `testSmoke`
  naming (G+H vs I silent); §17.4/M13-row macOS qualification (G+I vs
  H); viewmodel §24.4 backlog line (G+H vs I silent).
- Issue 29 "or the feature is deleted" ultimatum (G only); §5.7a
  Android-audio ownership (I only); (d) blanket claim vs (d) coverage
  tagging (H vs I).

### Backups

Pre-iteration copies: `iterations/iteration-03/ENGINE_PLAN.pre-iteration3.md`
and `ACTION_PLAN.pre-iteration3.md`. Edit scripts (ephemeral):
`/tmp/edit_iteration3.py` (ENGINE_PLAN.md) and
`/tmp/edit_iteration3_ap.py` (ACTION_PLAN.md); verification by script
after the edits (see Verification above).

## Iteration 4 — 2026-11-29 (Editor: Muse, subagent)

Three independent Iteration 4 reviews (J, K, L — all new reviewers) of
`ENGINE_PLAN.md` and `ACTION_PLAN.md` were compared. **Only changes all
three agreed on in substance were applied.** Everything else is recorded
below as not applied, with the reason. Local only — nothing was pushed to
GitHub, no PR or issue was opened or updated.

### Starting state (before Iteration 4)

- `ENGINE_PLAN.md`: 59,028 words, 50 code fences (even).
- `ACTION_PLAN.md`: 23,575 words, 49 issues, 514 story points (494
  non-spike: 335 core / 159 stretch; 20 spikes).

### Ending state (after Iteration 4)

- `ENGINE_PLAN.md`: **57,864 words** (−1,164), **50 code fences (even)**.
- `ACTION_PLAN.md`: **23,594 words** (+19), **49 issues**, **514 story
  points** (494 non-spike: **335 core / 159 stretch**; 20 spikes) —
  **no point changes**. The net EP saving is smaller than any single
  reviewer's cut total because only the unanimous items were applied:
  the grounding-note (a)/(b) deletion (~−1,200) and the §24.5 item 6a
  deletion (~−300) dominate, offset by ~+130 words of agreed additions
  (M15 notes, macOS qualifiers, justifications, §21.2 naming, §24.4
  viewmodel line); the Chapters 21–23 cuts were not applied at all
  (disputed depth — see below).

### Applied — unanimous (all three reviews agreed in substance)

**ENGINE_PLAN.md**
- Grounding notes (J-C1/K-M3/L-C1, H's third branch): the (a)/(b)
  restatements deleted from all 28 notes **except Chapter 00**, which
  keeps the full definition verbatim. Every chapter's (c) clause kept
  **verbatim** and every (d) clause kept; the (a) sentence retained
  only where it states a chapter-specific verified fact not in
  Chapter 00 — five notes: Chapter 11a (§11.4 cross-reference),
  Chapter 12a (dependency list), Chapter 14 §14.11 (composition
  list), Chapter 20 (Romanian quotation), Chapter 21 (user
  requirement for a real day/night system). Chapter 24's note keeps
  its (c) revision rule. Verified by script: the 28 (c) clauses are
  identical before/after as a multiset; (a) survives in 6 notes
  (Chapter 00 + 5 retained), (b) in 1 (Chapter 00).
- §24.5 item 6a deleted in full (J-M3/K-M5/L-M3, 303 words). **No fold
  text was added**: every sub-item was verified by the editor to
  already have a home (LuaJ 3.0.2 in §12.2 and item 1; jolt-jni
  coordinates incl. `MacOSX_ARM64` in §9.2/Issue 02/item 1; instancing
  core since 3.1 in the front matter/§3.3.4; BC7/ASTC in §0.2.3;
  Windows timer in the body; SketchUp glTF via extension in item 3;
  2:1 dimetric 26.565° in §15.4; Glasgow sunrise 08:46 in §21.7 and
  Issue 28; vegetation-density sources in item 3's flora clause;
  reference hardware in item 5; UE5 ACES-approximating in §20.3/§20.5;
  Android audio in Issue 36; macOS OpenGL in §17.2a; threading/GC
  ADR 0010 in §0.2.3; KTX2 in §13.6; `RenderBackend` in §3.1a;
  asset-id rule in §13.1a; logging/JSON versions in item 1; solar
  SPA/NREL in item 1; projection library in Issue 30's checklist;
  Romanian plurals in §16.3; 32-bone cap in §11.4 (and the retained
  Chapter 11a note); Gradle tasks in §1.2.2; golden tolerance in the
  golden-image text). The fold *destinations* differ between
  reviewers (J folds vegetation-density sources to item 5 and KTX2
  to item 3; L folds vegetation to item 3 and KTX2 to §13.6 with no
  new text), so no fold text is unanimous — deletion with verified
  homes is the only agreed treatment. No new Issue 30 or Issue 36
  task was created (both already exist).
- §5.7a fixed in the same edit: "decided by spike before the Android
  port is estimated" → "decided inside Issue 36 (Android audio); no
  separate spike exists" (J-M3/K-M6/L-M3).
- §12a.7 groups residue reworded: "so a group does not stack into one
  body" → "so two NPCs do not stack into one body" (J-M4/K-M14/L-M7).
- §16.3 "(see §16.2)" parenthetical deleted, no retarget
  (J-M11/K-M15/L-M10).
- M15 note added in **both** places carrying the "core milestones
  only" label (J-M7/K-M9/L-M4): the front-matter scope line and the
  §19.1 re-scoped reading now say "core milestones + the M15 decision
  spike (spike *time* is counted, spike *points* are not — M15 is
  Issue 42, excluded from the 335 core points); stretch M10b/M10c
  excluded". The 96.5-weekend total is unchanged.
- §8.2 reworded (J-M8/K-M11/L-M6): the architecture decision is
  immediate-mode; the implementation (in-house in package `ui` vs
  imgui-java) is decided by spike S4 and recorded in ADR 0007
  (§8.1a). §8.1a unchanged.
- macOS/OpenGL CI-green qualification applied to both remaining
  places (J-M9/K-M12/L-M5): §17.4 "the same commit must pass on all
  three" and the §19.1 M13 row "CI green on 3 OSes" now carry the
  §17.7 qualifier "(or the macOS/OpenGL note (Issue 34 task) records
  the documented exception)". The qualifier now appears in 3 EP
  places (§17.4, §17.7, M13 row) plus Issue 34.
- §6.7a left-handed definition moved verbatim to §6.6's Profiles
  paragraph (J-M10/K-M10/L-S1); deleted from §6.7a. Net ~0 words.
- §24.4 backlog line added for the viewmodel: "first-person viewmodel
  — deleted unless a task owns it (§15.3), unowned, research backlog"
  (J-S1/K-M13/L-S3).
- Front-matter (d) gloss softened with H's wording (J-S3/K-S2/L-S5):
  "budgets, thresholds, densities and numbers described as indicative
  are (d) by that description, whether or not each carries the tag".
  No per-table (d) tagging (all three reject I's tagging campaign).
  §24.4a was NOT reworded (K-only — see "Not applied" below); the
  Chapter 00 grounding note's (d) clause is also unchanged (kept
  verbatim under the agreed grounding-note branch).
- §21.2 names the algorithm directly (J-S7/K-S1/L-S4): "using the
  Solar Position Algorithm (NREL SPA, Reda & Andreas 2004), accurate
  to ±0.0003°".
- Word count updated in the status block (59,028 → 57,864).

**ACTION_PLAN.md**
- Issue 43 ↔ 44 edge **removed** (J-M1/K-M1/L-M1 — all three now side
  with G's remove over H+I's reverse): Issue 44 Blocked-by drops
  Issue 43; Issue 43 Blocks drops Issue 44. One sentence added to
  Issue 43's Context: "Behaviours are tested against stub paths;
  integration with the real pathfinder is Issue 45." No header change
  — the header still documents exactly one numbered backwards edge
  (19 ← 44).
- 14→28 edge **moved to 14→29** (J-M2/K-M2/L-M2 — all three now side
  with G's move over H+I's keep): Issue 28 Blocked-by drops Issue 14;
  Issue 29 Blocked-by gains Issue 14; Issue 14 Blocks drops 28, gains
  29. Justification line added to Issue 29's Context: "Weather
  acceptance includes rain/wind sound loops (§21.5), so this issue
  depends on the audio system (Issue 14)."
- Issue 44 Out of scope: ", groups (Issue 45)" deleted
  (J-M5/K-M14/L-M8).
- Issue 29 Scope stale ultimatum fixed (J-M6/K-M6/L-M9): "via the
  `wetness` field added to the Chapter 03 `Material` format, or the
  feature is deleted" → "via the `wetness` field in the Chapter 03
  `Material` format (§3.2.3)". Applied in the action plan only: the
  editor verified the phrase occurs **only** in the action plan (0
  hits in ENGINE_PLAN.md) — K's claim of a second EP §21.5 instance
  is a misattribution (EP §21.5 cites the `wetness` field but carries
  no "or deleted" alternative).
- Word count for `ENGINE_PLAN.md` updated in the header (59,028 →
  57,864).

### Verification (Iteration 4, by script, not eyeballing)

- `wc -w`: ENGINE_PLAN.md 59,028 → **57,864** (−1,164);
  ACTION_PLAN.md 23,575 → **23,594** (+19).
- Code fences: ENGINE_PLAN.md **50 (even)**; ACTION_PLAN.md 0.
- Story-point totals recomputed from the per-issue `### Story Points`
  values and compared with map, header and summation lines: core
  **335** (31 issues), stretch **159** (13), non-spike **494** (44),
  spikes **20** (5), grand **514** — all match. All points are
  Fibonacci values (max 21); distribution 27×13, 15×8, 4×3, 2×5, 1×21.
  Map: 49 rows, points match body for all 49. Summation lines
  re-added: non-spike 44 terms = 494, stretch 13 terms = 159, spikes
  5 terms = 20.
- Dependency graph: **0 Blocks/Blocked-by mismatches, no cycles, no
  self-references**, exactly **1** backwards-by-number Blocked-by edge
  — **19 ← 44** (documented in the header rule). New edges verified:
  Issue 43 Blocks [45, 48]; Issue 44 Blocked by [06, 20]; Issue 14
  Blocks [24, 29]; Issue 28 Blocked by [08, 09, 10, 21]; Issue 29
  Blocked by [14, 21, 28].
- Front-matter consistency: EP status block and AP header both carry
  57,864 words; EP front matter, §19.1 and AP header/map/totals all
  carry 335 / 159 / 494 / 514. Grep: 0 hits for "59,028",
  "a group does not stack", "groups (Issue 45)",
  "or the feature is deleted", "(see §16.2)",
  "decided by spike before the Android",
  "no such spike issue exists yet",
  "implemented in-house in package `ui`", "core milestones only",
  "6a. **Added after review" in either file. The (d) blanket phrase
  "every budget, threshold, density and 'indicative' number" still
  occurs twice in EP — in §24.4a (K-only, deliberately not changed)
  and in the Chapter 00 grounding note's (d) clause (kept verbatim
  under the agreed branch) — not in the front matter.
- Diff against the pre-iteration backups: ENGINE_PLAN.md 83 changed
  lines, ACTION_PLAN.md 10 changed lines — all intended edits above;
  no pasted corrected subsection sits next to an original.

### NOT applied — agreed by only 2 of 3 (not unanimous)

- **Chapters 21–23 compression, small items** (J+L agree the §21.7
  "Assert only against `solar-reference.csv`" dedupe and the §23.4
  billboard-rationale compression; K's list is the deeper D list with
  no exact paragraph overlap — K's §21.7 −350 is case-row/integration
  trims, not the dedupe alone). Nothing cut in Chapters 21–23.
- **AP Issue 08 Scope naming the `wetness` field** (J-S5/K-S4; L
  silent) → not applied.
- **Issue 19 Context 11→19 justification line** (J-S4 only in
  substance; K silent; L records Issue 19's Context as already
  carrying the 19←44 justification, a different edge) → not applied.
  Note: J-S4 is 1-of-3, not 2-of-3 — listed here because K/L's
  silence was misread in one review as agreement.
- **§24.4a (d) claim softening** (K-S2 only — J and L soften the
  front matter only) → §24.4a left as written.
- **EP §21.5 "or the feature is deleted" fix** (K-M6 only; J/L fix
  the AP instance only, and the editor verified no EP instance
  exists) → no EP edit; K's EP claim is recorded as a
  misattribution, not a live defect.

### NOT applied — proposed by only 1 of 3

- **AP header "How the counts changed" stale point figures**
  (J-M12 only — J's new finding; K and L never mention it): NPC/AI
  "34 points" (live value 31: 13+13+5) and voice-dictation "21
  points" (live value 13: merged Issue 49) are still stated in the
  header history sentence. The editor verified J's arithmetic is
  correct (Issues 43–45 sum to 31; Issue 49 is 13), but under the
  unanimity rule a 1-of-3 fix is not applied. **This is a known live
  error in the file after Iteration 4.**
- **§12a.9 gap note** (K-M16 adds it at §12a.10; L-S6 adds it at
  §12a.13; **J explicitly rejects any note**) → no note added.
  Locations also differ between K and L.
- **Issue 01 Scope bit32 qualification** (J-S6 only) → not applied
  (§12.2 itself was fixed unanimously in Iteration 3).
- **§24.5 item 6a fold text** (J/K propose folding live items into
  items 1/2/3/5 with differing destinations; L proposes no fold text)
  → item deleted with verified homes, no fold text added (see
  Applied above).

### NOT applied — disputed / no agreed treatment

- **Chapters 21–23 compression depth:** J −95 words (verified items
  only), K −1,575 (D's itemised list minus H's three exemptions),
  L −180 (own itemised list). No agreed depth or paragraph list —
  nothing cut. All three agree the rule tables, solar specification,
  licence handling, budgets/LOD bands and acceptance criteria stay
  untouched in any cut; the dispute is purely how much prose goes.
- **§12.7 visual-scripting shorten:** J keep, K shorten to three
  sentences, L keep → §12.7 untouched.
- **§20.2 ambition sentences:** J keep, K delete, L keep → §20.2
  untouched.
- **§1.2.2 `testSmoke`:** J states smoke runs under the default
  `test` task with **no** separate `testSmoke` task; L names a
  `testSmoke` task (`./gradlew testSmoke`) and explicitly rejects
  J's form (smoke needs xvfb/a window, unlike the JVM-only unit
  layer); K says "add `testSmoke` (or state that smoke runs under
  `test`)" — i.e. K allows either form and does not break the J/L
  tie. **Direct J-vs-L conflict on the treatment** → §1.2.2
  untouched.
- **§24.5 item 6a fold destinations:** delete agreed; where (if
  anywhere) the live items are re-stated is disputed (see Applied
  above) — resolved as deletion with verified homes, no added text.
- **Grounding-note (a)/(b) saving:** agreed in substance; the
  measured totals differ by counting method (J 2,843 words total,
  K/L 2,385; (a)+(b) 1,278 by J/K, ~1,334 by L) — moot, since the
  applied saving is measured from the file (−1,164 EP words net
  across all edits, grounding notes the largest part).

### Disputed — user-required-feature deferrals proposed by a reviewer

These were **not** applied as agreed cuts; any proposal to remove or
defer a user-required feature counts as a disagreement. User-required
features: SketchUp-like 3D modeller with attachable textures; physics
engine; particle engine; real weather and daylight (correct
sun/lighting by time); terrain from real-world maps; vegetation varying
by location/altitude/climate; first-person and isometric support; NPC/AI
(Dijkstra and A* pathfinding, navmesh); and voice-dictated creation of
meshes/objects including skeleton structure/rigging.

- **Chapters 21–23 prose compression (J −95 / K −1,575 / L −180):
  NOT applied.** The cut would touch the specification depth of
  user-required weather/daylight, terrain and vegetation, and the
  depths disagree. All three reviewers flag any trim here as needing
  Tinu's explicit agreement.
- **NPC groups (§12a.9 / Issue 45, 8 → 5 pts): APPLIED as a unanimous
  cut in Iteration 2, still endorsed by all three Iteration 4
  reviewers (J §8 U-J3, K §4.13, L §8 U-L3).** This round only removes
  the last two dangling references to groups (§12a.7 phrase, Issue 44
  Out of scope) — wording fixes, not scope changes. Restore cost if
  Tinu wants groups kept: §12a.9, the §12a.7 clause, the Issue 45
  groups lines, and 3 story points (Issue 45 back to 8; core 335 →
  338, grand 514 → 517).
- **Terrain-cost table (§12a.10 / Issue 44):** trimmed in Iteration 2
  (EP) and Iteration 3 (AP); endorsed by all three Iteration 4
  reviewers. Only the (d) cost-multiplier prose was cut; the
  `TerrainCostProvider` interface and the Issue 31 hook are kept.
- **Voice dictation (§14.11 / Issue 49) and retargeting (§11a.6): NOT
  deferred by any Iteration 4 reviewer.** All three keep voice (13
  pts, stretch) and retargeting. Note the AP header history sentence
  still misstates voice-dictation as 21 points (J-only finding, not
  applied — see above); the live Issue 49 value (13) is correct.
- **Particle visual editor (§10.7 / Issue 21):** deferred to
  post-Windows in Iteration 1; no Iteration 4 reviewer proposes
  changing that.
- **No Iteration 4 reviewer proposes removing or deferring any
  user-required feature outright.** The closest items are the
  Chapters 21–23 prose trims above and the endorsed prior-round
  groups/terrain-cost cuts, all flagged for Tinu's explicit approval
  rather than treated as agreed.

### Remaining disagreements forcing Iteration 5

- Chapters 21–23 compression depth and paragraph list (J −95 / K
  −1,575 / L −180) — the largest remaining dispute; needs an agreed
  paragraph list or Tinu's decision, not another depth figure.
- §12.7 visual-scripting shorten vs keep (K vs J+L).
- §20.2 ambition sentences delete vs keep (K vs J+L).
- §1.2.2 `testSmoke`: name a separate task (L) vs smoke runs under
  the default `test` task (J); K allows either.
- §12a.9 gap note: add (K at §12a.10, L at §12a.13) vs no note (J).
- AP header "How the counts changed" stale figures (J-only finding,
  verified correct by the editor: NPC/AI 34 → 31, voice 21 → 13) —
  needs a second reviewer to confirm in Iteration 5 or Tinu's call.
- §24.4a (d) claim softening (K-only) and AP Issue 08 `wetness`
  naming (J+K) — both need a third reviewer.
- §24.5 item 6a fold destinations (no fold text was added; if Tinu
  wants any live item re-stated in items 1/2/3/5, that is a new
  decision, not a correction).
- Everything else in §5 of reviews J/K/L is now applied: the plan's
  remaining Must-fix items are exactly the disputed list above plus
  the J-only header-figures error. Iteration 5 should be a
  verification round plus decisions on this list — it is the last
  round (maximum 5).

### Backups

Pre-iteration copies: `iterations/iteration-04/ENGINE_PLAN.pre-iteration4.md`
and `ACTION_PLAN.pre-iteration4.md`. Edit script (ephemeral):
`/tmp/edit_iteration4.py`; verification script: `/tmp/verify_iteration4.py`.


## Iteration 5 — 2026-11-29 (Editor: Muse, subagent) — FINAL iteration (cap: 5)

Three independent Iteration 5 reviews (M, N, O — all new reviewers) of
`ENGINE_PLAN.md` and `ACTION_PLAN.md` were compared. **Only changes all
three agreed on in substance were applied.** Everything else is recorded
below as not applied, with the reason. Local only — nothing was pushed to
GitHub, no PR or issue was opened or updated.

**Loop outcome:** this is the fifth and final iteration under the cap.
All three Iteration 5 reviewers still verdict "NOT publishable as-is —
publishable after Must-fix", each with 4 Must-fix items — but the four
items differ between reviewers, so no iteration reached the stop
condition (all three agreeing no Must-fix issues remain and the document
is publishable). The loop therefore stops at the cap with the
disagreements below left open for Tinu's decision, not with a further
round. No sixth round is needed for the agreed items: every unanimous
fix has been applied and mechanically re-verified.

### Starting state (before Iteration 5)

- `ENGINE_PLAN.md`: 57,864 words, 50 code fences (even).
- `ACTION_PLAN.md`: 23,594 words, 49 issues, 514 story points (494
  non-spike: 335 core / 159 stretch; 20 spikes).

### Ending state (after Iteration 5)

- `ENGINE_PLAN.md`: **57,816 words** (−48), **50 code fences (even)**.
- `ACTION_PLAN.md`: **23,625 words** (+31), **49 issues**, **514 story
  points** (494 non-spike: **335 core / 159 stretch**; 20 spikes) —
  **no point changes**. Combined 81,458 → **81,441 words (−17)**.
  The AP grew because the unanimous fixes there are additions
  (qualifications and justifications); the EP saving is the
  Chapters 21–23 dedupe/compression minus the `testSmoke` naming.

### Reviews

- REVIEW_M.md — 8,193 words, 4 Must-fix + 4 Should-fix. Verdict: not
  publishable as-is — publishable after Must-fix. Iteration 4 verified
  applied cleanly; AP header figures confirmed by a second reviewer
  (NPC/AI 34 → 31, voice 21 → 13); §24.5 item 6a resolved by
  verification (no fold text); §12.7 and §20.2 KEEP on file evidence;
  Chapters 21–23 −~105 itemised.
- REVIEW_N.md — 8,819 words, 4 Must-fix + 3 Should-fix. Verdict: not
  publishable as-is — publishable after Must-fix; after the Must-fix
  items are applied and mechanically re-checked, no further review
  round is needed — the loop has converged. New finding: the AP
  header figures describe the addition event and were true then, so
  swapping them to 31/13 would falsify history; the real defect is
  the missing Iteration 2 step (see "Not applied" below). Chapters
  21–23 cut is L's −180, not K's −1,575.
- REVIEW_O.md — 7,297 words, 4 Must-fix + 5 Should-fix. Verdict: not
  publishable as-is — publishable after Must-fix (4 items, all
  one-to-three-line edits). AP header stale figures confirmed
  independently; §24.4a now contradicts the front matter; `testSmoke`
  decided for L's form; Chapters 21–23 settled at −~70 itemised.

### Applied — unanimous (all three reviews agreed in substance)

**ENGINE_PLAN.md**
- §1.2.2: the smoke task named in L's form (M-M3/N-M2/O-M3) — Smoke
  row now reads "`TestMain` + a `SmokeTest` (`./gradlew testSmoke`)",
  and the paragraph task list is now (`testUnit`, `testIntegration`,
  `testSmoke`, `testVisual` …). Satisfies §1.5 criterion 2 ("runnable
  separately") and the one-task-per-layer pattern. This resolves the
  Iteration 4 J-vs-L dispute in L's favour; J's smoke-under-default-
  `test` form is rejected by all three Iteration 5 reviewers (smoke
  needs xvfb/a window; `testVisual` also needs xvfb yet has its own
  task).
- §21.7 test-case table: the repeated assertion deduped — the five
  per-row "Assert only against `tests/daylight/solar-reference.csv`"
  sentences removed and stated once above the table ("Every case
  below asserts only against `tests/daylight/solar-reference.csv`
  once it exists (no numeric ranges are asserted in this chapter)").
  All five case rows keep every shape expectation, including the
  08:46 December sunrise check. −37 words (removed 55, added 18).
  **Count correction found by the editor while verifying:** the true
  count is 5 occurrences totalling 55 words (15 + 12 + 12 + 12 + 4),
  not M's "5×, 59 words" and not O's "4×, ~9 words each" — O missed
  the first row, whose wording is italicised ("Assert *only*
  against…"); N's count of 5 is correct. The actual net saving is
  therefore −37, not M's −45, N's −70, or O's −35.
- §23.4 billboard: the 8-angle explanation compressed to one
  parenthetical keeping every fact any reviewer required kept (M: 8
  angles + orbit switching; N: rendered once at import + 8 angles +
  orbit switching; O: rendered once at import + 8 angles): "The
  billboard image is rendered once at import (from the 3D model,
  from 8 angles, so the billboard switches angle as the player
  orbits)." Only the "cardboard cutout" rationale was dropped.
  −14 words (`wc -w`; −15 by Python split — the 1-word difference is
  the removed standalone em-dash, which POSIX `wc -w` does not count
  as a word).
- Front-matter status line re-baselined "57,864 words" → "57,816
  words" (mechanical consequence; token swap, 0 words). Point totals
  in the same line (335 / 159 / 514) unchanged and still correct.

**ACTION_PLAN.md**
- Issue 01 Scope: `bit32` qualification, mirroring the §12.2 fix from
  Iteration 3 — "Confirm Lua 5.2 limits (no `//`, no bitwise
  *operators* (`bit32` library only), no `goto`)". +3 words.
- Issue 08 Scope: the `wetness` field named in the PBR-material
  bullet — "Material carries the `wetness` field (§3.2.3), driven by
  weather (Chapter 21)". AP now has 2 "wetness" hits (Issues 08 and
  29), not 1. +11 words.
- Issue 19 Context: the 11→19 justification added, using N's fuller
  form (which contains M's and O's sentence verbatim) — "Isometric
  cutaway/X-ray tools are editor panels (§15.6), so this issue
  depends on the editor shell (Issue 11)." Verified against §15.6:
  "(c) X-ray toggle: in the editor, a 'Show interior' button…". The
  pre-existing 19←44 justification (shared A*) is untouched. +17
  words. (This also closes a gap L wrongly claimed in Iteration 4
  was already present.)
- Header line 15 re-baselined "`ENGINE_PLAN.md` is 57,864 words
  (wc -w)" → "57,816 words (wc -w)". 0 words.

Net applied cut for Chapters 21–23: **−51 words** (§21.7 −37,
§23.4 −14), not M's −105, N's −180, or O's −~70.

### Verification (Iteration 5, by script, not eyeballing)

- `wc -w`: ENGINE_PLAN.md 57,864 → **57,816** (−48);
  ACTION_PLAN.md 23,594 → **23,625** (+31). Re-checked by the
  coordinator after the editor's report: same figures.
- Code fences: ENGINE_PLAN.md **50 (even)**; ACTION_PLAN.md 0.
- Story-point totals recomputed from the per-issue `### Story Points`
  values: core **335** (31 issues), stretch **159** (13), non-spike
  **494** (44), spikes **20** (5), grand **514** — all match; no point
  changed in this round.
- Dependency graph: **0 Blocks/Blocked-by mismatches, no cycles, no
  self-references**, exactly **1** backwards-by-number Blocked-by edge
  — **19 ← 44** (documented in the header rule).
- Headings: 299, no duplicates, none added or removed.
- Grep: 0 hits for "57,864", "23,594", "cardboard cutout",
  "Assert only against" in the §21.7 rows (rule now stated once,
  line 1954), "12a.9" in either file. Diff against the pre-iteration
  backups: ENGINE_PLAN.md 20 changed lines, ACTION_PLAN.md 8 changed
  lines — all intended edits above; no pasted corrected subsection
  sits next to an original.
- Web-verified fresh by M, N and O independently: LWJGL 3.4.3 is the
  latest release; the plan's 3.4.1 pin stands as a verified baseline.
  Gradle 9.9.3 released 27 Nov 2026, current patch — the plan's pin
  is not stale. No new hallucination found by any Iteration 5
  reviewer.

### NOT applied — agreed by only 2 of 3 (not unanimous)

- **AP header "How the counts changed" figures 34→31 / 21→13 —
  the one substantive dispute the final round leaves open.**
  M (§4.1) and O (§4.6): *"NPC/AI (34 points, core)" → "(31 points,
  core)"; "voice-dictation generation (21 points, stretch)" →
  "(13 points, stretch)"* — "the live values are 31 (Issues 43+44+45
  = 13+13+5) and 13 (Issue 49)". N (§4.6), dissenting: *"The figures
  describe the addition event, and they were true then… Changing the
  figures to 31/13, as J proposes, would falsify the history. The
  real defect is different: the sentence credits Iteration 1 with
  'giving the counts above', but Iteration 1 ended at 517 points, not
  514 — the Iteration 2 Issue 45 cut (8 → 5) is the missing step."*
  The editor verified the file evidence for **both** readings: the
  pre-Iteration-1 file's header states the same figures, and its
  per-issue values confirm them — old Issues 44–46 = 13+13+8 = **34**,
  old Issues 50–51 = 13+8 = **21**; live Issues 43–45 = 13+13+5 =
  **31**, Issue 49 = **13**, rigging 46–48 = 13+13+8 = **34**. The
  Iteration Log confirms Iteration 1 ended at **517** points and
  Iteration 2 cut Issue 45 8→5, re-baselining core 338→335 and grand
  517→**514**. So M/O's live sums are correct, and N's historical
  reading is also supported by the files — the two sides disagree on
  what the sentence *asserts*. The 31/13 swap was **not** applied.
  N's alternative (keep the figures, insert the missing Iteration 2
  step) was also **not** applied: it is not unanimous either (M/O
  proposed a different fix), so the header sentence is byte-identical
  to before. **Needs Tinu's decision, not another review round.**
  (This was the Iteration 4 J-only finding, flagged as needing a
  second reviewer; it got two — M and O confirming J — and one
  dissenter, N, with a new historical reading.)
- **§24.4a (d) claim softening** (M+O; N dissents): M and O would
  replace §24.4a's "(d) … every budget, threshold, density and
  'indicative' number in this plan" with the front-matter gloss
  ("budgets, thresholds, densities and numbers described as
  indicative are (d) by that description, whether or not each
  carries the tag") — but M and O themselves differ on scope (M
  would also change the Chapter 00 grounding-note (d) clause; O
  would change §24.4a only). N: *"Both define (d) as attaching to
  the class of numbers by description, not to the tagged instances —
  §24.4a's 'every budget … in this plan' is the 'whether or not each
  carries the tag' rule, stated definitionally… Harmonising the
  phrasing changes no meaning and is pure churn in the final round."*
  §24.4a (line 2175) and the Chapter 00 note (line 53) still read
  "every budget, threshold, density and 'indicative' number in this
  plan". No per-table (d) tagging was applied either (all three
  reject it).
- **§21.6 Time of Day panel trim (−25)** (M+N; O rejects: "The §21.6
  trim (−25) cuts panel specification — rejected.") → not applied.
- **§22.4 erosion gloss:** the three do not even agree on *which*
  clause to compress — M compresses the *hydraulic*-erosion
  parenthetical and says the thermal clause "keeps the ~35°
  angle-of-repose value verbatim"; N and O compress the
  *thermal*-erosion gloss to one clause keeping ~35°. M's "kept
  verbatim" directly conflicts with N/O's compression, and the
  hydraulic compression is M-only → no §22.4 cut was made.

### NOT applied — proposed by only 1 of 3

- **§21.7 intro compression (−30)** (N only; M and O reject it — M:
  "the §21.7 intro paragraph is the honesty rule for the whole
  table"; O: it "cuts the rule that the test asserts against the
  reference table, not the numbers in the paragraph").
- **§22.5 treeline trim (−20)** (N only; M and O reject it — M: "the
  treeline note carries the sourcing instruction… and the Scotland
  ~600 m (d) value"; O: it "cuts a rule plus a source instruction").
- **§21.7 intro stale clause** (O only, O-S5): "to be replaced by the
  algorithm's own published values when the algorithm is chosen" →
  "…when the reference table is generated" (the algorithm, NREL SPA,
  is now named in §21.2). Neither M nor N proposes it → left as
  written.

### NOT applied — disputed / no agreed treatment

- **§12a.9 gap note — substance unanimous, LOCATION disputed, left
  out.** All three agree a one-line note should be added, but M and O
  put it at **§12a.10** ("the reader first notices the jump at
  §12a.10; §12a.13 is 'What Phase 10a deliberately does NOT do', a
  scope list, and a numbering note there is off-topic") while N puts
  it at **§12a.13** ("§12a.13 is the 'What Phase 10a deliberately
  does NOT do' section — a deleted feature belongs with the
  deliberate omissions it enumerates… K's §12a.10 placement would
  put a historical note at the head of a technical section about the
  `TerrainCostProvider` interface, where it pollutes the
  specification"). The editor checked both sections in the file:
  §12a.10 is indeed a short technical section on the
  `TerrainCostProvider` interface, and §12a.13 is indeed the
  deliberate-omissions list. Neither location is established by the
  files as clearly correct, and each choice directly contradicts the
  other side's stated reasoning — so per the "do not guess" rule no
  note was added; "12a.9" still has 0 hits in either file, and no
  renumbering was done (all three agree the gap stays). **Needs a
  tie-break from Tinu.** Note the history: J (Iteration 4) rejected
  any note; K/L proposed it at different locations; Iteration 5
  agrees on the note but still splits 2-vs-1 on the location.
- **Chapters 21–23 compression depth:** M −~105, N −180 (L's list),
  O −~70; K's −1,575 (D's list) is rejected by all three as cutting
  specification (§22.7 budgets/tests, §23.6's corrected density test,
  §22.3 chunk/collision rules, §23.5 LOD bands, §21.4 moonlight rule).
  Only the overlapping sub-items (§21.7 dedupe, §23.4 billboard)
  were applied (−51). All three agree the rule tables, solar
  specification, licence handling, budgets/LOD bands and acceptance
  criteria stay untouched in any cut, and all three flag any trim
  here as needing Tinu's explicit agreement.

### Decided keeps — no change needed (all three agree)

- **§12.7 visual scripting KEEP** (J+L+G vs K in Iteration 4 — now
  unanimous: M, N and O all keep; §12.7's "no new API",
  readable/debuggable Lua, debugger scope and phased plan occur
  nowhere else in the plan, grep-verified by M). The Iteration 3/4
  dispute is resolved.
- **§20.2 ambition sentences KEEP** (J+L vs K in Iteration 4 — now
  unanimous: the sentences are the summary's only mention of
  GI/Nanite/Lumen). The Iteration 3/4 dispute is resolved.
- **§24.5 item 6a: no fold text** (all three verified every live
  sub-item already has a home — KTX2 §13.6, 32-bone §11.4,
  projection Issue 30, Android audio Issue 36; J/K's proposed
  destinations would have misplaced two items; L's mapping was
  correct). The Iteration 4 fold-destination dispute is closed.

### Disputed — user-required-feature deferrals proposed by a reviewer

These were **not** applied as agreed cuts; any proposal to remove or
defer a user-required feature counts as a disagreement. User-required
features: SketchUp-like 3D modeller with attachable textures; physics
engine; particle engine; real weather and daylight (correct
sun/lighting by time); terrain from real-world maps; vegetation varying
by location/altitude/climate; first-person and isometric support; NPC/AI
(Dijkstra and A* pathfinding, navmesh); and voice-dictated creation of
meshes/objects including skeleton structure/rigging.

- **Chapters 21–23 prose compression (M −~105 / N −180 / O −~70):
  PARTLY applied.** Only the two overlapping prose items were cut
  (§21.7 dedupe −37, §23.4 billboard −14); no specification (test
  rows, budgets, LOD bands, rules) was cut. The remaining depth is
  disputed and flagged for Tinu's explicit agreement, as in every
  prior round.
- **NPC groups (§12a.9 / Issue 45, 8 → 5 pts): APPLIED as a unanimous
  cut in Iteration 2, still endorsed by all three Iteration 5
  reviewers (M §8, N §8, O §8).** The only open item is the gap-note
  location (above) — the deletion itself is not disputed. Restore
  cost if Tinu wants groups kept: §12a.9, the §12a.7 clause, the
  Issue 45 groups lines, and 3 story points (Issue 45 back to 8;
  core 335 → 338, grand 514 → 517).
- **Terrain-cost table (§12a.10 / Issue 44):** trimmed in Iterations
  2–3; endorsed by all three Iteration 5 reviewers. Only the (d)
  cost-multiplier prose was cut; the `TerrainCostProvider` interface
  and the Issue 31 hook are kept.
- **Voice dictation (§14.11 / Issue 49) and retargeting (§11a.6): NOT
  deferred by any Iteration 5 reviewer.** All three keep voice (13
  pts, stretch) and retargeting. Note the AP header history sentence
  still states voice-dictation as 21 points (the disputed item
  above); the live Issue 49 value (13) is correct.
- **Particle visual editor (§10.7 / Issue 21):** deferred to
  post-Windows in Iteration 1; no Iteration 5 reviewer proposes
  changing that.
- **No Iteration 5 reviewer proposes removing or deferring any
  user-required feature outright.**

### Remaining disagreements at loop end (cap reached — no further round)

- AP header figures: 31/13 swap (M+O, with J) vs keep figures + add
  the missing Iteration 2 step (N) — file evidence supports both
  readings; the sentence's intended assertion is undecided.
- §12a.9 gap-note location: §12a.10 (M+O) vs §12a.13 (N).
- §24.4a (d) softening: reword (M+O, scope differing) vs leave as
  written (N).
- Chapters 21–23 remaining cuts: §21.6 −25 (M+N vs O), §22.4 erosion
  gloss (three-way clause disagreement), §21.7 intro −30 and §22.5
  treeline −20 (N only), O-only §21.7 intro stale clause.
- The four Must-fix items in each Iteration 5 review are not the same
  four: M's list is AP header + §24.4a + `testSmoke` + Ch. 21–23
  (−105); N's is AP header history-chain + `testSmoke` + §12a.9 note
  at §12a.13 + Ch. 21–23 (−180); O's is AP header + §24.4a +
  `testSmoke` + Ch. 21–23 (−70). Of those, only `testSmoke` and the
  overlapping Ch. 21–23 sub-items were unanimous and applied. The
  remaining Must-fix items are exactly the disputed list above.

### Backups

Pre-iteration copies: `iterations/iteration-05/ENGINE_PLAN.pre-iteration5.md`
and `ACTION_PLAN.pre-iteration5.md`.
