# Third Independent Critical Review — ENGINE_PLAN.md and ACTION_PLAN.md

**Review of:** `docs/ENGINE_PLAN.md` (60,934 words, 2,238 lines) and
`docs/ACTION_PLAN.md` (23,862 words, 3,452 lines, 51 issues)
**Date:** 29 November 2026
**Reviewer:** Reviewer 3 — independent expert reviewer, game engine design.
I have not seen any other reviewer's work for this round except as stated below.
I read the two plan files in full first, verified everything below from the
files themselves by script and by web search, and read the two earlier
reviews **last**, only to check whether the second review's Must-fix items
were actually applied (§5). No conclusion in this review is copied from
either earlier review; where I agree with one, I say so and give my own
evidence. Where I disagree, I say so too.
**This review does not edit either plan file and does not push anything.**

---

## 1. Verdict: NOT publishable as-is — publishable after the Must-fix list in §6.1

The plan is a serious, largely honest design document, and the second
review's Must-fix round was mostly done properly this time: the
paste-next-to-the-original failure mode that dominated the second review
is largely gone. Twelve of the second review's fifteen Must-fix items are
fully applied, two more are applied with residue, and one is partial
(§5). The dependency graph's `Blocks`/`Blocked-by` reciprocity — 20
mismatches in the second review — now reconciles exactly (0 mismatches,
verified by script). The arithmetic recomputes exactly. The UE5 position
is consistent in the chapters that matter. The new chapters (11a, 12a,
§14.11) are honest about what is unproven in a way the old chapters
sometimes were not.

But the plan **cannot be published as-is**, for two reasons, one editorial
and one structural.

**Editorial:** the front matter — the first thing a reader sees — still
states three numbers that are false (146 stretch points, "39 issues +
4 spikes", "25 draft chapters"), claims two items are "partial by design"
without naming them, and the canonical asset-id rule (§13.1a) contains a
sentence that is literally nonsensical (§4.4, item K-1). The Issue map in
the action plan still lists only Issues 01–43; Issues 44–51, added this
round, are absent from it (§4.2). A plan whose own front matter and index
disagree with its body cannot be published, however good the body is.

**Structural:** the dependency graph is reciprocal but not *correct*: as
written, shipping Windows is blocked by a stretch modeller-texture issue,
the Android AAB is blocked by the Windows ZIP, and the iOS decision spike
is blocked by both — so the cheapest decision in the plan (try a triangle
on iOS) cannot start until the most expensive port (Android) has shipped
(§4.2). And the plan grew again: +6,315 words this round, with **nothing
cut**. A fix round that only adds is not a fix round; it is scope creep
with better formatting (§2, §3).

None of this is fatal. Every Must-fix item in §6.1 is mechanical — fix a
number, rewrite a sentence, delete a dependency edge, apply the cut list.
After §6.1 is applied and re-checked mechanically (the grep/script checks
in Appendix A), the plan is publishable as a clearly-labelled aspirational
design proposal.

**Do not publish before §6.1 is applied.** The Should-fix items (§6.2)
should be done before the first milestone is worked, not necessarily
before publishing.

---

## 2. The growth problem — the user's key concern, verified

The user asked this review to prioritise removal. The numbers justify
that instruction.

| File | Second review | This review | Change |
|---|---|---|---|
| ENGINE_PLAN.md | 54,619 words, 2,106 lines | 60,934 words, 2,238 lines | **+6,315 words (+11.6%), +132 lines** |
| ACTION_PLAN.md | 19,347 words, 2,907 lines, 43 issues | 23,862 words, 3,452 lines, 51 issues | **+4,515 words (+23.3%), +8 issues** |
| Combined | 73,966 words | 84,796 words | **+10,830 words** |

The target is "at least 100 A4 pages, very detailed". At ~450 words per
A4 page the plan is now ~135 A4 pages; the target was already met two
rounds ago. Further growth is not progress toward the target. It is cost:
every added word is a word the single spare-time developer must keep true
for 4–7 years.

Where the +6,315 words went (counted from the files, not estimated):

- Chapter 11a (Skeleton / Rigging): **1,627 words**.
- Chapter 12a (NPC / AI): **2,199 words**.
- §14.11 (voice-dictation generation): **689 words**.
- New material subtotal: **4,515 words (71% of the growth)** — all three
  added at the user's request, so the growth itself is not the authors'
  fault. But nothing was removed to pay for it.
- The remaining **~1,800 words** are fix text: the front matter alone is
  now **1,803 words** — longer than Chapter 16 (1,507), Chapter 17
  (1,428) and Chapter 19 (1,450) — and most of it is review archaeology
  ("Changes made after review", "Changes made after the second review",
  the H16–H33 paragraph). The plan now spends more words describing how
  it was fixed than some chapters spend describing systems to build.

The action plan grew the same way: 8 new issues (44–51, 89 points: 34
NPC/AI core, 34 rigging core, 21 voice stretch) and zero issues removed,
merged, or de-scoped. The shippable core grew 288 → 356 points (+24%)
in one round, entirely by addition. A core that grows 24% per review
round is not a core; it is a wishlist with a label on it.

**The rule this review applies:** in a fix round, every added word must
be paid for by a deleted word, and every added issue by a removed or
merged one. §3 is the payment. It removes ~6,500 words and ~34 core
points, bringing the plan back to roughly its second-review size with
strictly more content — which is what this round should have done.

---

## 3. Cut / defer / merge list — what to remove, and what it costs the UE5 goal

No new features are proposed anywhere in this review. Every item below
removes, defers, or merges something already in the plan. "UE5 impact"
is judged against the plan's own test: does this help *Lantern Hall*
ship, or match UE5 on the fixed reference scene? If neither, it goes.

### 3.1 Cut from the plan body (delete — do not defer, do not move)

| # | Cut | Location | Saving | Rationale / UE5 impact |
|---|---|---|---|---|
| C-1 | Collapse the front-matter review archaeology to a 300-word changelog ("M-1–M-11 applied; second-review §11.1 items 1–15 applied — see `ENGINE_PLAN_REVIEW_2.md` §11.1 for the list") and delete the H16–H33 narrative paragraph | ENGINE_PLAN.md, front matter (1,803 words) | ~1,500 words | A plan is not its own review log. The full reviews already exist as separate files; re-narrating them in the plan doubles the maintenance surface — every future fix must now update two histories. Zero UE5 impact: no engineering content is lost. |
| C-2 | Delete the duplicate §23.2 banner heading and merge its one paragraph into the real §23.2 | Ch. 23, §23.2 (two headings with this number) | 1 heading + ~90 words | The first §23.2 is a (d)-banner that repeats what §24.4a already says. A duplicate section number in a published plan is a defect, not content. No UE5 impact. |
| C-3 | Delete the material-editor paragraph in §20.2 and the "Blueprint-style visual scripting" paragraph's editor promises; keep one line in the appendix backlog: "node-based material editor; visual-scripting graph editor — unowned, research backlog" | Ch. 20 §20.2; Ch. 12 §12.7 (shorten to 2 sentences) | ~400 words | Both are explicitly unowned ("no chapter, phase, milestone or issue owns it as written"). An unowned feature described in detail is an implied promise the plan then has to disown elsewhere. UE5 impact: none — UE5 parity on the reference scene does not need a material editor; materials are JSON + Details panel until an owner exists. |
| C-4 | Delete the dyn4j row and the JBullet row from the §9.2 table (or move both to one line in §24.5 as "evaluated, rejected") | Ch. 09 §9.2 | ~150 words + 1 contradiction (§4.4, K-2) | No 2D game is planned — *Lantern Hall* is 3D; dyn4j's "Use for 2D" verdict has no consumer. JBullet is simultaneously "removed as a candidate" (front matter) and "Candidate for 3D" (the table). Deleting both rows removes the contradiction and a dead option. UE5 impact: none. |
| C-5 | Delete §15.5's third-person detail and top-down/free detail; keep the mode names in the enum and one sentence each | Ch. 15 §15.5 | ~350 words | The user's requirement is first-person AND isometric, first-class. Third-person, top-down and free are nice-to-haves that expand Issue 18 and §15.9 acceptance (which currently demands all five modes work). UE5 impact: none — UE5 parity is measured on the reference scene, not on camera-mode count. |
| C-6 | Delete the headphone/speaker toggle (§5.8) and keep the honest "no HRTF in Phase 4" note | Ch. 05 §5.8 | ~80 words | The toggle's effect is still unspecified after two reviews (see §6.2, S-9). An unspecified toggle is untestable UI. UE5 impact: none. |
| C-7 | Delete §6.7a's "Left-handed profile" from the §6.6 profile list (it is a saved remap, per §6.7a itself) | Ch. 06 §6.6 | ~40 words + 1 contradiction | The plan contradicts itself on whether Left-handed is a profile or a remap (§4.4, K-9). Deleting it from the profile list resolves the contradiction. UE5 impact: none. |

### 3.2 Defer to after Windows ships (remove from the main sequence and the core; keep as a named appendix backlog item, not a chapter)

| # | Defer | Location | Saving | Rationale / UE5 impact |
|---|---|---|---|---|
| D-1 | Retargeting (§11a.6) — delete Issue 48's retargeting half; keep two-bone IK. If Issue 48 is split, delete the retargeting issue outright | Ch. 11a §11a.6; Issue 48 (13 pts) | 13 core points; ~450 words | Retargeting replays one skeleton's clip onto a *different* skeleton. The plan has exactly one character (the shadow) and one walk cycle. There is no second skeleton to retarget to. This is speculative generality: build it when the second character exists. UE5 impact: none — one character, one rig, one cycle needs no retargeting. |
| D-2 | CCD / FABRIK IK (§11a.5, second algorithm) — keep two-bone analytic IK only | Ch. 11a §11a.5; Issue 48 | ~200 words (inside D-1's issue) | Two-bone analytic IK covers arms and legs — every limb the shadow has. CCD/FABRIK exists for "longer chains (spine, tail, a reaching arm with more than two bones)". The shadow has no tail and no multi-bone arm chain. UE5 impact: none. |
| D-3 | Utility scoring (§12a.4) and groups (§12a.9) — FSM transitions by conditions only; one NPC at a time | Ch. 12a §12a.4, §12a.9; Issue 46 | Issue 46 deleted or merged into Issue 44: **8 core points**; ~500 words | The shadow's behaviour is patrol → chase → search → return. That is four transitions on three conditions (sees player, lost player, reached waypoint). Utility scoring with tunable weights is a second decision system for a first NPC, and groups (leader, formation, alert propagation with 1 s/hop delay) are a crowd feature for a game with one enemy. UE5 impact: none — the reference scene and *Lantern Hall* need one competent NPC, not a crowd. |
| D-4 | Terrain costs (§12a.10) — navmesh with flat cost until Chapter 22 exists | Ch. 12a §12a.10; Issue 45 | ~150 words (no point change — the interface definition stays as one paragraph in Issue 45) | Terrain is stretch, after Windows ships. A cost-provider interface with no provider is dead code in the design. Keep the one-line hook ("costs plug in here when terrain exists"); delete the section. UE5 impact: none — flat cost is correct for an interior hall. |
| D-5 | Voice-dictation generation (§14.11) and Issues 50–51 — move to the appendix backlog, out of the numbered issue sequence | Ch. 14 §14.11; Issues 50–51 | **21 stretch points**; 689 words | This is the least-grounded section in the plan: the speech-to-text engine is unnamed, no library or service is claimed, every accuracy and time budget is (d), and it depends on two stretch systems (modeller 14A, rigging) plus the editor. It is a novelty, not a UE5-parity feature — UE5 has no voice-dictated modelling as a core capability. Deferring it to backlog loses nothing the game needs and removes the plan's weakest claim. If Tinu still wants it, it returns as a spike *after* Windows ships, with a named STT engine. |
| D-6 | Visual particle editor (§10.7) — particles ship as JSON effects; the visual editor is a post-Windows tool | Ch. 10 §10.7; Issue 21 | Issue 21: 13 → 8 points (**−5 core**); ~350 words | The plan's own precedent is timelines (Ch. 11 §11.6: "in Phase 9, timelines are JSON, edited by hand"). A curve-widget editor with live preview, time scrubber and "spawn in level" is a second editor inside the particle system. UE5 impact: none — the reference scene needs five working effects, not an editor for them. |
| D-7 | Compress Chapters 21–23 (weather, terrain, vegetation) from three full chapters (5,830 words) into one combined "Outdoor systems (stretch)" chapter of ~2,000 words, keeping the rule tables and deleting the worked examples, editor-panel specs and test-case prose | Ch. 21–23 | ~3,800 words (no point change — Issues 28–32 keep their scope) | All three chapters are stretch, after Windows ships. *Lantern Hall* is an interior hall: it needs fog + procedural sky (already in Chapter 03), not a solar algorithm, SRTM import, or a treeline rule. The detail is real work, but it is work for a second game, and 5,830 words of it in the main sequence is what makes the plan feel unfinishable. UE5 impact: none on the reference scene; the outdoor systems return in full when the outdoor game is planned. |

### 3.3 Merge (fewer issues, same scope — or less)

| # | Merge | Saving | Rationale |
|---|---|---|---|
| G-1 | Issues 44 + 46 → one NPC/AI issue (FSM behaviours + in-game behaviours); Issue 45 (pathfinding) stays separate | 1 issue; 8 core points if D-3 is also applied (46 disappears), otherwise overhead only | 44 is "behaviours", 46 is "behaviours in game" — the split is between a system and its first use, which is one piece of work. Pathfinding (45) is genuinely separable (different algorithm, different tests). |
| G-2 | Issue 17 (UI system, 13 pts) cut to the six widgets §8.1a itself names — label, button, toggle, slider, textField, panel/window — deleting dropdown, tabs, progressBar, image, separator/spacing from the Phase 7 scope (they return when a screen needs them) | 13 → 8 points (**−5 core**); ~300 words in §8.3 | §8.1a already says "cut the widget catalogue to the six widgets the menus actually need" — then §8.3 ships eleven. Apply the plan's own instruction. The six named widgets build every screen in §8.5 (menu, pause, settings, HUD, win/lose). |
| G-3 | Issues 34 + 35 → one Phase 13 issue (profiler overlay + budgets + CI matrix + release checklist), 16 → 13 points | 1 issue; **−3 core points** | Both are Chapter 17, both are 8 points, both are owned by the same phase. The split buys nothing: the CI matrix cannot be green without the profiler budgets, and vice versa. |
| G-4 | §0.5 reading guide + Chapter 24 §24.1 module map: keep the map in §24.1 only; §0.5 keeps the reading order, not the dependency diagram | ~150 words of duplication | The same module map is now stated twice (§0.4, §24.1) plus summarised in Chapter 01. One canonical copy, two pointers. |

### 3.4 Totals of §3 (if applied in full)

- **Words:** ~1,500 (C-1) + ~90 (C-2) + ~400 (C-3) + ~150 (C-4) + ~350 (C-5) + ~80 (C-6) + ~40 (C-7) + ~450 (D-1) + ~200 (D-2) + ~500 (D-3) + ~150 (D-4) + 689 (D-5) + ~350 (D-6) + ~3,800 (D-7) + ~300 (G-2) + ~150 (G-4) ≈ **~9,200 words removed**, bringing ENGINE_PLAN.md to ~51,700 words — below its second-review size, with more content than the second review had. (A conservative reading that keeps D-7's rule tables still removes ~6,500 words.)
- **Points:** core 356 → ~322 (−34: D-1 13, D-3/G-1 8, D-6 5, G-2 5, G-3 3); stretch 167 → 146 (−21: D-5); grand total 543 → ~488. The stretch figure returns to 146 — which, ironically, is the number the front matter already (wrongly) states.
- **Issues:** 51 → 48 (46 merged into 44, 35 merged into 34, 50–51 to backlog; 48 deleted or halved).

What §3 deliberately does **not** cut, and why: Chapters 11a and 12a themselves
(the user asked for rigging and NPC/AI; the cut is their speculative
extensions, not the chapters); the modeller 14A (the user's SketchUp-like
requirement, already stretch); the Android `RenderBackend` interface
design constraint in Chapter 03 (cheap, and it is what makes the deferred
port possible at all); the fidelity harness (Issues 41–42 — it is the only
thing that makes "match UE5" a testable claim rather than a slogan).

---

## 4. Fresh verification — from the files, not from earlier reviews

### 4.1 Scope arithmetic — verified, with two holes

I recomputed every total from the per-issue `### Story Points` values
(script over all 51 issues; the per-issue values agree exactly with the
Issue map table for Issues 01–43 — Issues 44–51 have no map row, §4.2):

| Set | Count | Sum | Claimed | Match? |
|---|---|---|---|---|
| All issues 01–51 | 51 | **543** | 543 | Yes |
| Spikes (01–04, 43) | 5 | **20** (12 + 8) | 20 | Yes |
| Non-spike (05–42, 44–51) | 46 | **523** | 523 | Yes |
| Stretch (25–27, 28–29, 30–31, 32, 37–40, 50–51) | 14 | **167** | 167 | Yes |
| Shippable core (05–24, 33–36, 41–42, 44–49) | 32 | **356** | 356 | Yes |

Fibonacci: every issue is in {3, 5, 8, 13, 21}; none exceeds 21. The
distribution is 29 × 13, 16 × 8, 4 × 3, 1 × 5, 1 × 21 — i.e. 13 is the
default estimate, not a measured one. Twenty-nine issues at exactly 13
points means the Fibonacci discipline is formally satisfied and
informationally empty: a plan in which 57% of issues cost the same cannot
be using points to discriminate size. Issue 09 (21 points, the cap) still
carries IBL 2B-ii inside it; its Context now correctly says the split is
"inside this issue, not as a separate issue" and its Acceptance Criteria
now contain the promised 2B-ii bullet — the second review's A-5 is fixed.

Milestones (§19.1): the midpoints sum correctly —
1 + 2.5 + 7 + 2.5 + 7 + 7 + 3.5 + 7 + 7 + 9 + 10 + 3.5 + 8 + 5 + 10 + 3
= **93 weekends**; 93 × 8 h = 744 ≈ 740 h. The cadence behind "4–7
years" is now stated ("roughly one focused weekend every 2–4 weeks —
93 weekends × 2–4 weeks = 186–372 weeks ≈ 3.6–7.2 years"). M9/M10/M14
now carry numbers in the table (9 / 10 / 10 weeks); M12 is now "Review +
rework block (8 wk)", not "no work block"; "301 points" is gone,
replaced by the correct 356.

**Hole 1 — M10c is unpriced.** The table splits M10 into M10a (cameras),
M10b (weather, "L, stretch") and M10c (terrain + vegetation, "XL,
stretch"), and the sum counts "M10 10" once for all three. An XL
milestone — terrain from real maps plus a vegetation generator — is
therefore counted as 0 weeks in the 93-weekend total. Either M10b/M10c
need their own week figures (which will push the total well past 93),
or the total must be labelled "core milestones only, stretch excluded".
As written, the total understates the plan by an unknown amount.

**Hole 2 — the Issue map is stale.** The map table lists Issues 01–43
only. Issues 44–51 (89 points, 17% of the plan) have no map row, no
Review-ref entry, and no points row. The header text mentions them, but
the table — the thing a reader uses to check the totals — does not. The
totals at the end of the file are correct; the map that should let a
reader verify them is not.

### 4.2 Dependency graph — reciprocal, but semantically wrong in six places

Verified by script over all 51 issues: **no cycles** (DFS over
`Blocked by`), **no backwards `Blocked by` edge** (every blocker is
lower-numbered), **no self-reference**, and **`Blocks` is now exactly
the inverse of `Blocked by` (0 mismatches)**. The second review's 20
mismatches and the backwards Issue 24 → 22 edge are all fixed, and the
header now defines `Blocks` as "direct only". That is real progress and
I verified it independently rather than trusting the header.

But reciprocity is not correctness. Six edges are wrong on the merits —
they encode an order the plan does not intend:

1. **Issue 36 (Windows ZIP) is Blocked by Issue 27 (modeller textures,
   stretch).** A Windows package cannot ship until stretch modelling
   textures are done. Issue 27's own Acceptance Criteria were fixed to
   test compression "in isolation (no full Windows package)" — but the
   dependency edge was left in place, so the fix is cosmetic. The edge
   must go: Issue 36 should be blocked by 22 (mesh/glTF import) and 35
   (CI), not by a stretch modeller issue.
2. **Issue 40 (Android AAB) is Blocked by Issue 36 (Windows ZIP).**
   There is no technical reason an Android package needs a Windows
   package first. This edge makes the Android port — already deferred —
   wait on Windows packaging as well.
3. **Issue 43 (iOS decision spike) is Blocked by Issues 36 and 40.**
   Combined with (1) and (2), the cheapest decision in the plan — render
   a triangle on a real iOS device, or document a no-go — cannot start
   until Windows ships *and* Android ships. The spike's whole purpose
   is to answer the iOS question cheaply and early. It should be
   blocked by Issue 03 (RenderBackend) at most, and ideally by nothing.
4. **Spikes do not gate their consumers.** Issue 03 (RenderBackend
   spike) Blocks only Issue 37 (Android GLES); Issue 08 (the renderer,
   the spike's actual consumer) is Blocked by nothing. Issue 04
   (imgui-java spike) Blocks nothing, and Issue 17 (UI system) does not
   list it. Only Issues 01 → 24 and 02 → 20 are wired correctly. Either
   the spikes gate their consumers (03 → 08, 04 → 17) or the
   `needs-spike` labels on Issues 08, 17, 20, 24, 37 are decorative.
   Note Issue 37 carries `needs-spike` and *is* blocked by 03 — that one
   is correct, which makes the others look like oversights rather than
   policy.
5. **Foundations gate nothing.** Issue 05 (Phase 0) Blocks nothing, and
   Issues 06, 07, 08 are all Blocked by nothing. Phase 0 (README, test
   layers, logging, config) is the foundation every later issue builds
   on; the graph says it blocks nothing. Issue 07 (asset DB, "early")
   likewise depends on nothing, though it needs the Phase 0 config and
   the Phase 1 ECS it serves. These are missing edges, not wrong ones —
   but a graph that omits the foundation edges cannot be used to order
   the work.
6. **Questionable consumer edges.** Issue 10 (post-processing, sprites,
   SDF text) Blocks Issue 11 (editor shell) — the editor shell cannot
   start until bloom and SDF text exist. Issue 21 (particles) Blocks
   Issue 24 (scripting) — scripting cannot start until particles exist,
   though the Script API's `Particles.spawn` is one row of a table.
   Issue 14 (audio) Blocks Issues 24 and 28 — scripting and daylight
   both wait on audio. Issue 18 (first-person cameras) is Blocked by
   Issue 11 (editor shell) — camera work waits on the editor. Issue 44
   (NPC behaviours) is Blocked by 06, 23, 24 but **not** by Issue 20
   (physics), although perception (§12a.3) is defined as raycasts
   against the Chapter 09 physics world. Each of these may have a
   reason; none of them states one. At minimum, Issue 44 needs the
   Issue 20 edge, and Issues 10 → 11, 21 → 24 and 14 → 24/28 need a
   one-line justification in the issue or the edge deleted.

The header's claim "No issue may depend on a later-numbered issue
(checked below)" is also false as a pointer: there is no check below in
the file. The claim happens to be true (I verified it); the parenthetical
promising a check that does not exist should be deleted or the check
added.

### 4.3 Cross-references — the second review's audit is nearly clean; two new wrong pointers

I re-ran the chapter-pointer audit against the canonical map (§0.5).
The second review's X-1–X-25 are fixed in the body with two exceptions:

- **§7.3 still says "the profiler (Chapter 17 in the new numbering —
  profiling chapter)".** The front matter claims "'Chapter 13/11' and
  'Chapter 16 in the new numbering' artefacts deleted". This is a third
  artefact of the same kind, still present. Delete "in the new
  numbering".
- **§14.2a still says the house test is "owned by this chapter; the
  release checklist (Chapter 17) runs it".** Ownership is now stated,
  so this is residue, not error — but the pointer is to Chapter 17 for
  a test defined in Chapter 14 §14.9, and the second review asked for
  the pointer to go to §14.9. One word changes it.

New wrong pointers introduced this round (in the new chapters):

- **§12a.6 says "Terrain costs (12a.8) plug into the navmesh".**
  Terrain costs are §12a.10; §12a.8 is patrol/tracking/fleeing. The
  pointer is wrong in the chapter that was written this round, which
  means no cross-reference pass was run on the new material at all.
- **§11.4 says IK and retargeting are "Chapter 11a (Phase 9a/9b …)".**
  There is no Phase 9b anywhere in the plan — no chapter, no milestone,
  no issue. "9b" is a phantom. (Related: §11.7 says the placeholder
  walk cycle exists "in Phase 9A" — capital A — while the phase is
  "9a" everywhere else.)
- **Chapter/phase map order:** the map table lists Chapter 12a (Phase
  10a) *before* Chapter 12 (Phase 10). A reader following the map in
  order meets NPC/AI before the scripting language the NPCs are
  scripted in. Swap the two rows.

Everything else I spot-checked is correct, including the pointers the
second review verified as correct (§15.4a → §3.2.1, which does exist as
a third-level heading).

Numbering defects (mechanical, found by script):

- **Two headings numbered §23.2** with different titles (see C-2).
  The first is the (d)-banner; the second is the real rules section.
- **§0.2.3 comes before §0.2.1 and §0.2.2.** The decisions subsection
  was inserted ahead of the subsections it depends on. Renumber in
  logical order (decisions last, or renumber 0.2.1–0.2.3 to match the
  printed order).
- **Chapter 00 §0.5** now covers Chapters 13–16, 19 and 21–23 and has
  exactly one "Chapter 20" bullet. The second review's X-1 is fixed.

### 4.4 Contradictions — twelve, seven of them new or surviving

| # | Location | Contradiction |
|---|---|---|
| K-1 | §13.1a vs §5.7, §12.3 | §13.1a's canonical rule says a file asset never uses a prefixed id — then states the rule as: "`audio/sfx/footstep-01.wav` (a file) is written `audio/sfx/footstep-01.wav`, not `audio/sfx/footstep-01.wav` with a colon" — both forms printed identically, so the sentence says nothing. And the rule is violated in the body anyway: §5.7 gives file-asset ids as `` `audio:sfx/footstep-01.wav`, `audio:music/menu-theme.ogg` `` and §12.3's `lantern.lua` calls `Audio.play("audio:sfx/collect-chime.wav", …)`. The second review's C-4 is **not** cleanly applied: the rule's own statement is garbled and two chapters still use the forbidden form. |
| K-2 | §9.2 table vs §9.2 decision vs front matter | The §9.2 table verdict for JBullet is "**Candidate for 3D, with eyes open**". The decision paragraph directly below it says JBullet is "evaluated and **not** chosen as the long-term 3D engine". The front matter (M-4) says "JBullet removed as a candidate (dead since 2010)". All three cannot be true. |
| K-3 | §0.7(4) vs Ch. 18 | Success criterion (4): "the same game installs and plays on an Android device from Google Play". Chapter 18 defers Android to after Windows ships, and §18.6 says "Android: deferred". The second review fixed this re-promise in §18.5, §18.6, §17.5 and §19.2 — but not in §0.7, where success is *defined*. As written, the plan fails its own success criteria unless Android ships. |
| K-4 | §0.3.1 vs Ch. 18 | The one-sentence goal still promises shipping "as a Windows desktop game, an Android game on Google Play, and … as close to an iOS game as Java/LWJGL can realistically get" — in the same breath, with no deferral. Same re-promise, in the goal statement itself. |
| K-5 | §19.2 vs §19.1 | §19.2's demo list says M9: "the hall is a modelled house, not a box room" (but 14A is stretch — M9's own table row says "14A stretch only"), and M10: "the hall has a garden in isometric, a sunrise, rain on the roof, and a hillside behind it" (but M10b/M10c are stretch, after Windows ships). The re-scoped table and the demo narrative describe two different roadmaps. |
| K-6 | Front matter vs ACTION_PLAN.md | Front matter: stretch items "are **146 points**". ACTION_PLAN.md: stretch is **167 points**. 146 was the *first* review's stretch figure (ACTION_PLAN.md header explains the correction to 167); the front matter was never updated. A reader who trusts the front matter understates stretch by 21 points — exactly the voice issues' 21 points, i.e. the front matter predates this round's additions. |
| K-7 | Front matter vs ACTION_PLAN.md | Front matter M-2: "Full DAG and renumbering are in `ACTION_PLAN.md` (39 issues + 4 spikes)". The action plan has **51 issues + 5 spikes**. Same staleness as K-6. |
| K-8 | Front matter | "This merged plan applies its Must-Fix items M-1 to M-11 as follows (all applied; none left unapplied — see the notes below for the two items whose application is partial by design)". No notes below name any two items. The "partial by design" clause is unverifiable — it asserts an exception without identifying it. |
| K-9 | §6.6 vs §6.7a | §6.6: "at least three shipped profiles — `Default`, `Left-handed`, `Accessible`". §6.7a: "The 'Left-handed' profile is a *saved remap*, not a first-class profile". It cannot be both a shipped profile and not a profile. |
| K-10 | §8.1a | Heading: "imgui-java spike (**S-3**, before building in-house)". Body: "(see ACTION_PLAN spike **S4**)". The correct ID is S4 (ACTION_PLAN Issue 04). The heading still says S-3 after two reviews. |
| K-11 | §10.2 vs §0.2.3 | §10.2: "On a 3.2-only driver the fallback is a non-instanced path (one draw call per particle batch of 100, capped) with a WARN." §0.2.3: "Hardware that is 3.2-only is therefore dropped by this plan". A fallback for hardware the plan drops is dead design — either the drop is wrong or the fallback is. |
| K-12 | §15.3 vs §15.4a | §15.3: a viewmodel (hands holding a lantern) "is a later phase". §15.4a: "The viewmodel … is deleted unless a task owns it — no milestone or issue owns it as written." "Later phase" and "deleted" are different statuses for the same feature. |

Also surviving from the second review's Should-fix list (not Must-fix,
but still true): §8.3 mixes widget return conventions against §8.1a's
own rule ("pick one convention … and do not mix both" — `button`
returns click-state, `toggle`/`slider` return the new value); §8.2
still decides in-house immediate-mode *before* the §8.1a spike that is
supposed to evaluate imgui-java; §1.2.2's garbled sentence ("Add
`@Tag…` and Gradle tasks new Gradle tasks to define") survives verbatim
and there is still no `testSmoke` task for the fourth test layer;
§21.5's `wetness` ultimatum is still open (Chapter 03's `Material`
still has no `wetness` field — I checked the struct); §11.7's
door-pivot rule ("enforced by the importer with a WARN") is still
claimed, and Chapters 13/14 still do not state it; the headphone
toggle's effect is still unspecified (§5.8); §6.2's GLFW edge claim
("a key pressed and released between two frames is still seen if GLFW's
callback recorded it") still carries no (c) label; `GL_FRAMEBUFFER_SRGB`
is still never named anywhere in the plan (0 hits) although §3.4's sRGB
output depends on enabling it; §15.9 still demands both playthroughs
in one acceptance list instead of splitting by milestone (first-person
at M5, isometric at M10a); ADR 0003 is still latently double-booked
(threading/allocation in §0.2.3; logging/JSON/test-taxonomy as
0001–0003 in §1.2.7/§1.5).

### 4.5 Hallucination hunt — web-verified by me, 29 November 2026

I re-checked the contested claims myself rather than trusting the second
review's Appendix B.

| Claim | My verification | Result |
|---|---|---|
| NREL SPA accuracy ±0.0003° | NREL/TP-560-34302 (Reda & Andreas 2004) via multiple sources (solarposition.org, docs.rs, ORNL) | **Confirmed.** The plan's ±0.0003° is correct; the second review's wrong ±0.0027° is gone. |
| jolt-jni 8.0.0, per-platform artifacts | Author's own docs (stephengold.github.io): `com.github.stephengold:jolt-jni-Windows64:8.0.0` (JVM) + `jolt-jni-Linux64:8.0.0:DebugSp` (native); Android AAR `jolt-jni-Android:8.0.0:SpDebug`; Maven Central confirms 8.0.0 as the newer version | **Confirmed.** The plan's coordinates match the author's guide. No `jolt-jni-*` wildcard appears in the body (only inside the front matter's *description of the old error*, which is correct as history). |
| LuaJ 3.0.2 (March 2019), Lua 5.2 only | LuaJ docs: "Luaj is a lua interpreter based on the 5.2.x version of lua"; 3.0.2 is the latest stable | **Confirmed.** One nuance the plan still omits (second review H-6, nice-to-have): Lua 5.2 has no bitwise *operators* but does have the `bit32` library — §12.2 should say so. |
| Glasgow sunrise, 21 Dec 2026, 08:46 | Multiple sources (prayer timetables, weatherhack, generalblue) give 08:46; one source gives 08:45 | **Confirmed within 1 minute.** 08:46 stands; the 08:45 variant is rounding/location, already noted in the plan's own hedging. (One crawled timeanddate table in my search returned inconsistent December times and I do not rely on it against the majority.) |
| Glasgow defaults 55.86° N, 4.25° W | Actual Glasgow 55.864° N, 4.252° W | **Confirmed** (rounding only). |
| Isometric 35.264° (`arcsin(tan 30°)`); dimetric 26.565° (`arctan(1/2)`) | Hand-checked | **Correct.** |
| 32 bones × mat4 ≈ 2 KB uniforms | 32 × 64 B = 2,048 B | **Correct arithmetic.** The justification the second review asked for (C-27) is now present in §11.4. |
| 16-bit heightmap over 4 km ≈ 6 cm precision | 4,000 / 65,535 ≈ 0.061 m | **Correct.** |
| Restitution 0.5, drop 1 m → rebound ~0.25 m | e²h = 0.25 × 1 m | **Correct.** |
| 93 weekends × 2–4 weeks ≈ 3.6–7.2 years | 186–372 weeks ÷ 52 ≈ 3.58–7.15 y | **Correct.** |
| Sight cone, §12a.3: range 15 m, half-angle 60° | No external check needed — internal judgement | **Design smell, not a hallucination.** A 60° half-angle is a 120° total cone: the shadow sees nearly everything in front of it. For a stealth/pursuit enemy that makes "sneak past" nearly impossible. Either the number is wrong (30° half-angle is the usual guard cone) or it needs a justification. Flagged in §6.1 (M3-10). |
| §9.5 friction: "the pair with the lower coefficient wins" | Standard choices are average, product, or geometric mean | **Nonstandard, unjustified.** A legitimate design decision, but an implementer following it produces nonstandard friction. Justify it or adopt the geometric mean (second review N-20, still open). |
| dyn4j 6.0.0; LWJGL 3.4.1; imgui-java; OpenGL 3.3 released March 2010 | **Not re-verified by me this round** (no contrary evidence found; the second review verified the first three on 29 Nov 2026) | No finding. I do not repeat the second review's verification as my own. |

**No new hallucination found.** The plan's external claims are, in this
round, either correct or honestly labelled (c)/(d). The (d) label now
appears 76 times and is applied inline in Chapters 01–08 (spot-verified:
§1.2.2 speed budgets, §3.2.4 anisotropy 8×, §3.3.2 polygon offset,
§3.3.3 fog density, §3.3.4 budgets, §4.5 undo depth/autosave, §5.4
32 sources and ducking numbers, §6.5 dead zone, §7.3 preset table,
§7.9 benchmark). The §23.6 vegetation test now uses a fixed named test
density (100 trees/km²) instead of the placeholder table, and the §12.8
instruction-limit test is gated on the LuaJ spike — both (d)-leaks the
second review listed are closed.

### 4.6 The new chapters, audited on their own terms

**Chapter 11a (Skeleton / Rigging, 1,627 words) — sound, with two
over-scoped sections.** The bone vocabulary, the auto-rig self-check
(every vertex weighted, no bone empty, skeleton inside mesh bounds),
the 4-bones-per-vertex / weights-sum-to-1 rules (consistent with
Chapter 11 §11.4), and the "never ships a bad rig silently" acceptance
rule are good design. The honest note that "no external rigging library
is named anywhere in this plan" and the Issue 47 prototype gate are the
right honesty. The over-scope is D-1/D-2 (§3.2): retargeting and
CCD/FABRIK answer questions the plan's one character does not ask.
Also: the auto-rig proportions (shoulder ~87%, hip ~52%, knee ~28% of
height) are plausible and labelled (d); the rig-quality score
("percentage of vertices whose strongest bone is the anatomically
nearest one") is a real metric, but no threshold is given in §11a.8 —
the acceptance says "passes the self-check" without saying what score
passes. That threshold needs a number before Issue 47 can pass.

**Chapter 12a (NPC / AI, 2,199 words) — sound core, speculative
extensions.** The FSM-first decision (behaviour trees explicitly later),
Dijkstra + A* on one graph with the test "A* returns the same cost as
Dijkstra", navmesh generated in-house with a prototype gate (Issue 45),
the 10 Hz tick, the stuck detector, and the 1 cm wall-penetration
tolerance (shared with Chapter 09) are all coherent. Three issues:
(1) §12a.4 utility scoring over the FSM is a second decision system —
an FSM whose transitions are chosen by utility scores is a behaviour
tree with extra steps, and it contradicts the chapter's own "states
first, behaviour trees later" decision (D-3). (2) §12a.6's wrong
pointer to §12a.8 (§4.3). (3) The chapter says behaviour trees are
"the later phase (after Windows ships)" but no issue, milestone, or
appendix item owns them — they are deferred into nowhere. Either give
them an appendix backlog line or delete the promise.

**§14.11 (voice dictation, 689 words) — the weakest section in the
plan.** Its honesty is real: the STT engine is explicitly *not named*,
"no STT library, cloud service, or model is claimed", "no large
language model is claimed or required", and the draft-then-verify rule
(no generated object ships without an explicit Accept) is the right
safety design. But a pipeline whose first two stages (capture → STT)
have no named engine and whose third stage (intent parser) is "rules +
a synonym table" for an open-ended vocabulary ("a guard", "a house")
cannot be estimated: Issues 50–51 (21 points) price a system whose
hardest component is unchosen. The acceptance ("10 phrases per language
produce the intended object type") is a demo, not a system test. This
is why §3.2 (D-5) moves it to backlog rather than trying to fix it in
place: it is not ready to be a numbered issue.

---

## 5. Second-review Must-fix verification — §11.1, items 1–15

Checked by me against the current files (not by trusting either review's
account of itself). "Applied" means the defect is gone from the files;
"Residue" means the main defect is fixed but a named part of it survives.

| # | Second-review Must-fix | My verdict | Evidence (current files) |
|---|---|---|---|
| 1 | Rewrite §0.5 and §0.3.3 | **Applied** | §0.5 covers Ch. 13–16, 19, 21–23, one "Chapter 20" bullet, milestone table → Ch. 19; §0.3.3 cites Ch. 20. |
| 2 | Fix pointers X-3–X-11, X-22 | **Applied** | §1.2.6 saves → Ch. 16; §2.3.2 Animator → Ch. 11; §3.9 Nanite → Ch. 20; §3.10 hot-reload → Ch. 13; §4.10 timeline → Ch. 11, material editor → Ch. 03; §5.7 MP3 → Ch. 13; §6.1 touch → Ch. 18; §7.6/§7.11/§8.7 language → Ch. 16; §4.8 PlayerStart → Ch. 06/15; §0.6 self-ref deleted; §5.5 occlusion now "post-Phase-8 stretch goal". |
| 3 | Fix pointers X-12–X-21; §14.2a house test; front-matter "15a/15b" | **Applied, with residue** | All pointers fixed (§10.1 → Phase 8B; §10.6/§11.4/§17.3 physics → Ch. 09; §14.2 glTF → Ch. 13; §14.8 packaging → Ch. 18; §17.5 save → Ch. 16, house test → Ch. 14 §14.9; §18.2 CI → Ch. 17; §18.3 compression → Ch. 13/14; M-2 now "13a/13b"). Residue: §14.2a still says the release checklist (Ch. 17) "runs" the house test instead of pointing to §14.9. |
| 4 | Delete stale §4.2 paragraph; renumber; define ui-minimal | **Applied** | One §4.2 ("Layout — and the UI dependency, fixed (M-3)") plus §4.2a; the "earliest usable widgets" sentence survives only as a quoted deletion in the front matter and §4.2 itself; ui-minimal has an API sketch, package `ui.minimal`, and tests. |
| 5 | Resolve contradictions C-2–C-27 in place | **Partial** | C-2, C-3, C-5–C-27 are resolved in place (verified individually in §4.4 and my working notes: Lua rename, UV rule, compression owner, axis colours, IK cut, save seed, coverage scope, colour-blind filter, PHYSICS_WORLD cap, HDR fallback, light budget, point shadows + IBL deferral, §20.3 thresholds, ACES wording, CSG glossary, `Camera.setMode` in §12.3, CI gate vs §17.2a, blind A/B out of R10, duplicate-name rule, §3.6 diagnostics, §0.2 wording, audio threading, ZIP+MSI, B-rep pointer, H-references + 32-bone justification). **C-4 is not clean:** §13.1a's rule sentence is garbled (K-1) and §5.7/§12.3 still use prefixed file-asset ids. **C-7 residue:** "Phase 9a/9b" (§11.4) invents a Phase 9b. |
| 6 | Fix SPA ±0.0027° → ±0.0003°; jolt-jni coordinates; "OpenGL 3.3/3.3" typos | **Applied** | SPA ±0.0003° in front matter and §21.2 context; jolt-jni per-platform artifacts in §9.2 and §24.5; 0 hits for "3.3/3.3". Web-verified by me (§4.5). |
| 7 | Milestone premises ("301 points", M9/M10/M14 numbers, M12, cadence, points defined) | **Applied, with residue** | "301 points" → 356; M9/M10/M14 numbers in the table; M12 is an 8-weekend rework block; cadence stated. Residue: M10c ("XL, stretch") is unpriced yet counted inside M10's 10 weeks (§4.1, Hole 1). |
| 8 | Qualify every Android re-promise (§18.5, §18.6, §17.5, §19.2 M14) | **Applied in the four named places; NOT applied in §0.7(4) and §0.3.1** | The four named places now read "Windows; Android only after the deferred port". But §0.7(4) and §0.3.1 still promise Android unconditionally (K-3, K-4) — the same re-promise, in the two places that define success and the goal. The second review's list did not name them; I found them independently. |
| 9 | Fix OpenGL 3.3 labelling slips | **Applied** | §0.1/§0.2, Ch. 03 grounding note, Ch. 20 grounding note and §24.5 item 6 all now say 3.2-era triangle / 3.3 Phase 2 target. |
| 10 | Apply label (d) inline in Chapters 01–08 | **Applied** | (d) appears 76 times in the plan; spot-verified inline in §1.2.2, §3.2.4, §3.3.2–§3.3.4, §4.5, §5.4, §6.5, §7.3, §7.9. The (d)-leaking acceptance criteria (§23.6 fixed test density; §12.8 spike-gated) are closed. |
| 11 | Decide the Phase 4–6 UI interim | **Applied** | §5.8, §6.6, §7.7 each carry a "Before Phase 7 (UI interim)" note: JSON-only in Phases 4–6, UI controls in Phase 7. |
| 12 | Split Phase 2 acceptance by sub-phase | **Applied** | §3.8 now has separate 2A / 2B / 2C acceptance lists. |
| 13 | Fix Issue 43 classification; rename "Phase 15" → Phase 14 | **Applied** | ACTION_PLAN.md header restates the counts (non-spike 434 → 523 after the 8 added issues; core 288 → 356; spike total 20; grand total 543); Issue 43 is now "[Phase 14] iOS decision" with `phase-14`. |
| 14 | Fix backwards edge Issue 24 Blocks 22 | **Applied** | Issue 24 is now Blocked by Issue 22; Issue 22 Blocks Issue 24. |
| 15 | Reconcile all 20 Blocks/Blocked-by mismatches | **Applied** | 0 mismatches by script over all 51 issues; header defines Blocks as direct-only. (Semantic edge errors remain — §4.2 — but that is new work, not this item.) |

**Score: 12 of 15 fully applied; 2 applied with residue (items 3, 7);
1 partial (item 5, on C-4/C-7).** The Must-fix round was done
substantially better than the round the second review criticised. What
remains is residue and staleness, not a second layer of paste — with the
exception of C-4, which was genuinely not finished.

Second-review Should-fix items I checked and found **still open**
(not blocking publication, but open): N-3 (no Phase 3 stand-ins named
for input/assets — §4.3's WASD fly-camera needs Phase 5 input, §4.4's
"Reimport (Chapter 13)" needs Phase 11 assets); N-4 (spike pre-decided:
§8.2 decides in-house before the §8.1a spike; S-3/S4 IDs; the six
widgets never named); N-5 (mixed widget return conventions); N-8
(§15.9 not split by milestone); N-11 partial (GLFW edge claim still
unlabelled (c); OpenAL thread-safety now labelled (c)); N-12
(`GL_FRAMEBUFFER_SRGB` still never named); N-13 (same-frame
press+release consumer semantics unstated; Left-handed status);
N-14 (garbled Gradle sentence; no `testSmoke`); N-16 (`wetness`
ultimatum still open); N-17 (door-pivot rule still unowned); N-18
(timeline/Lua scrub rule still "state in the implementation"); N-20
(friction rule unjustified); N-23 (headphone toggle unspecified);
AP-6 (minimal profiler "lands in Phase 2" but no Phase 2 issue owns
instrumentation — Issues 08/09/10 Scope contain zero "profil" hits);
AP-10 partial (house test removed from Issue 35's AC; "CI green on all
three OSes" still asserted while §17.2a questions macOS OpenGL);
DoD boilerplate still byte-identical across all 51 issues (1 distinct
body). Fixed since the second review and verified by me: N-10 (§7.9
16.6 ms vs §7.10 now agree at ≥ 60 fps), N-15 ("five new primitives,
six including the triangle"), N-19 (treeline formula deleted), N-24
(JBullet example removed from §1.2.7), A-3 (ROOF layer — Issue 19 now
cites Chapter 15/Issue 20 correctly), A-4 (Issue 28 names Glasgow),
A-5 (Issue 09 H36 corrected + 2B-ii AC bullet added), A-6 (Issue 41
`needs-spike` dropped), AP-4 (Issue 27 in-isolation test), AP-5
(Issue 18's Lua binding explicitly "owned by Issue 24"), AP-7 (Android
audio decision folded into Issue 37; Issue 14 states "No OpenAL
spike"), AP-9 (Issue 36 retitled ZIP-first; Issue 19's conditional
re-pointing deleted, A* stays at 13).

---

## 6. Consolidated fix list

**How to apply:** edit the original paragraphs. Do **not** add another
corrective subsection — the plan's failure mode in the last round was
exactly that, and this round largely avoided it. After applying the
Must-fix items, re-run the mechanical checks in Appendix A.

### 6.1 Must-fix (blocking — do before publishing)

1. **Front-matter stale counts (ENGINE_PLAN.md, front matter).**
   "146 points" → **167**; "(39 issues + 4 spikes)" → **(51 issues +
   5 spikes)**; "25 draft chapters" → **27 chapters (00–24, 11a,
   12a)**; either name the "two items whose application is partial by
   design" or delete the clause. (K-6, K-7, K-8.)
2. **Finish C-4 (ENGINE_PLAN.md §13.1a, §5.7, §12.3).** Rewrite the
   garbled sentence so the two forms are actually distinguishable
   (path-relative `audio/sfx/footstep-01.wav` vs prefixed
   `audio:sfx/click`), and change §5.7's asset ids and §12.3's
   `Audio.play("audio:sfx/collect-chime.wav", …)` to the path-relative
   form — or amend the rule. The canonical rule must be true of its
   own examples. (K-1.)
3. **Numbering (ENGINE_PLAN.md §23.2, §0.2).** Merge the duplicate
   §23.2 into one section; reorder §0.2.1/§0.2.2/§0.2.3 into logical
   order. (C-2.)
4. **Issue map (ACTION_PLAN.md, Issue map).** Add rows for Issues
   44–51 (Review ref, title, points, labels); delete or fulfil the
   "(checked below)" parenthetical on the no-later-dependency rule.
   (§4.1 Hole 2; §4.2.)
5. **Dependency-graph semantics (ACTION_PLAN.md, Issues 03, 04, 05,
   07, 08, 10, 14, 18, 21, 24, 27, 36, 40, 43, 44).** At minimum:
   remove Issue 27 from Issue 36's Blocked-by; remove Issue 36 from
   Issue 40's Blocked-by; remove Issues 36/40 from Issue 43's
   Blocked-by (an iOS triangle spike must not wait on Android
   shipping); add Issue 03 → Issue 08 and Issue 04 → Issue 17 gating
   (or drop the `needs-spike` labels); add Issue 20 to Issue 44's
   Blocked-by. Justify or delete the Issue 10 → 11, 21 → 24,
   14 → 24/28 and Issue 11 → 18 edges. (§4.2.)
6. **Android/iOS promises in the goal and success criteria
   (ENGINE_PLAN.md §0.3.1, §0.7).** Qualify both to match Chapter 18:
   Windows first; Android after Windows ships; iOS a decision point,
   not a deliverable. (K-3, K-4.)
7. **Milestone demos (ENGINE_PLAN.md §19.2).** Rewrite the M9 and M10
   demo lines to match the re-scoped table (no modelled house at M9
   unless 14A ships; no garden/sunrise/rain/hillside at M10 — those
   are stretch, after Windows ships). (K-5.)
8. **Price M10c or exclude stretch from the total (ENGINE_PLAN.md
   §19.1).** Give M10b/M10c week figures, or label the 93-weekend
   total "core milestones only". An XL milestone counted as 0 weeks
   makes the total false. (§4.1 Hole 1.)
9. **Physics table (ENGINE_PLAN.md §9.2).** Change JBullet's verdict
   to "evaluated, not chosen" to match the decision paragraph and the
   front matter; delete the dyn4j row or name the 2D game that needs
   it. (K-2.)
10. **New-chapter defects (ENGINE_PLAN.md §12a.6, §11.4, §12a.3).**
    §12a.6 "(12a.8)" → **§12a.10**; §11.4 "Phase 9a/9b" →
    **"Phase 9a"**; §12a.3 sight cone half-angle 60° — justify it or
    narrow it (30° is the usual guard cone). (§4.3, §4.5.)
11. **Apply the cut list (§3).** At minimum C-1 (front-matter
    collapse), C-2 (duplicate §23.2), D-5 (voice to backlog) and D-7
    (compress Chapters 21–23). The plan must leave this round no
    larger than it entered it: **target ≤ 55,000 words** for
    ENGINE_PLAN.md, verified by `wc -w`.
12. **3.2-only fallback (ENGINE_PLAN.md §10.2).** Delete the
    non-instanced fallback for 3.2-only drivers (hardware dropped in
    §0.2.3) or reverse the drop. One of the two sentences must go.
    (K-11.)

### 6.2 Should-fix (before the first milestone is worked)

- **ENGINE_PLAN.md §8.1a/§8.2/§8.3:** fix the spike ID (S-3 → S4 in
  the heading); make the imgui-java spike genuinely gate §8.2 or
  delete it; name the six widgets; apply one return convention to
  the §8.3 table. (K-10; N-4; N-5.)
- **ENGINE_PLAN.md §6.6/§6.7a:** Left-handed is a saved remap, not a
  profile — delete it from the profile list (C-7). State what an
  edge-triggered consumer does with a same-frame press+release.
  (K-9; N-13.)
- **ENGINE_PLAN.md §1.2.2:** fix the garbled Gradle sentence; add
  the `testSmoke` task or state that smoke runs under `test`. (N-14.)
- **ENGINE_PLAN.md §0.2.3 / §1.2.7 / §1.5:** resolve the latent ADR
  0003 double-booking (threading vs test taxonomy). (N-6.)
- **ENGINE_PLAN.md §3.4:** name the `GL_FRAMEBUFFER_SRGB` enable
  step (or the sRGB framebuffer format) and add the test, or the
  §3.6 colour acceptance is unachievable as specified. (N-12.)
- **ENGINE_PLAN.md §21.5 vs §3.2.3:** add `wetness` to the Chapter 03
  `Material` struct or delete the wet-weather feature. An inline
  ultimatum is not a decision. (N-16.)
- **ENGINE_PLAN.md §11.7 vs Ch. 13/14:** state the door-pivot rule
  (mesh origin at the hinge) in Chapter 13 or 14, or delete the
  "enforced by the importer with a WARN" claim. (N-17.)
- **ENGINE_PLAN.md §5.8:** specify the headphone/speaker toggle's
  distance-model change with numbers, or delete the toggle (C-6).
  (N-23.)
- **ENGINE_PLAN.md §6.2:** mark the GLFW edge-delivery claim (c) or
  spike it — §6.7a's press+release test depends on it. (N-11.)
- **ENGINE_PLAN.md §15.9:** split acceptance by milestone
  (first-person at M5; isometric + cutaway + grid A* at M10a). (N-8.)
- **ENGINE_PLAN.md §15.3/§15.4a:** one status for the viewmodel
  ("later phase" or "deleted"). (K-12.)
- **ENGINE_PLAN.md §12.2:** "no bitwise operators (bit32 library
  only)". (H-6.)
- **ENGINE_PLAN.md §9.5:** justify "the pair with the lower
  coefficient wins" or adopt the geometric mean. (N-20.)
- **ENGINE_PLAN.md §11.6/§11.7a:** state the timeline/Lua scrub
  rule in §11.6 (events fire once per forward pass; no double-fire
  on scrub). (N-18.)
- **ENGINE_PLAN.md §12a.2:** give behaviour trees an appendix
  backlog line with an owner, or delete the "later phase" promise.
- **ENGINE_PLAN.md §11a.8:** name the rig-quality score threshold
  that passes the auto-rig self-check.
- **ENGINE_PLAN.md §4.3/§4.4:** name the Phase 3 stand-ins for
  input (Phase 5) and assets (Phase 11) — or defer the fly-camera
  and Reimport features to their phases. (N-3.)
- **ACTION_PLAN.md:** add profiler instrumentation to an Issue
  08/09/10 task or delete Issue 34's "lands in Phase 2" sentence
  (AP-6); tailor the Definition of Done per issue type — one
  boilerplate across 51 issues is vacuous for spikes, docs and
  device issues (e.g. Issue 42, Issue 43); record the macOS/OpenGL
  decision before Issue 35 asserts "CI green on all three OSes"
  (AP-10); justify or remove the Issue 18 Blocked-by Issue 11 edge.
- **ENGINE_PLAN.md §20.2 / Ch. 12 §12.7:** already covered by cut
  C-3 — if C-3 is not applied, at minimum name an owner for the
  material editor or delete it from Chapter 20.

### 6.3 Nice-to-have

- Chapter/phase map (§0.5): list Chapter 12 before Chapter 12a.
- §11.7 "Phase 9A" → "Phase 9a" (capitalisation).
- §14.2a: "the release checklist (Chapter 17) runs it" → point to
  Chapter 14 §14.9.
- §7.3: delete "in the new numbering".
- §21.7: the June 06:00 row still prints "azimuth ~— (deleted…),
  elevation ~— (deleted…)" — delete the dead placeholders entirely
  instead of annotating them as deleted.
- §24.5 item 6a: the "no such spike issue exists yet" note for
  Android audio is now stale (Issue 37 folds the decision in) —
  update it.
- Front matter: "17,436 words" for the first review — `wc -w` on the
  file gives 17,751. Cite the file, not the number.

---

## 7. What is sound (verified independently, no finding)

- **Chapter 01:** test taxonomy, golden-image discipline (tolerance +
  deliberate regeneration + diff image), config fallback rules,
  lifecycle/leak tracker — coherent and appropriately small for
  Phase 0.
- **Chapter 02:** ECS-over-scene-graph rationale, `Parent` as a
  component, atomic serializer, hierarchy edge cases — sound; the
  duplicate-name rule is now consistent across §2.3.2, §2.4.1 and
  §2.9.
- **Chapter 03 (technical core):** PBR metallic-roughness, sRGB
  texture handling, Cook-Torrance/GGX, split-sum IBL with the 2B-ii
  split and deferral rule, light-probe fallback instead of fake
  real-time GI, forward renderer with an enforced light budget,
  magenta-placeholder failure policy — sound once K-1's asset-id
  examples are fixed.
- **Chapter 04 (mechanics):** command-pattern undo (one command per
  drag, transactional `execute()`), play/stop snapshot restore,
  autosave-never-overwrites-real-file — sound; ui-minimal is now
  properly defined with an API sketch and tests.
- **Chapters 05–07 (models):** five-bus mixer with ducking and
  squared slider law, action-not-keys with conflict Swap/Replace/
  Cancel, radial dead-zone formula, Apply + 15-second-revert safety
  net, settings migration/clamping — all sound as designs.
- **Chapter 08:** immediate-mode rationale, focus-ring/gamepad
  parity, screen state machine with push/pop back-stack, theme-as-data
  — sound; the problems are spike ordering and the widget catalogue
  size (§3.3, G-2), not the design.
- **Chapter 09 physics design:** two-stage custom-then-Jolt plan,
  fixed timestep + interpolation, character-controller-not-dynamic-
  body, budget-gated Jolt trigger — sound engineering (apart from the
  friction rule and the JBullet table row).
- **Chapter 10 OpenGL honesty:** the 4.3/compute-shader exclusion,
  transform-feedback path, SoA/pooling design — correct and
  well-argued (apart from the 3.2-only fallback, K-11).
- **Chapter 11a/12a core:** auto-rig self-check, FSM-first NPCs,
  Dijkstra/A* on one graph, in-house navmesh with a prototype gate —
  sound (the extensions are the problem, §3.2).
- **Chapter 14 toolset/inference:** SketchUp conventions, status bar
  + Measurements box, 15-minute house test — faithfully specified
  and testable.
- **Chapter 15 isometric maths:** orthographic projection,
  35.264°/26.565° angles, cutaway tools, grid-A* click-to-move —
  correct and complete.
- **Chapter 18:** the iOS/Android analysis remains exemplary —
  genuinely honest about what Java/LWJGL cannot do, with the iOS path
  costed as a gated spike rather than promised. (The graph then
  undermines it by gating that spike on Android shipping — §6.1
  item 5.)
- **Chapter 22 licence handling:** SRTM/OSM licensing, offline-only
  import, attribution in the shipped game, void-flagging — exemplary.
- **ACTION_PLAN.md arithmetic, template and Fibonacci discipline:**
  fully verified (§4.1) — counts, splits, template conformance and
  the `Blocked by` DAG are all sound; the defects are classification,
  stale index, and edge semantics, not arithmetic.

---

## Appendix A — Mechanical check log (how §4 was verified)

All checks run by script against the files as found on 29 November 2026
(`wc -w` / `wc -l`; Python `re` over the full text; DFS over the
`Blocked by` graph). No plan file was modified.

- Word/line counts: ENGINE_PLAN.md 60,934 words / 2,238 lines;
  ACTION_PLAN.md 23,862 words / 3,452 lines; front matter 1,803 words;
  Ch. 11a 1,627; Ch. 12a 2,199; §14.11 689; Ch. 21–23 5,830.
- Headings: 300 numbered headings in ENGINE_PLAN.md; duplicate
  section number found: §23.2 × 2; §0.2.3 printed before §0.2.1/§0.2.2.
- Section-reference audit: every `§N` reference checked against the
  heading set — only `§4` and `§5` bare references (both in front-matter
  prose, not pointers) unmatched; chapter references all resolve to
  00–24/11a/12a.
- Story points: parsed per issue from `### Story Points`; totals
  recomputed (523 / 167 / 356 / 543); Fibonacci set check passed;
  distribution 29×13, 16×8, 4×3, 1×5, 1×21.
- Dependency graph: DFS over `Blocked by` — no cycles, no backwards
  edges, no self-edges; `Blocks` vs `Blocked by` reciprocity — 0
  mismatches (51 issues).
- Grep audits (counts): "3.3/3.3" 0; `GL_FRAMEBUFFER_SRGB` 0;
  `audio:sfx/` 5 hits in the plan (2 file-asset violations: §5.7,
  §12.3); "Chapter 17 in the new numbering" 1 (§7.3); "testSmoke" 0;
  "new Gradle tasks to define" 1 (§1.2.2); "Phase 9a/9b" 1 (§11.4);
  "wetness" 2 (both §21.5); "S-3" 1 vs "S4" 1 (§8.1a); Issue map rows
  43 (01–43 only); Definition-of-Done distinct bodies 1 across 51
  issues; "(d)" 76 occurrences.
- Milestone sum: midpoints recomputed term-by-term = 93 weekends;
  93 × 8 = 744 ≈ 740 h; cadence arithmetic 186–372 weeks ≈ 3.6–7.2 y.

## Appendix B — Web-verification log (29 November 2026, my own searches)

| Claim | Sources consulted | Result |
|---|---|---|
| NREL SPA accuracy | NREL/TP-560-34302 (Reda & Andreas 2004); solarposition.org; docs.rs; ORNL | ±0.0003° confirmed |
| jolt-jni 8.0.0 coordinates | stephengold.github.io (author's "add to project" guide); Maven Central (`jolt-jni-Windows64`, `jolt-jni-Linux64`) | 8.0.0 + per-platform artifacts + `DebugSp` / `SpDebug` classifiers confirmed |
| LuaJ 3.0.2 / Lua 5.2 | LuaJ docs (luaj.org via forks); release notes | 3.0.2 = Lua 5.2.x, March 2019, confirmed |
| Glasgow sunrise 21 Dec 2026 | Multiple sunrise/prayer sources; weatherhack; generalblue | 08:46 confirmed (one source 08:45 — rounding) |
| Glasgow coordinates | Standard gazetteer values | 55.864° N, 4.252° W — plan's 55.86/−4.25 is rounding only |

Not re-verified by me this round (no contrary evidence; second review
verified them 29 Nov 2026): dyn4j 6.0.0, LWJGL 3.4.1, imgui-java,
OpenGL 3.3 release date (March 2010).

---

*End of third review. Files reviewed: `docs/ENGINE_PLAN.md` (60,934
words) and `docs/ACTION_PLAN.md` (23,862 words, 51 issues). No plan
file was edited and nothing was pushed as part of this review.*
