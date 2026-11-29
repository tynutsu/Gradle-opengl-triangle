# Fourth Independent Critical Review — ENGINE_PLAN.md and ACTION_PLAN.md

**Review of:** `docs/ENGINE_PLAN.md` (60,934 words, 2,238 lines) and
`docs/ACTION_PLAN.md` (23,862 words, 3,452 lines, 51 issues), local only, nothing
pushed to GitHub.
**Reviewer:** Reviewer 4 — independent expert reviewer, game engine design. I had
not seen any other reviewer's work for this round before starting.
**Date:** 29 November 2026.
**Reviewed against:** the second review (`ENGINE_PLAN_REVIEW_2.md`, 12,783 words,
verdict: NOT publishable as-is, publishable after Must-fix) — read **last**, only to
extract its §11.1 Must-fix list (15 items) and check each one against the files.
The first review (`ENGINE_PLAN_REVIEW.md`) was consulted only for its original
M-1–M-11 list, via the second review's §3 table and the first review's own §7.1
and §10.6. No conclusion below is copied from either review: every item was
re-verified from the files themselves, by grep, by script (word counts, point
summation, dependency-graph analysis), and by web search where a claim was
contested. Where I agree with the second review I say so with my own evidence
(line numbers re-found by me); where I disagree I say so explicitly (§2, item
M-6; §3.7).
**Scope:** the two plan files in full. This review does not edit either plan file
and does not push anything.

---

## 1. Verdict: NOT publishable as-is — publishable after the Must-fix list in §4.1

The plan got materially better in this round, and the improvement is real, not
cosmetic. The second review's central complaint — fixes pasted next to originals —
has largely been answered in the body: the ~20 contradictions and ~30 wrong
cross-references I re-checked are almost all gone, the dependency graph is now
exactly consistent (0 mismatches, no cycles, no backwards edges, verified by
script over all 51 issues), the story-point arithmetic recomputes exactly
(543 / 523 / 356 / 167 / 20), and the three new sections (Chapter 11a Skeleton /
Rigging, Chapter 12a NPC / AI, §14.11 voice-dictation generation) are honest,
well-scoped additions that fit the architecture instead of fighting it.

But the plan cannot be published as-is, for a reason that is the same defect
class in a new location: **the front matter now contradicts the body it
introduces.** The first two pages assert figures the body disproves — stretch is
"146 points" (front matter, line 5) while the body and the action plan say 167;
"39 issues + 4 spikes" (M-2, line 18) while the plan now has 51 issues and 5
spikes; "25 draft chapters" (line 3) while the plan now has 27 chapters; "(d)
labels applied throughout" and "no new corrective subsections were added"
(line 29) while eight chapters carry zero inline `(d)` labels and the file still
contains ~15 corrective "a" subsections, a duplicated §23.2, and 22 occurrences
of the word "deleted" after the front matter. A reader who opens the file is
misled on the first screen, in exactly the way the second review said was
blocking. Every Must-fix item in §4.1 is mechanical — fix a number, delete a
paragraph, add eight rows to a table, re-size one milestone — and none requires
a structural rewrite. After §4.1 is applied and re-checked mechanically, the
plan is publishable as the clearly-labelled aspirational design proposal it
claims to be.

**Do not merge or publish before §4.1 is applied.** The Should-fix items (§4.2)
should be done before the first milestone is worked, not necessarily before
publishing. The cut / defer / merge list in §2 should be decided at the same
time as §4.1, because it is the only thing that stops the next round from being
bigger than this one.

### Top 5 findings

1. **Front matter vs body (Must-fix, §4.1 M4-1).** Stretch "146 points",
   "39 issues + 4 spikes", "25 draft chapters" are all stale after the new
   scope; the body says 167 / 51 / 27. The change-history paragraphs (lines
   13–31, ~1,070 words) are the source of most of it and should be deleted,
   not updated — a plan should not carry its own edit history.
2. **Growth without re-baselining (Must-fix, §4.1 M4-6; §2).**
   54,619 → 60,934 words (+6,315, +11.6%); 43 → 51 issues; core 288 → 356
   points (+68, all of it rigging + NPC/AI into M8) — but M8 is still sized
   6–8 weekends, the 93-weekend total is unchanged, and the Issue map still
   lists only the original 43 issues. The new scope was added; its cost was
   not.
3. **The action plan's core defect is fixed; its residue is small and specific
   (§3.2).** "Blocks" is now exactly the inverse of "Blocked by" (0 mismatches,
   down from 20), there are no cycles and no backwards edges, and every total
   recomputes. Remaining: the `jolt-jni-*` wildcard survives in Issue 02
   (ACTION_PLAN.md line 149) although the engine plan now names the real
   artifacts, and Issues 08 and 17 carry `needs-spike` with no spike in their
   "Blocked by".
4. **The new chapters are good — and carry four fresh defects (§3.7).**
   Chapter 12a §12a.6 cites "Terrain costs (12a.8)" for a section that is
   §12a.10; Chapter 11 §11.4 invents a "Phase 9a/9b" that exists nowhere else;
   and A* is specified and estimated twice (grid A* in Issue 19, navmesh A*
   in Issue 45). None of this is structural; all of it is one-line or
   one-decision fixes.
5. **The `(d)` claim is false for eight chapters (§3.6).** Chapters 02, 08, 13,
   15, 16, 18, 20 and 21 contain zero inline `(d)` labels, although each
   contains unlabelled indicative numbers (Chapter 21: 30 s blends, 600×
   time-scale, colour temperatures; Chapter 15: 0.8 s transitions, LOD
   distances). Either tag them or withdraw the front-matter claim that `(d)`
   is "applied throughout".

### Review 2 Must-fix re-verification (its §11.1, items 1–15)

Re-checked from the files, not from the review's word. **11 applied, 4 partial,
0 not applied** — genuine progress over the second review's 0-of-11-clean, but
the four partials are all in the Must-fix list again below.

| # | Second-review Must-fix | Verdict | Evidence (re-found) |
|---|---|---|---|
| 1 | Rewrite §0.5 and §0.3.3 | **Applied** | §0.3.3 now points to Chapter 20; §0.5 covers Chapters 13–16, 19, 21–23; one "Chapter 20" bullet (UE5), milestone table → Chapter 19. |
| 2 | Fix §4.1 pointers, Ch. 01–08 | **Applied** | All of X-3–X-11 gone by grep: saves → Ch. 16, `Animator` → Ch. 11 (line 346), Nanite → Ch. 20, hot-reload → Ch. 13, MP3 → Ch. 13, touch → Ch. 18, language/i18n → Ch. 16, "see §0.6 note" deleted. |
| 3 | Fix §4.1 pointers, Ch. 09–24 | **Applied** | X-12–X-21 gone by grep. One imprecision remains, downgraded to Should-fix: §18.2 (line 1827) says assets are "compressed per platform, Chapter 14" where the owner is Chapter 13 §13.6. |
| 4 | Delete stale §4.2 paragraph, renumber | **Applied** | One §4.2 only. The old sentence survives solely as a quotation inside the decision paragraph ("the old sentence … is deleted", §4.2) — meta-text residue, not a live contradiction; see §2, cut C-2. |
| 5 | Resolve C-2–C-27 contradictions | **Partial** | Body contradictions resolved in substance: Lua API generalised (`setFlag`/`getFlag`, §12.3, including the `lantern.lua` example); UV rule (§13.3 matches §13.1a); asset-id table published (§13.1a) and §13.2's examples path-relative; compression owner single (§13.6); axis colours (§14.3 now Y-up per §14.2a); two-bone IK consistently in Chapter 11a (§11.9); save seed deleted from the test (§16.6); coverage gate qualified (§16.2a); colour-blind single filter (§16.5 table); PHYSICS_WORLD capped at 1,000 (§10.6); HDR fallback conditional on the (c) claim (§3.1a/§3.10); light budget as load error (§3.3.1, "16 includes the 5 shadowed lights"); point shadows cut (§3.3.2); §20.3 restated as diagnostics/provisional (§20.3, §3.6); ACES "approximating" (§20.3); CSG glossary fixed (§24.2); `Camera.setMode` in the API table (§12.3); CI gate trend-only until baselined (§17.4); blind A/B gone from R10 (only historical mention is front-matter line 21); duplicate-name rule consistent (§2.8/§2.4.1); §0.2 verified/not-verified handled by the grounding note + §0.2.3; audio threading one model (§5.3, line 716); ZIP+MSI split (§18.2/§18.2a/§18.5); B-rep spike pointer honest (§14.2a: checklist inside Issue 25, no standalone spike); 32-bone cap justified (§11.4: 32 × mat4 ≈ 2 KB, within 3.3 minimum uniform limits). **Residues:** §12.3 still calls `Audio.play("audio:sfx/collect-chime.wav", …)` — a colon-form id for a game file asset, which §13.1a reserves for built-ins only (M4-9); headings still carry H-numbers (§12.2 "(H1/H2)", §14.2a "(H14/H15)", §6.7a "(H32, fixed)"); §11.7's door-hinge rule ("enforced by the importer with a WARN") is still stated in no chapter but Chapter 11 (§13.3 has no such row). |
| 6 | Fix SPA ±0.0027° and jolt-jni coordinates; "OpenGL 3.3/3.3" typos | **Partial** | Engine plan: fixed. SPA is ±0.0003° (front matter, line 20); jolt-jni per-platform artifacts named in §9.2 (line 1044) and §24.5 item 6a; no "3.3/3.3" remains. **Action plan: not fixed.** Issue 02, Scope (ACTION_PLAN.md line 149) still says: "Resolve `com.github.stephengold:jolt-jni-*` (desktop e.g. 8.0.0)" — the wildcard that will not resolve in Gradle/Maven. (M4-3.) |
| 7 | Milestone premises | **Partial** | "301 points" is gone from the body (only historical mention is front-matter line 29, quoting the second review); M9/M10/M14 numbers are now in the table (M9 9 wk, M10a–c together 10 wk, M14 10 wk); M12 reconciled as an 8-weekend rework allowance, not "no work block"; cadence stated (§19.1: one focused weekend every 2–4 weeks → 186–372 weeks ≈ 4–7 years); points system cross-referenced, not redefined. **Not done:** M8 absorbed the new rigging + NPC/AI scope (+68 core points) with no size change (M4-6). |
| 8 | Qualify Android re-promises | **Partial** | §18.5 (M6 "Windows closed test only"), §18.6 (Android "deferred"), §17.5 release checklist ("Windows (Android only after the deferred port)"), §19.2 M14 ("No phone/store step") are all qualified. **Residues:** §0.7(4) still lists Android-from-Google-Play as an unconditional success criterion (M4-7); §19.2's M10 bullet still lumps garden + sunrise + rain + hillside into one milestone although M10b/M10c are stretch after Windows ships (Should-fix S-8). |
| 9 | OpenGL 3.3 labelling slips | **Applied** | §0.1/§0.2/§0.2.3 consistently say 3.2-era triangle, 3.3 core from Phase 2; Chapter 20 grounding note says the same; §24.5 item 6 says the same. |
| 10 | Apply (d) inline in Chapters 01–08 | **Partial** | Chapters 01, 03, 04, 05, 06, 07 now carry inline (d) labels (4, 5, 1, 4, 2, 2 respectively). **Chapters 02 and 08 carry zero.** Beyond the required range the same gap continues: Chapters 13, 15, 16, 18, 20, 21 also carry zero (see §3.6). |
| 11 | Decide the Phase 4–6 UI interim | **Applied** | §5.8: audio settings JSON-only in Phase 4, controls in Phase 7; §7.7/§7.10: Video-tab controls are a Phase 7 acceptance; §6.6 remapping interim is stated the same way (JSON/profile editing before Phase 7). |
| 12 | Split Phase 2 acceptance by sub-phase | **Applied** | §3.8 now has separate 2A / 2B / 2C "done when" lists plus a whole-phase clause. |
| 13 | Fix Issue 43 classification | **Applied** | ACTION_PLAN.md header restated: 5 spikes (01–04 + 43), 46 non-spike, 523 points; "Phase 15" is gone (Issue 43 is "[Phase 14]"). |
| 14 | Fix backwards edge Issue 24 → 22 | **Applied** | Issue 24 "Blocked by" now includes Issue 22; Issue 22 "Blocks" includes 24. |
| 15 | Reconcile all 20 Blocks/Blocked-by mismatches | **Applied** | Recomputed by script over all 51 issues with correct same-line parsing ("Blocked by: … Blocks: …"): **0 mismatches**, no cycles, no backwards "Blocked by" edge. Header now defines "Blocks means direct only". |

---

## 2. TOP PRIORITY — Cut / defer / merge list

The user's key concern is the growth: 54,619 → 60,934 words (+6,315, +11.6%)
and 43 → 51 issues in one round, with none of it a review remediation — all of
it new scope requested by Tinu (Chapters 11a/12a, §14.11) plus fix-verbiage.
The new chapters are good and I do **not** recommend cutting them: rigging,
NPC/AI and voice dictation are the user's explicit requirements, they are
well specified, and Chapters 11a/12a are the best-labelled chapters in the
file (Chapter 12a carries 25 inline `(d)` labels; Chapter 11a carries 9).
The growth to attack is review-history verbiage, duplicated scaffolding, and
double-counted scope — not the user's features. No new feature is proposed
anywhere in this review.

### 2.1 CUT — delete outright

| # | Cut | Location | Rationale | Impact / saving |
|---|---|---|---|---|
| C-1 | The entire "Changes made after review" front matter (both blocks) | ENGINE_PLAN.md lines 13–31 (~1,070 words), plus "What was not changed" (lines 33–34) | This is review history, not plan content. It is also the single largest source of stale figures in the file: it asserts "146 points", "39 issues + 4 spikes", "25 draft chapters", "(d) applied throughout", "no new corrective subsections" — every one of them false against the current body (§3.8). Updating the numbers instead of deleting the block just creates the next round's stale figures. Move it, if it must be kept, to a separate `docs/review-history.md`; the plan itself needs three lines: status, word/point totals, pointer to the reviews. | ~1,100 words. Removes the whole class of front-matter staleness. No UE5-goal impact: zero technical content. |
| C-2 | Edit-history meta-sentences inside the body ("…is deleted", "…corrected (H…)") | ENGINE_PLAN.md body: 22× "deleted", 10× "corrected" after the front matter; e.g. §4.2 ("the old sentence … is deleted"), §16.2 ("The save's 'random seed state' is deleted — see §16.2a"), §5.3 ("The earlier 'or the main thread…' alternative is deleted"), §12.2 heading "(H1/H2)", §14.2a heading "(H14/H15)", §6.7a heading "(H32, fixed)" | A plan states what *is*; these sentences state what *used to be*. They are the residue of the paste-next-to-originals pattern the second review condemned, now in miniature: the correction is narrated instead of performed. Deleting them changes no rule — the rule itself (e.g. the seed is absent from §16.2's contents list and from the §16.6 test) already stands on its own. | ~400 words across the file; large readability gain. The H-numbers are undefined in the plan (no H-table exists); deleting them loses nothing a reader of this file alone could use. |
| C-3 | Duplicate §23.2 heading + banner paragraph | ENGINE_PLAN.md lines 2078–2080: two sections both numbered §23.2 — the first a banner ("all densities/sizes are (d) unmeasured placeholders … name the regional flora reference … moved into this chapter"), the second the real rules section | Same merge pattern again: a corrective banner pasted as a heading above the original. Keep the second §23.2; fold the banner's one substantive instruction (name the regional flora reference) into §24.5 item 3, where it already lives, and delete the first heading. | ~120 words + one duplicate section number. Fixes the only duplicate section number in the file (verified: §23.2 is the sole duplicate; all other repeated numbers are legitimate sub-sections, e.g. §1.2.1–§1.2.7). |
| C-4 | Per-chapter "Grounding note" repetition | ENGINE_PLAN.md: 28 grounding notes, one per chapter | Each note repeats the (a)/(b)/(c)/(d) taxonomy and then restates chapter-specific (c) items that are already consolidated in §24.5. Keep the full note in Chapter 00 (the definition) and keep a one-line chapter-specific (c) pointer where a chapter has one; delete the other ~25 boilerplate notes. | ~1,500 words. No information loss: §24.5 is the consolidated list and is the better home for every (c) item. |
| C-5 | §20.4 "beat UE5" provisional target numbers | ENGINE_PLAN.md §20.4: "(ΔE* ≤ 3, PSNR ≥ 32 dB, SSIM ≥ 0.90, editor start < 5 s, hot reload < 2 s, shipped game < 200 MB / < 1 GB RAM)" | These are the exact numbers M-5 deleted as pass thresholds, re-introduced as "provisional targets to be calibrated". Retaining the numbers re-creates the claim the reconciliation was meant to kill, and §20.3 already says thresholds are not fixed until the first measurement exists. Delete the numbers; keep one sentence ("beat targets are set after the first measurement"). | ~80 words. Removes the last live contradiction of the M-5 reconciliation. |
| C-6 | §0.4 short module map | ENGINE_PLAN.md §0.4 | The section admits its own map "omits `modelling`, `weather`, `terrain`, `vegetation`, `camera` and `profiling`" and defers to §24.1 as the single source of truth. An incomplete map that a reader must not trust is worse than no map. Delete the tree; keep the dependency rule paragraph (which is genuinely useful) and the pointer to §24.1. | ~350 words. §24.1 remains the one map. |

**Cut subtotal: ~3,550 words**, taking the plan from 60,934 to ~57,400 words
with zero technical content removed.

### 2.2 DEFER — move out of the shippable core / out of the milestone it sits in

| # | Defer | Location | Rationale | Impact |
|---|---|---|---|---|
| D-1 | §19.2's M10 bullet (garden + sunrise + rain + hillside) | ENGINE_PLAN.md §19.2, "M10" bullet | The milestone table splits M10 into M10a (cameras), M10b (weather, stretch), M10c (terrain + vegetation, stretch) — but §19.2's narrative bullet still describes all four arriving together at "M10". The bullet is the only place the stretch chapters are presented as a milestone demo. Rewrite it to M10a only; M10b/M10c demos belong in the stretch section. | No point change (already stretch). Removes a re-promise of deferred scope. |
| D-2 | §0.7(4) Android-from-Google-Play as a success criterion | ENGINE_PLAN.md §0.7 | Android is stretch (Issues 37–40, 42 points, "after Windows ships"). Listing it as one of six conditions for "the plan succeeds" makes the plan fail by its own test until a deferred port is done. Move it to the stretch list under §0.7; success = Windows shipped + Android honestly deferred. | No point change. Aligns the success test with the milestone table. |
| D-3 | Behaviour trees, facial rigging, motion capture, dialogue system, flying/swimming NPCs | Chapters 11a §11a.9, 12a §§12a.2/12a.13, §14.11 | Already deferred in the text — **confirm the deferral and do not let the next round re-add them.** They are named here only because each is the most likely scope creep for its chapter: a behaviour-tree editor, a face rig, and a dialogue system are each a chapter-sized project. No action needed beyond holding the line. | 0 points. Prevents the next +6,000 words. |
| D-4 | The full detail of Chapters 21–23 (weather, terrain, vegetation) to a separate stretch document — **option for the author, not a unilateral cut** | ENGINE_PLAN.md Chapters 21–23 (5,830 words combined) | Even after the C-1–C-6 cuts the plan is ~57,400 words against the action-plan header's own stated range of 45,000–55,000 words. The honest options are (a) restate the range to ~57,000 and keep the detail, or (b) move Chapters 21–23 to a stretch companion document, keeping a two-page summary each in the main plan. I recommend (a): the detail is good and the stretch chapters are the most honest in the file. But the range in the ACTION_PLAN.md header must then be corrected — it currently says the plan is 60,934 words against a 45,000–55,000 total, which reads as an overrun. | (a) 0 words cut, one number corrected. (b) ~4,500 words cut from the main plan. Either way the UE5 goal is unaffected: all three chapters are already stretch, after Windows ships. |

### 2.3 MERGE — combine what is specified or estimated twice

| # | Merge | Location | Rationale | Impact |
|---|---|---|---|---|
| M-1 | Issues 50 + 51 (voice dictation) into one 13-point issue | ACTION_PLAN.md Issues 50 (13 pts) / 51 (8 pts) | Issue 51 is "run Issues 47–48 (auto-rig, retargeting) on a dictated character + the editor accept loop". The auto-rig and the walk-cycle preview already have acceptance tests in Issues 47/48; the accept/discard loop is a small editor behaviour, not an 8-point system. One issue ("Dictation pipeline + verify/accept loop", 13 points, stretch) with Issue 51's acceptance bullets folded in. | −8 points: stretch 167 → 159, grand total 543 → 535. One fewer issue to track. §14.11 unchanged (it already describes one pipeline). |
| M-2 | Grid A* (Issue 19) into navmesh A* (Issue 45) — **decision needed; I disagree with the previous round's decision here** | ACTION_PLAN.md Issue 19 (13 pts); ENGINE_PLAN.md Chapter 15 §15.4a, Chapter 12a §12a.5 | A* is specified twice and estimated twice: Issue 19 carries grid A* for click-to-move at 13 points, and Issue 45 carries Dijkstra + A* + navmesh at 13 points. Issue 19's own text admits the duplication ("grid A* is specified in Chapter 15 and Chapter 12a §12a.5"). The previous round explicitly decided "A* stays in this issue at 13 points" and deleted the conditional re-pointing; I have re-checked the two specifications and they are the same algorithm on different graphs. One implementation in `ai.pathfinding` (Issue 45), consumed by click-to-move (Issue 19); Issue 19 drops to 8 points. If the author rejects this, the fallback is to state in both issues that the 13 points in Issue 19 contain **no** new algorithm work (consumer only) — but then the points are wrong in the other direction. | −5 points: core 356 → 351, grand total 543 → 538 (or 535 → 530 combined with M-1). Removes the only duplicated algorithm in the plan. |
| M-3 | §11.7a into §11.7; §16.2a into §16.2/§16.3/§16.5 | ENGINE_PLAN.md §§11.7a, 16.2a | Both "a" subsections are three-to-five-sentence corrections that now duplicate their parent section's content (the seed deletion, the coverage-gate scope, the colour-blind rule are all already stated in §16.2/§16.3/§16.5/§16.6). Fold the sentences into the parent and delete the subsection — the same treatment already applied to §4.2/§12.2's duplicates. Do **not** do this for the "a" sections that carry real content (§3.1a `RenderBackend`, §13.1a asset-id rule, §14.2a geometry engine, §4.2a dock, §5.7a Android audio, §6.7a queue semantics, §8.1a spike, §15.4a) — those are specifications, not corrections, and should be renumbered as ordinary sections instead. | ~150 words. Removes two more corrective layers. |
| M-4 | The `phase-14` catch-all label into honest milestone labels | ACTION_PLAN.md Issues 18–19, 25–32, 36–43, 50–51 (map table + per-issue Labels) | `phase-14` currently labels cameras (M5/M10), fidelity (M12), publishing (M14), stretch chapters, and voice — five different milestones under one label. The header already apologises for this ("deliberate catch-all"). Replace with the milestone the issue actually belongs to (`milestone:M5`, `M10`, `M12`, `M14`, `stretch`) and keep `phase-14` only for genuine Phase 14 work (Issues 36, 43). | No point change. Stops the label from actively misleading a reader filtering by phase — which is the point of labels. |
| M-5 | Issue 41 + 42 (fidelity) — **considered, rejected** | ACTION_PLAN.md Issues 41 (13, `type:chore`) / 42 (8, `type:docs`) | I considered merging the harness and the first-measurement report. Rejected: different types, different skills (build the harness vs write the gap report), and the split is what makes the first measurement a reviewable artefact. Recorded here so the next reviewer does not re-litigate it. | No change. |

**Net effect of §2 if the author accepts C-1–C-6, D-1–D-2, M-1–M-2:**
60,934 → ~57,400 words; 51 → 50 issues; grand total 543 → 530 points
(core 356 → 351, stretch 167 → 159, spikes 20 unchanged). The UE5 goal is
unaffected: nothing cut or deferred is on the path to matching UE5 on the
reference scene, and nothing deferred was ever in the shippable core.

---

## 3. Fresh independent verification

Method: I read ENGINE_PLAN.md and ACTION_PLAN.md in full, ran the mechanical
checks below by script, and web-verified the contested external claims. The
second review was read only after my first mechanical pass, to extract its
§11.1 list; the first review only for its M-1–M-11 list. All line numbers are
from the files as reviewed.

### 3.1 Scope arithmetic — points: exact. Milestones: one hole

**Story points (recomputed from the per-issue `### Story Points` values, not
from the headers).** All 51 issues are Fibonacci (3, 5, 8, 13, 21; nothing
above 21). Grand total **543** = 523 non-spike + 20 spike (3+3+3+3+8).
Non-spike **523** = core **356 across 32 issues** (05–24, 33–36, 41–42, 44–49)
+ stretch **167 across 14 issues** (25–32, 37–40, 50–51). The Issue-map table
recomputes to the old totals (146 stretch / 288 core) only because it still
lists just Issues 01–43 — see M4-2. The header's restatement of the second
review's AP-1 correction is itself correct: old core 296 included the 8-point
Issue 43 spike; restated core was 288; 288 + 34 (NPC/AI) + 34 (rigging) = 356.
✓. One at-cap warning survives: Issue 09 is 21 points, exactly at the cap, and
its own Context still carries the split-out warning — but unlike the second
review's finding, the promised IBL acceptance bullet **is now present** in
Issue 09's Acceptance Criteria ("Split-sum IBL (2B-ii): irradiance + BRDF LUT
… prefiltered specular present, or its deferral to Phase 13 recorded"), so the
A-5 defect is fixed and the split is a judgement call, not a missing test.

**Milestones (Chapter 19, §19.1).** The midpoint sum re-adds correctly:
1 + 2.5 + 7 + 2.5 + 7 + 7 + 3.5 + 7 + 7 + 9 + 10 + 3.5 + 8 + 5 + 10 + 3 = 93
weekends / ~740 hours, and the cadence behind "4–7 years" is now stated
(one focused weekend every 2–4 weeks). **The hole is M8.** In the second
review M8 ("Animation + scripting", Phases 9–10) was 6–8 weekends. M8 is now
"Animation + scripting + rigging + NPC/AI" (Phases 9–10a) — four chapters,
+68 core points — at the same 6–8 weekends, midpoint 7. For comparison M7
(physics + particles, 26 points) also gets 7, and M2 (rendering 2A–2B, 34
points) also gets 7. Either M8 grows to ~10–11 weekends (93 → ~96–97 total;
the 4–7 year claim survives unchanged) or scope moves out of M8. The plan
cannot keep both the new chapters and the old size. (M4-6.)

**Chapter map ordering.** The front-matter map lists chapters in the order
…, 11, 11a, **12a, 12**, 13, … — Chapter 12a before Chapter 12. The chapters
themselves are in the same order in the file (11a, then 12, then 12a — the
headings run 11, 11a, 12, 12a in the body, correctly). The map table has them
swapped. One-line fix, in M4-1's batch.

### 3.2 Dependency graph — clean, for the first time

Parsed correctly (the two fields share one line: "Blocked by: … Blocks: …",
so a naive line-based parse invents edges — my first script did exactly this
and reported phantom cycles; the corrected parse splits on "Blocks:"):

- "Blocked by" graph: **no cycles, no backwards edges** (every blocker is
  lower-numbered), no self-references.
- "Blocks" vs "Blocked by": **0 mismatches across all 51 issues** (second
  review: 20). The header's definition ("Blocks means direct only … If
  'Blocks' and 'Blocked by' disagree, 'Blocked by' wins") is now honoured by
  the data.
- Issue 24's old backwards edge is gone (it is now blocked by Issue 22, as
  the second review's AP-2 required).

Residues, both label-vs-dependency rather than graph errors:

- **Issues 08 and 17 carry `needs-spike` with no spike in "Blocked by".**
  Issue 08 (Rendering 2A) needs the RenderBackend spike, Issue 03; Issue 17
  (UI) needs the imgui-java spike, Issue 04. Contrast Issues 20, 24, 37,
  whose `needs-spike` labels do match a spike in "Blocked by" (02, 01, 03).
  Add the edge or drop the label (M4-11). The second review's A-6 instance
  of this pattern (Issue 41) is fixed — Issue 41 no longer carries
  `needs-spike`.
- **Issue 44 (NPC behaviours) is not blocked by Issue 20 (physics)**, although
  its perception model (§12a.3) is raycasts against the physics world and its
  steering (§12a.7) drives the Chapter 09 character controller. Issue 45
  (pathfinding) correctly is blocked by Issue 20. Add Issue 20 to Issue 44's
  "Blocked by" or state why perception can be built before the raycast API
  exists. (Should-fix S-9.)

### 3.3 Cross-references — old ones fixed, four new ones introduced

I re-ran the second review's X-list by grep: **every X-1–X-25 item is fixed in
the body**, including the three-instances pointer (§7.6/§7.11/§8.7 language →
Chapter 16), the §2.3.2 `Animator` row (now "See Chapter 11"), and the
§17.5 save/house-test pointers (now Chapter 16 / Chapter 14 §14.9). The
reading guide (§0.5) now covers every chapter. Four **new** wrong pointers
were introduced in this round's own edits:

| # | Location | As written | Correct |
|---|---|---|---|
| N-1 | ENGINE_PLAN.md §12a.6, line 1466 | "Terrain costs **(12a.8)** plug into the navmesh" | Terrain costs are **§12a.10**; §12a.8 is patrol/track/flee. |
| N-2 | ENGINE_PLAN.md §11.7a, line 1286 | "replaced by an imported glTF cycle in ACTION_PLAN **issue 13**" | Issue 13 is "[Phase 3c] Editor: play mode". The animation issue is **Issue 23**. |
| N-3 | ENGINE_PLAN.md §12.2, line 1353 | "The scripting guide … is owned by ACTION_PLAN **issue 14**" | Issue 14 is "[Phase 4] Audio". The scripting issue is **Issue 24**. |
| N-4 | ENGINE_PLAN.md §11.4, line 1264 | "retargeting are Chapter 11a **(Phase 9a/9b** …)" | There is no Phase 9b anywhere in the plan, the map, or the action plan. Delete "/9b". |

Two further pointer-adjacent defects, both pre-existing and still open:

- **§12.3 vs §13.1a (C-4 residue, narrow).** §12.3's example calls
  `Audio.play("audio:sfx/collect-chime.wav", …)`. §13.1a's one table reserves
  the `audio:sfx/…` colon form for *built-in engine sounds only* ("e.g.
  `audio:sfx/click`"); a game file asset must be written `audio/sfx/…`. The
  collect-chime is a game asset, so the example violates the rule it sits
  next to. Change the example to `audio/sfx/collect-chime.wav` (M4-9).
- **§13.1a's own text** contains a copy slip in the same paragraph: "A file
  asset never uses a prefixed id — `audio/sfx/footstep-01.wav` (a file) is
  written `audio/sfx/footstep-01.wav`, not `audio/sfx/footstep-01.wav` with a
  colon." The second and third forms are identical strings; the "not" form
  should read `audio:sfx/footstep-01.wav`. One-character fix, in M4-9's batch.

### 3.4 Contradictions remaining in the body

Beyond §3.3 and the front matter (§3.8), I found three live contradictions
and two near-contradictions:

1. **Left-handed profile (§6.6 vs §6.7a).** §6.6 (line 836) ships `Left-handed`
   as one of "at least three shipped profiles". §6.7a (line 857) says "The
   'Left-handed' profile is a *saved remap*, not a first-class profile". Both
   cannot be true. This is the second review's N-13, unaddressed. (M4-10.)
2. **Widget return convention (§8.1a vs §8.3, and §4.2).** §8.1a (line 963)
   states the rule: "`toggle`/`slider` return the *new value* — pick one
   convention in the API … and do not mix both." §8.3's table then mixes them:
   `button` returns click-state (bool), `toggle` returns the new value,
   `slider` returns the new float, `dropdown` returns the selected int,
   `textField` returns the new string. §4.2's `ui-minimal` definition mirrors
   the same mix (`button → boolean`, `slider → float`). Pick one convention
   (ImGui-style "changed" bool, or new-value everywhere) and apply it to
   both tables. (Should-fix S-1; second review's N-5.)
3. **JBullet (§9.2 table vs §9.2 decision).** The table still gives JBullet
   the verdict "**Candidate for 3D, with eyes open**", while the decision text
   immediately below says JBullet "is evaluated and **not** chosen as the
   long-term 3D engine" and the front matter says "JBullet removed as a
   candidate". Change the table verdict to "Rejected". (Should-fix S-2.)
4. **§1.2.2 garbled sentence + missing `testSmoke` (second review's N-14,
   untouched).** "Add `@Tag…` and Gradle tasks new Gradle tasks to define
   (`testUnit`, `testIntegration`, `testVisual` …)" — the sentence is still
   garbled, and the four test layers still have only three named Gradle tasks.
   (Should-fix S-3.)
5. **Friction rule (§9.5, second review's N-20, untouched).** "The pair with
   the lower coefficient wins" is still the stated Coulomb combination rule,
   with no justification, although the common choices are average, product, or
   geometric mean. Justify it or adopt the geometric mean. (Should-fix S-4.)

Resolved since the second review and verified by me (for balance): the
§5.3 audio-threading paragraph now states one model (dedicated audio thread;
`update()` only enqueues) and labels the OpenAL Soft thread-safety claim (c)
(line 716); §7.9/§7.10 now agree on 16.6 ms / ≥ 60 fps; §16.5's colour-blind
row now reads as a single post-process filter; §10.6 caps PHYSICS_WORLD at
1,000 particles; §3.3.1 disambiguates the light budget ("the 16 includes the
5 shadowed lights").

### 3.5 Hallucination hunt — web-verified 29 November 2026

| Claim | Location | Verification |
|---|---|---|
| Gradle 9.9.3 exists, latest patch | §0.2, §24.5 item 6 | **Confirmed.** Gradle 9.9.3 released 27 Nov 2026 (gradle.org release notes; endoflife.date lists 9.9.3 as latest of the 9 line). |
| LWJGL 3.4.1 exists (3 Feb 2026) | §0.2, §24.5 item 6 | **Confirmed** (Wikipedia / LWJGL release history: 3.4.1, 3 Feb 2026). **Note:** 3.4.2 (Aug 2026) and 3.4.3 (Sep 2026) now exist (FreshPorts changelog). Pinning 3.4.1 as the repo's verified baseline is legitimate, but Phase 0 should record "stay pinned at 3.4.1" as a decision rather than letting the pin go stale silently. (Nice-to-have.) |
| dyn4j 6.0.0, Maven Central | §9.2, §24.5 item 1 | **Confirmed.** v6.0.0, 17 July 2026 (dyn4j RELEASE-NOTES.md; `org.dyn4j:dyn4j:6.0.0`). |
| jolt-jni 8.0.0, per-platform artifacts, no `jolt-jni-*` | §9.2, §24.5 item 6a | **Confirmed** (author's docs, stephengold.github.io: 8 interchangeable desktop JVM artifact IDs such as `jolt-jni-Windows64`; native libraries with classifiers e.g. `DebugSp`; Android AARs, classifier `SpDebug`). Engine plan correct; **ACTION_PLAN.md Issue 02 line 149 still uses the wildcard** (see §1, item 6). |
| NREL SPA accuracy ±0.0003° | Front matter line 20 | **Confirmed as the front-matter figure** (second review's web verification; I did not re-derive it from the NREL paper, and I flag that here rather than claim a re-verification I did not do). **But** §21.2 (line 1970) now says the implementation must cite "its stated accuracy, **e.g. ±0.01°**" — a loose example number that a reader can mistake for the SPA figure. Name SPA ±0.0003° in §21.2 or drop the example number. (Should-fix S-5.) |
| LuaJ 3.0.2 / Lua 5.2; "no bitwise operators" | §12.2, line 1353 | Version confirmed by the second review's web check; I did not re-verify it. The sentence still says "no bitwise operators" without the `bit32` qualification (second review's H-6): Lua 5.2 has no bitwise *operators* but does have the `bit32` library. One clause. (Nice-to-have.) |
| Glasgow sunrise 21 Dec 2026, 08:46; 55.86° N, 4.25° W | §21.7 | Not re-verified by web search in this round; the figure is unchanged from the second review's verified value and §21.7 now asserts only against `solar-reference.csv`, so the number carries no load. No finding. |
| `glVertexAttribDivisor` core since 3.3 | Chapter 10 | The second review asked the plan to name the divisor, not just the draw call. Chapter 10 §10.2 still says only "GPU instanced quads with per-instance attributes" with no `glVertexAttribDivisor` mention (grep: 0 hits for the divisor name in the file outside the glossary-adjacent text). Minor gap, not a hallucination. (Nice-to-have.) |

No new hallucination was found in the new chapters. Chapter 11a and 12a name
no external library at all (both grounding notes say so explicitly, and the
auto-rigger, IK, retargeting, navmesh generation and A*/Dijkstra are all
specified as in-house) — the honest pattern. §14.11 likewise names no STT
engine, model, or cloud service, and Issue 50 gates everything on the spike.
That restraint is exactly right for a stretch section and should be the model
for the rest of the plan.

### 3.6 The (d) label — the claim is false for eight chapters

Front matter (line 11 and line 29) claims `(d)` is "applied to budgets,
thresholds, densities and indicative numbers **throughout** Chapters 00–24"
and that "Chapters 01–08 were tagged inline after the second review". Counted
inline `(d)` labels per chapter (total 76 in the file):

| Chapter | Inline (d) | Unlabelled indicative numbers still present (sample) |
|---|---|---|
| 00 | 1 | — (front matter itself is mostly claims, not numbers) |
| 01 | 4 | speed budgets now tagged ✓ |
| 02 | **0** | "100-entity scene", "100-deep chain", determinism hash rules — no (d) anywhere |
| 03 | 5 | polygon offset 2.0/4.0 now tagged ✓ |
| 04 | 1 | undo depth 100, autosave 5 min — untagged in §4.5 |
| 05 | 4 | 32 sources, ducking numbers — partially tagged |
| 06 | 2 | dead zone 0.15 — tagged? (1 of 2 labels is in §6.7a) |
| 07 | 2 | whole preset table (§7.3) — largely untagged |
| 08 | **0** | 11+ widgets, F12 HUD toggle, font sizes — no (d) anywhere |
| 09 | 1 | budget table §9.8 — the (d) is in the heading note, not the table |
| 10 | 1 | LOD bands 15/40 m — untagged |
| 11 | 2 | blend budgets §11.5 — tagged in part |
| 11a | 9 | ✓ best-labelled old chapter |
| 12 | 1 | §12.5 budgets tagged via §12.2 ✓ |
| 12a | 25 | ✓ best-labelled chapter in the file |
| 13 | **0** | atlas 2 px padding, 2048×2048, 90% fill, 5 s Content Browser — no (d) |
| 14 | 2 | 10,000-face house budget — tagged in §14.2a ✓ |
| 15 | **0** | 0.8 s transitions, 35.264°/26.565° (definitions, correctly unlabelled), LOD/zoom numbers — the *estimates* (0.8 s) are untagged |
| 16 | **0** | 3 save slots, 1 s debounce — no (d) |
| 17 | 1 | budget table §17.3 — the (d) is in §17.2a, not the table |
| 18 | **0** | no numbers of consequence — arguably fine |
| 19 | **0** | all numbers are the milestone estimates themselves — the (d) rule arguably covers them via §19.1's framing; borderline |
| 20 | **0** | F2/F4/F6 provisional targets — labelled "provisional" in the table, which serves the same purpose; borderline |
| 21 | **0** | 30 s blends, 600× time-scale, 2500 K / 6000 K, fog densities — no (d) |
| 22 | 1 | heightmap resolutions — mostly (c), fine |
| 23 | 3 | density table now headed by the §23.2 banner ✓ |
| 24 | 4 | — |

The new chapters prove the label can be applied densely and usefully (12a: 25).
The old chapters prove it was applied selectively and then claimed universally.
Fix: either tag the numbers in Chapters 02, 08, 13, 15, 16, 21 (and the §4.5,
§7.3, §9.8, §10.6, §17.3 tables) or withdraw "throughout" to "where applied,
notably Chapters 11a/12a/23" (M4-8). Note also that (d) numbers still sit in
acceptance criteria in §12a.12 ("budgets hold (d — recorded as diagnostics
until re-baselined)") and §23.6 ("the budgets hold (d …)") — the qualifier
saves them, but only because the qualifier is there; a bare "budgets hold"
would be unpassable, as the second review noted for §17.7, which is now
correctly qualified ("once budgets are baselined … until then it records the
regression as a trend").

### 3.7 The new chapters — assessment

**Chapter 11a (Skeleton / Rigging, 1,627 words).** Sound and genuinely needed:
Chapter 11 defined skeletal *playback* without defining how a skeleton gets
built, and the auto-rig-first premise ("Tinu cannot model a skeleton by hand")
is the right product decision. The bone vocabulary (`.L`/`.R`), the 4-bones-
per-vertex / 32-bone cap carried from §11.4, two-bone analytic IK plus
CCD/FABRIK for longer chains, retargeting by name + bone-length scaling, and
the "never ships a bad rig silently" acceptance rule are all coherent. Defects:
the "Phase 9a/9b" slip (N-4); the auto-rig proportion rules (shoulder ~87%,
hip ~52%, knee ~28% of height) are labelled (d) ✓ but have no named test
model — Issue 47's "three test models" should name them (humanoid,
quadruped, boxy modeller character are named in §11a.8's tests; good — the
gap is only that no *source* for the models is named, e.g. "a bundled test
glTF"). Minor. The chapter correctly states no external rigging library is
named and gates on the Issue 47 prototype.

**Chapter 12a (NPC / AI, 2,199 words).** The strongest new writing in the
round. FSM-first with behaviour trees honestly deferred; utility scoring over
the FSM (a real design decision, argued, not asserted); perception on a 10 Hz
tick with a ≤ 1 raycast/NPC/tick budget; Dijkstra as the baseline with the
A*-vs-Dijkstra same-cost test (the right invariant — "if A* returns a cheaper
path than Dijkstra, one of them is wrong"); navmesh generated in-house with a
named prototype test (corridor, doorway, staircase, blocked passage);
`TerrainCostProvider` as the seam to Chapter 22, with flat cost working
before terrain exists. Defects: the §12a.6 → §12a.8 pointer (N-1); the
10 Hz tick, 15 m sight range, 60° half-angle, 0.5 s detection meter, 6-NPC
group cap are all (d) ✓ — good; but §12a.11 says "Pathfinding runs off the
main thread where the engine's threading model (Chapter 00 §0.2.3) allows it"
while §0.2.3 names exactly one render thread, one logic thread, one audio
thread and no worker pool — "where it allows" is doing quiet work there. Name
the thread (logic thread, or a new worker) or drop the clause. (Should-fix
S-6.) Also §12a.1 promises "villagers (later)" — an unnamed future scope in
a goal statement; delete "(later)" or name the milestone. (Nice-to-have.)

**§14.11 (voice-dictation generation, ~600 words).** Honest and tightly
scoped: rule-based intent parser (no LLM claimed or required), draft-then-
verify with an explicit Accept/Discard gate ("a generated object the user has
not accepted cannot ship"), Romanian + English as a spike acceptance test (10
phrases per language), no STT engine named, no cloud dependency promised,
explicit push-to-talk (never ambient listening). This is the correct way to
specify a stretch feature the user asked for. Two gaps: the "10 phrases per
language" test list does not exist yet (it is "recorded in Issue 50" — Issue
50's checklist does not include writing the list; add it); and the section
says characters are generated from "a body-plan template + proportions" while
Chapter 11a's auto-rigger assumes a T-pose/A-pose mesh — a dictated character
that is not generated in a T-pose cannot be auto-rigged, and neither section
states that constraint. (Should-fix S-7.)

**Integration of the new chapters into the rest of the plan — verified.**
The §2.3.2 component catalogue gained `Skeleton` ("see Chapter 11a") and
`NPCAgent` rows; Chapter 19 M8 now covers Phases 9–10a; Issues 44–49 and
50–51 exist with full 10-field templates; Issue 23 "Blocks" includes 44, 46,
47, 48, 51 and Issue 47 "Blocks" includes 48, 49, 50, 51. The integration is
real, not a pasted appendix.

### 3.8 Front matter — the new paste pattern

The second review's diagnosis was "corrective text pasted next to originals".
This round's equivalent is subtler: **the corrections were made in the body,
but the front matter was updated by appending a new history paragraph (line 29)
that re-asserts the same classes of claim without re-checking them.** Evidence:

- Line 29 claims "(d) labels were applied inline in Chapters 01–08" — Chapters
  02 and 08 have zero inline (d) (§3.6).
- Line 29 claims "no new corrective subsections were added" — true only in
  the narrowest sense (no *new* ones this round); the file still contains the
  old ones (§3.1a, §12.2a, §13.1a, §14.2a, §16.2a, §17.2a, §4.2a, §5.7a,
  §6.7a, §8.1a, §15.4a, §10.2a, §11.7a, §23.2-banner), and two of them still
  contradict their parents in small ways (§16.2's parenthetical; §12.2's
  heading).
- Line 29 claims "the milestone totals were reconciled (356-point core …,
  M12 rework allowance, cadence stated)" — all true, but M8's size was not
  reconciled (§3.1).
- Line 5 (unchanged from the previous round) still says stretch is "146
  points"; line 18 (M-2, unchanged) still says "39 issues + 4 spikes"; line 3
  still says "25 draft chapters". The M-11 bullet (line 27) *was* updated to
  the new totals (46 non-spike, 523, 356, 167, 5 spikes, 543) — so the file
  now contradicts itself within its own front matter: line 27 says 167, line 5
  says 146.
- Line 31's "Remaining hallucination items H16–H33 are corrected in place"
  cannot be checked by a reader of this file alone: no H-table exists, and the
  paragraph is a summary of a review, not plan content.

The fix is C-1 (delete the history), not a third round of updating the
history's numbers.

### 3.9 Action plan — template, labels, map

- **Template: pass.** All 51 issues have all 10 fields in order, none empty
  (verified programmatically). All points Fibonacci, none above 21.
- **Definition of Done: still boilerplate.** Exactly 1 distinct DoD body across
  all 51 issues ("Code merged to `main` via PR, CI green … Tests named in Test
  / Verification pass …"). It is vacuous for the spike issues (01–04, 43),
  whose verification steps name no tests, and for Issue 42 (a `type:docs`
  report). The second review raised this as nice-to-have; it is still
  nice-to-have, but at 51 issues the copy-paste is now the plan's single most
  repeated paragraph. Tailor three variants (feature / spike / docs-device).
  (Nice-to-have N-3.)
- **Issue map: incomplete (M4-2).** The map table lists Issues 01–43 only.
  Issues 44–51 (NPC/AI, rigging, voice — 89 points, 17% of the plan) have no
  map rows, so the map's own totals (146 stretch / 288 core) are the old
  totals and contradict the header directly above them. Add 8 rows.
- **Labels.** `phase-9a`/`phase-10a`, `area:rigging`, `area:ai`, `area:voice`
  are used correctly in Issues 44–51. The `phase-14` catch-all problem
  persists (see §2, M-4). Issue 18's first-person work is still labelled
  `phase-14` while sequenced right after input — the header's apology ("Issue
  18's first-person work is sequenced right after input (its Blocked-by)
  despite the catch-all label") is an admission, not a fix.
- **Issue 19's conditional re-pointing is deleted** as the second review's
  AP-9 required ("A* stays in this issue at 13 points") — but see my dissent
  in §2, M-2: the deletion removed the symptom (conditional points) and kept
  the disease (two A* implementations).
- **Issue 27/36 in-bundle check** is correctly placed in Issue 36 now (AP-4
  fixed); **Issue 36's title** is now "ZIP first" with MSI deferred (AP-9
  fixed); **Issue 28's §21.7 deletion claim** is now accurate (§21.7 asserts
  only against `solar-reference.csv`, and Issue 28 names Glasgow) (A-4 fixed);
  **Issue 09's H36 attribution** is corrected and the IBL bullet exists (A-5
  fixed); **Issue 41's `needs-spike`** is gone (A-6 fixed); **ROOF layer**
  (A-3) is now defined in Chapter 15's cutaway section and Issue 20, and
  Issue 19 cites Chapter 15 rather than a Chapter 09 layer number — fixed.

---

## 4. Consolidated fix lists

**How to apply:** edit the original paragraphs and the front matter. Do not add
another corrective subsection and do not append another change-history
paragraph — the file already carries two rounds of them. After applying §4.1,
re-run the mechanical checks in Appendix A.

### 4.1 Must-fix (blocking — before merging or publishing)

| # | Fix | File + section |
|---|---|---|
| M4-1 | **Front matter: delete the change history and correct the figures.** Delete "Changes made after review" (lines 13–27), "Changes made after the second review" (line 29), "Remaining hallucination items H16–H33" (line 31) and "What was not changed" (lines 33–34); replace with a 3-line status (aspirational proposal; 60,934 words; 51 issues, 543 points). In the same edit: "25 draft chapters" → 27 chapters (00–24 + 11a + 12a); stretch "146 points" → 167; "39 issues + 4 spikes" → 51 issues + 5 spikes; chapter-map order 12a/12 → 12/12a. | ENGINE_PLAN.md lines 3–70 |
| M4-2 | **Issue map: add Issues 44–51.** Eight rows with points and labels, so the map's totals stop contradicting the header (146/288 → 167/356). In the same edit, correct the ACTION_PLAN.md header's "engine-plan total (45,000–55,000 words)" range: either restate it to the actual ~61,000 or delete the range (see §2, D-4). | ACTION_PLAN.md Issue map (after Issue 43 row); header line 15 |
| M4-3 | **Issue 02: delete the `jolt-jni-*` wildcard.** Replace "Resolve `com.github.stephengold:jolt-jni-*` (desktop e.g. 8.0.0)" with the per-platform artifacts already named in ENGINE_PLAN.md §9.2 (`jolt-jni-Windows64`, `jolt-jni-Linux64`, `jolt-jni-MacOSX64`, `jolt-jni-Android`, 8.0.0; native classifiers e.g. `DebugSp`, Android AAR `SpDebug`). This is the second review's H-2, still live in exactly one place. | ACTION_PLAN.md Issue 02, Scope, line 149 |
| M4-4 | **Merge the duplicate §23.2.** Delete the first §23.2 heading + banner paragraph (line 2078); keep the second §23.2 (line 2080) and its table; the "name the regional flora reference" instruction already lives in §24.5 item 3. | ENGINE_PLAN.md §23.2, lines 2078–2080 |
| M4-5 | **Fix the four new wrong pointers.** §12a.6 "(12a.8)" → "(§12a.10)"; §11.7a "ACTION_PLAN issue 13" → "Issue 23"; §12.2 "ACTION_PLAN issue 14" → "Issue 24"; §11.4 "Phase 9a/9b" → "Phase 9a". | ENGINE_PLAN.md §§12a.6, 11.7a, 12.2, 11.4 |
| M4-6 | **Re-baseline M8 (or move scope out of it).** M8 is now animation + scripting + rigging + NPC/AI (Phases 9–10a, 68 core points added) at the old 6–8 weekends. Either grow M8 to ~10–11 weekends and re-sum the 93-weekend total (~96–97; the 4–7 year claim is unaffected), or move one of the four chapters' scope to a later milestone and say so in the table. Do not keep both the scope and the size. | ENGINE_PLAN.md §19.1 (M8 row + re-scoped reading paragraph) |
| M4-7 | **Qualify §0.7(4).** "The same game installs and plays on an Android device from Google Play" is listed as an unconditional condition for "the plan succeeds", while Android is stretch after Windows ships. Move it to the stretch list under §0.7. | ENGINE_PLAN.md §0.7, line ~185 |
| M4-8 | **(d): tag it or withdraw "throughout".** Either add inline (d) labels to the indicative numbers in Chapters 02, 08, 13, 15, 16, 21 (and the §4.5, §7.3, §9.8, §10.6, §17.3 tables), or change the front-matter claim to "applied where used, notably Chapters 11a/12a/23" and delete "(d) is applied … throughout". The new chapters prove the labelling is practical; the claim must match the file. | ENGINE_PLAN.md front matter line 11; Chapters 02, 08, 13, 15, 16, 21 |
| M4-9 | **Asset-id contradiction (narrow).** §12.3's example `Audio.play("audio:sfx/collect-chime.wav", …)` uses the colon form for a game file asset; §13.1a reserves it for built-ins. Change the example to `audio/sfx/collect-chime.wav`. In the same paragraph fix §13.1a's copy slip ("written `audio/sfx/footstep-01.wav`, not `audio/sfx/footstep-01.wav` with a colon" — the "not" form should read `audio:sfx/footstep-01.wav`). | ENGINE_PLAN.md §§12.3, 13.1a |
| M4-10 | **Left-handed profile: pick one status.** §6.6 ships it as a first-class profile; §6.7a says it is "a *saved remap*, not a first-class profile". Decide and edit the other paragraph to match. | ENGINE_PLAN.md §§6.6, 6.7a |
| M4-11 | **Issues 08 and 17: `needs-spike` without a spike dependency.** Add Issue 03 to Issue 08's "Blocked by" and Issue 04 to Issue 17's "Blocked by" (and the inverse "Blocks" entries), or drop the `needs-spike` labels. | ACTION_PLAN.md Issues 08, 17 |
| M4-12 | **§20.4: delete the re-introduced "beat" numbers.** ΔE* ≤ 3, PSNR ≥ 32 dB, SSIM ≥ 0.90, editor start < 5 s, hot reload < 2 s, < 200 MB / < 1 GB RAM are the M-5-deleted thresholds returning as "provisional targets". Delete the numbers; keep one sentence that beat targets are set after the first measurement. | ENGINE_PLAN.md §20.4 |

### 4.2 Should-fix (before the first milestone is worked)

| # | Fix | File + section |
|---|---|---|
| S-1 | One widget-return convention. §8.1a says "pick one … do not mix both"; §8.3 mixes bool/float/int/String returns and §4.2's `ui-minimal` mirrors the mix. Pick one (ImGui-style "changed" bool, or new-value everywhere) and apply to §§4.2, 8.3. Also fix §8.1a's heading/body spike-id mismatch ("S-3" vs "S4" — the correct one is S4, ACTION_PLAN Issue 04) and name the six widgets the menus need (§8.1a promises six; §8.3 ships 11+). | ENGINE_PLAN.md §§8.1a, 8.3, 4.2 |
| S-2 | JBullet table verdict: "Candidate for 3D, with eyes open" → "Rejected" (the decision text and front matter already say so). | ENGINE_PLAN.md §9.2 |
| S-3 | §1.2.2: fix the garbled sentence ("Add `@Tag…` and Gradle tasks new Gradle tasks to define") and name the fourth Gradle task (`testSmoke`) or state that smoke runs under `test`. | ENGINE_PLAN.md §1.2.2 |
| S-4 | Friction combination rule (§9.5): justify "the pair with the lower coefficient wins" or adopt the geometric mean. | ENGINE_PLAN.md §9.5 |
| S-5 | §21.2: replace the loose example accuracy "e.g. ±0.01°" with the SPA figure (±0.0003°) or drop the example number; the implementation must cite the exact algorithm and accuracy. | ENGINE_PLAN.md §21.2 |
| S-6 | §12a.11 threading: "runs off the main thread where the threading model allows it" — §0.2.3 names one render, one logic, one audio thread and no worker pool. Name the thread or drop the clause. | ENGINE_PLAN.md §12a.11 |
| S-7 | Voice: (a) add writing the 10-phrase-per-language test list to Issue 50's checklist (both §14.11 and Issue 50 say the list is "recorded in Issue 50" without a task that writes it); (b) state the T-pose constraint — a dictated character is generated in a T-pose/A-pose or Chapter 11a's auto-rigger cannot rig it. | ENGINE_PLAN.md §14.11; ACTION_PLAN.md Issue 50 |
| S-8 | §19.2 M10 bullet: rewrite to M10a (cameras) only; move the sunrise/rain/hillside/garden demo to the M10b/M10c stretch description. §18.2 (line 1827): "compressed per platform, Chapter 14" → "Chapter 13 §13.6". | ENGINE_PLAN.md §§19.2, 18.2 |
| S-9 | Issue 44 "Blocked by": add Issue 20 (physics raycasts + character controller are what §12a.3/§12a.7 stand on), or state why perception can precede them. | ACTION_PLAN.md Issue 44 |
| S-10 | Decide the A* merge (§2, M-2): one pathfinding implementation in Issue 45, Issue 19 becomes a consumer at 8 points (core 356 → 351) — or, if rejected, state in both issues that Issue 19's 13 points contain no new algorithm work. Do not leave two A* specifications and two estimates without a decision. | ACTION_PLAN.md Issues 19, 45; ENGINE_PLAN.md §§15.4a, 12a.5 |
| S-11 | Decide the voice merge (§2, M-1): fold Issue 51 into Issue 50 (13 points, stretch) or record why two issues are needed. | ACTION_PLAN.md Issues 50–51 |
| S-12 | §11.7 door-hinge rule: add the rule ("door mesh origin at the hinge, enforced by the importer with a WARN") to Chapter 13 §13.3 or Chapter 14, or delete the enforcement claim from §11.7. | ENGINE_PLAN.md §§11.7, 13.3 |
| S-13 | §24.5 item 6a still carries two open items as if they were closed: "projection library by name (Chapter 22 — still unnamed, see item 1)" and "Android audio backend — … no such spike issue exists yet; fold the decision into the Android audio work or add one". Name the projection library (or record the spike that will), and fold the Android-audio decision into Issue 37 explicitly (Issue 37's Scope already says the evaluation is part of its 13 points — reconcile the two statements). | ENGINE_PLAN.md §24.5 item 6a; Chapter 22; ACTION_PLAN.md Issue 37 |
| S-14 | §0.4: either complete the short module map (add modelling, weather, terrain, vegetation, camera, profiling) or delete it per §2, C-6. | ENGINE_PLAN.md §0.4 |

### 4.3 Nice-to-have

| # | Fix | File + section |
|---|---|---|
| N-1 | Lua §12.2: "no bitwise operators" → "no bitwise operators (bit32 library only)". | ENGINE_PLAN.md §12.2 |
| N-2 | LWJGL pin: record "stay pinned at 3.4.1" as a Phase 0 decision (3.4.2/3.4.3 now exist). | ENGINE_PLAN.md §0.2.3 / §24.5 item 6 |
| N-3 | Definition of Done: tailor three variants (feature / spike / docs-device) instead of one boilerplate paragraph across all 51 issues. | ACTION_PLAN.md, all issues |
| N-4 | Chapter 10: name `glVertexAttribDivisor` (core since 3.3) alongside `glDrawArraysInstanced` (core since 3.1). | ENGINE_PLAN.md §10.2 |
| N-5 | §12a.1: delete "villagers (later)" or name the milestone. §20.6: "(Chapter 20)" is a self-pointer — delete it. §6.7a: state what edge-triggered consumers must do with a same-frame press+release (a jump reading `wasPressed` fires for a tap that already ended). | ENGINE_PLAN.md §§12a.1, 20.6, 6.7a |
| N-6 | §15.9 acceptance is still written as one delivery ("first-person and isometric … both first-class … a completed playthrough") although the map splits cameras across M5/M10a. Split the acceptance by milestone (first-person at M5, isometric + cutaway + click-to-move at M10a). | ENGINE_PLAN.md §15.9 |

---

## 5. What is sound (no finding)

- **Chapters 01–03:** test taxonomy and golden-image discipline, ECS-over-scene-graph rationale, atomic versioned `.scene.json`, PBR metallic-roughness with split-sum IBL and a forward renderer with an explicit light budget — sound, and the §3.6/§20.3 fidelity position is now consistently diagnostics-only.
- **Chapter 04:** command-pattern undo, play/stop snapshot restore, autosave-never-overwrites — sound; `ui-minimal` is now actually defined (package, five widgets, tests, and a test that fails if editor code imports the not-yet-existing Chapter 08 package).
- **Chapters 05–07:** five-bus mixer, action-not-keys with conflict rules, Apply+15-second-revert, settings migration — sound; the Phase 4–6 UI interim is now stated per phase.
- **Chapter 09:** two-stage custom-then-Jolt plan, fixed timestep + interpolation, character-controller-not-dynamic-body — sound; the jolt-jni coordinates are now right in the engine plan.
- **Chapter 14:** SketchUp toolset/inference faithfully specified; the B-rep/CSG spike situation is now stated honestly (checklist inside Issue 25, no standalone spike, no sub-phase starts until the kernel is named).
- **Chapter 15:** isometric maths (35.264°/26.565°), cutaway tools, click-to-move — correct and complete as a specification.
- **Chapter 18:** the iOS/Android analysis remains exemplary; the surrounding chapters' re-promises are now qualified except §0.7(4).
- **Chapter 22:** SRTM/OSM licensing, offline-only import, attribution, void-flagging — exemplary.
- **Chapters 11a/12a/§14.11:** see §3.7 — the best-labelled and most honestly scoped new material in the file.
- **ACTION_PLAN.md:** arithmetic, template conformance, Fibonacci discipline and the dependency DAG are all now verified clean by script (§3.1–§3.2, §3.9).

---

## Appendix A — Mechanical check log (reproducible)

All checks run 29 November 2026 against the files as reviewed. Word counts by
`wc -w`: ENGINE_PLAN.md 60,934 (second review: 54,619; +6,315); ACTION_PLAN.md
23,862 (second review: 19,347; +4,515); new chapters — Chapter 11a 1,627 words,
Chapter 12a 2,199 words, Chapters 21–23 combined 5,830 words.

- **Point summation:** parsed every `### Story Points` value in ACTION_PLAN.md
  and the per-issue Labels: grand total 543; non-spike 523; core 356 across 32
  issues; stretch 167 across 14 issues; spikes 20. Map-table rows: 43 (Issues
  01–43 only); map recomputation gives the old 146/288.
- **Dependency graph:** parsed "Blocked by: … Blocks: …" by splitting each
  Dependencies line on "Blocks:" (a naive line parse invents edges — it
  reported phantom cycles in my first pass; the corrected parse reports none).
  Result: 0 Blocks/Blocked-by mismatches, 0 cycles, 0 backwards edges, 0
  self-references over 51 issues.
- **Template:** all 51 issues contain all 10 fields in order, none empty;
  all points in {3, 5, 8, 13, 21}; Definition of Done has exactly 1 distinct
  body across 51 issues.
- **Cross-references:** grepped every "Chapter N" pointer and the second
  review's X-1–X-25 list: all fixed in the body. New wrong pointers found by
  the same grep: §12a.6 → §12a.8 (should be §12a.10); §11.7a → Issue 13
  (should be 23); §12.2 → Issue 14 (should be 24); §11.4 "Phase 9a/9b".
- **Section numbers:** exactly one duplicate — §23.2 (lines 2078, 2080). No
  duplicate full heading text. Chapter order in the body: 00–24 with 11a after
  11 and 12a after 12 (correct); the front-matter map table orders 12a before
  12 (wrong).
- **(d) labels:** 76 inline occurrences in ENGINE_PLAN.md; per-chapter counts
  in §3.6 (Chapters 02, 08, 13, 15, 16, 18, 20, 21: zero). "deleted": 22
  occurrences after the front matter; "corrected": 10; "(H<digit>": 5.
- **Grounding notes:** 28 in ENGINE_PLAN.md. Front-matter change history
  (lines 13–31): ~1,070 words.
- **Web verification (29 Nov 2026, `browser.search`):** Gradle 9.9.3 released
  27 Nov 2026 (gradle.org; endoflife.date); LWJGL 3.4.1, 3 Feb 2026
  (Wikipedia; FreshPorts shows 3.4.2 Aug 2026, 3.4.3 Sep 2026); dyn4j 6.0.0,
  17 Jul 2026 (dyn4j RELEASE-NOTES.md, Maven Central `org.dyn4j:dyn4j:6.0.0`);
  jolt-jni 8.0.0 (stephengold.github.io "add to project" guide: 8 desktop JVM
  artifact IDs, native classifiers e.g. `DebugSp`, Android AAR classifier
  `SpDebug`). SPA ±0.0003° and LuaJ 3.0.2 were not re-derived from primary
  sources in this round; the SPA figure is taken from the second review's
  verification and the front matter, and §21.2's "e.g. ±0.01°" is flagged
  (S-5) rather than asserted as wrong.

---

*End of fourth review. Files reviewed: `docs/ENGINE_PLAN.md` (60,934 words) and
`docs/ACTION_PLAN.md` (23,862 words, 51 issues), local only. No plan file was
edited and nothing was pushed as part of this review.*
