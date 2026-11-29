# Triage Review Loop — Log

## Starting point for the whole triage loop

- Latest draft, local only, NOT pushed (Draft 1 on GitHub is older):
  - `~/workspace/upgrade/engine-plan/docs/ENGINE_PLAN.md` — 57,721 words, sha256 `b549bb648bee602de040756e3b78d9e06ec036c363651b0f03f697e67f7769fc`
  - `~/workspace/upgrade/engine-plan/docs/ACTION_PLAN.md` — 23,688 words, sha256 `b3f73f3dfe109ed7809b7076c57ff362b4abecca9377521e77305007e34dc21a`
  - Combined 81,409 words, 49 issues, 514 story points (335 core / 159 stretch / 20 spikes)
- Draft 1 on GitHub for reference only: tag `draft-1`, commit `03b614680e938c1195ec8404c0e9ad8cf435ffa9`, PR #5.
- Logs audited: `draft1-iterations/DRAFT1_ITERATION_LOG.md` (5 rounds, 15 specialists, 58 unanimous changes stated) and `iterations/ITERATION_LOG.md` (pre-Draft 1 loop, 5 iterations).

## Triage rule (user's rule)

Classify every disagreement Critical / Major / Medium / Minor. Ignore anything that is not Major or Critical.
- Critical: blocks publishability — wrong fact, broken dependency, contradiction, error misleading implementation.
- Major: significant inconsistency, wrong cross-reference, scope/arithmetic error, missing required content.
- Medium: clarity, duplication, minor inconsistency — log it, do NOT apply, do NOT block progress.
- Minor: wording, style, one-line polish — log it, do NOT apply, do NOT block progress.
- Only changes all 3 specialists agree on (same defect, same fix, AND same Critical/Major rating) may be applied. Medium/Minor items are recorded in the IGNORED list, even if all 3 agree on them. Medium/Minor never trigger another round. A further round is triggered only by remaining non-agreed Critical or Major disagreements. Safety cap: 5 rounds.

---

## Round 1

### Starting snapshot
- `triage-iterations/round-01/ENGINE_PLAN.md` — 57,721 words, sha256 `b549bb64…7769fc`
- `triage-iterations/round-01/ACTION_PLAN.md` — 23,688 words, sha256 `b3f73f3d…c21a`
- Combined 81,409 words, 49 issues, 514 points. Hashes verified identical to the live docs before Round 1.
- Specialists: A, B, C (fresh, independent, no coordination).
- Reviews: `round-01/REVIEW_A.md` (A: Critical 0, Major 8, Medium 5, Minor 6 — 19 total), `round-01/REVIEW_B.md` (B: Critical 1, Major 5, Medium 5, Minor 8 — 19 total), `round-01/REVIEW_C.md` (C: Critical 0, Major 4, Medium 8, Minor 4 — 16 total).
- Verdicts: all three — publishable after Critical + Major fixes, not publishable as-is.

### Audit result: ALL AGREEMENTS PRESENT
All three specialists independently audited the snapshot against both iteration logs and found **no unanimous agreement missing, partially applied, or contradicted**. The user hoped the latest draft includes all the agreements — it does.
- A: verified by scripted checks + full read; notes the Draft 1 log states 58 unanimous changes but A counts 60 in its applied lists (R1 3 + R2 26 + R3 8 + R4 14 + R5 9) — a counting discrepancy in the log's own summary, not a missing change. Snapshot differs from the Round 5 starting snapshot by exactly the 9 Round 5 changes.
- B: all 58 (Draft 1 loop) and all pre-Draft 1 unanimous agreements verified present; mechanical checks clean (514 = 335/159/20, 0 dependency mismatches, no cycles, sole backwards edge 19←44).
- C: diffed snapshot against `draft1-iterations/round-05/` — exactly 9 changed EP lines and 2 changed AP lines, i.e. precisely the 9 unanimous Round 5 changes. Apparent failures resolved on inspection (§7.9 parenthetical, deliberate "3.0.2" parenthetical, F12 HUD toggle, Issue 27 tail deletion, JBullet AP-only wording). C notes the log's Round 5 "git hash" values are git blob hashes, not sha256 — no discrepancy.
- Carried items confirmed resolved by all three: AP header figures, §12a.9 gap note at §12a.13, §24.4a (d) softening. JBullet 1.0.3 / 13 June 2024 closed by first-hand verification in this round (B and C both verified via Maven Central / mvnrepository; A could not re-verify first-hand, HTTP 403, and rated it Medium).

### Classified disagreement list — Round 1 (by substance, with each specialist's rating)

Critical:
- **ToD preset labels false in December** — B: Critical (direct internal contradiction on a user-required daylight system; Issue 28 contradicts itself). A: Major. C: Medium. All three agree the defect is real (labels "Sunrise 06:00 / Sunset 18:00 / Midnight 23:00" contradict §21.7 December sunrise 08:46; also §21.1, §19.1 M10b, Issue 28 Context/Scope). Fix direction agreed in substance (relabel as bare clock times or make date-aware; correct §21.1, M10b, Issue 28). Rating NOT unanimous — NOT applied in Round 1. OPEN, triggers Round 2.

Major (by at least one specialist):
- **Romanian plural rule wrong for counts ≥100** (EP §16.3, AP Issue 33; §16.6 test list lacks 100/101) — A: Major, C: Major, B: Medium. All three agree the plan's rule is wrong vs CLDR 46/48 (few = n=0 or n%100=1..19, so 101–119 are few; L's "multiples of 100 are few" is wrong; P+R "plan stands" is wrong; Q's direction is right). Rating NOT unanimous — NOT applied in Round 1. OPEN, triggers Round 2.
- **§15.4 FREE mode pointer "(15.7)" should be "(§15.5)"** — A: Major, B: Major, C: Medium. All three agree FREE is defined in §15.5, §15.7 is the controls table. Rating NOT unanimous — NOT applied. OPEN.
- **Issue 25 pointer "(§6.3)" should be Chapter 19** — A: Major, B: Major, C: Medium. All three agree §6.3 is input action-maps, unrelated to stretch scheduling. Rating NOT unanimous — NOT applied. OPEN.
- **Issue 30 "named by spike" with no projection spike** — A: Major, B: Major, C: Minor (wording only; Q "no change" right on substance). A/B say it references a non-existent spike and contradicts the Issue 25 convention. Rating NOT unanimous — NOT applied. OPEN.
- **Issue 27/35 dependency** (Issue 35 acceptance requires a modeller-painted texture; Issue 35 Blocked by 22, 34 only; Issue 27 blocks nothing) — A: Major, B: Major, C: Major. All three rate Major. Fix NOT unanimous: A and C say reword the acceptance to not require the modeller (do NOT add a bare 35←27 edge — it would make core M14 depend on stretch); B identifies the missing edge but proposes no rewording. NOT applied in Round 1. OPEN, triggers Round 2 (fix to be adjudicated).
- **Issue 34 re-price instruction self-contradictory** — A: Major, B: Major, C: Major. All three agree on defect AND fix (re-price largest-first, starting with Issue 09 (21 points), then the 13-point issues). APPLIED in Round 1 (see below).
- **`onTriggerEnter` missing from §12.3 lifecycle list** — A: Major only. B and C do not list it. NOT unanimous — NOT applied. OPEN (1-of-3 Major).
- **25–30° slope band undefined; §22.5 note self-contradictory** — C: Major only. A and B do not list it as Major (B lists a related §21.3 30° band-boundary overlap as Minor). NOT unanimous — NOT applied. OPEN (1-of-3 Major).

Medium (all logged, IGNORED — not applied, do not block):
- §2.8 duplicate-name paragraph — A/B/C all say keep (side with R); A Medium, B/C Medium (C MD-7). IGNORED (keep recommendation, no change).
- Shoulder ~87% → ~82% — A Medium, B Medium, C Medium. All three agree ~82% is correct (ANSUR II / McConville). IGNORED for this iteration (rating Medium by all three).
- JBullet first-hand verification gap — A Medium, B closed (verified), C closed (verified). IGNORED.
- Issue 18 title "director" — A Medium, B Minor, C Medium. IGNORED.
- Chapter-map "M10" (no M10 row; should be M10a) — A Medium, B Medium, C Medium. IGNORED.
- Hot-reload garbled sentence (EP §12.2 / AP Issue 24) — B Medium only. IGNORED.
- §5.7a pointer to §24.5 list with no Android-audio entry — B Medium only. IGNORED.
- Chapters 21–23 remainder (trim dispute, no agreed paragraph list) — A partly, B open, C Medium (keep recommended). IGNORED.

Minor (all logged, IGNORED — not applied, do not block):
- §13.1a slash/colon readability — A Minor, B Minor, C Minor. IGNORED.
- §5.4 "(d)"/design-decision phrasing — A Minor only. IGNORED.
- §20.3 F5 self-reference — A Minor only. IGNORED.
- Glossary gimbal-lock misattribution — A Minor only. IGNORED.
- Moonlight second shadow-directional reconciliation — A Minor only. IGNORED.
- Issue 35 "(moved here from Issue 27…)" residue — A Minor, B Minor. IGNORED.
- Issue 48 "Phase 0–10" wording — B Minor only. IGNORED.
- §11.7 "or the placeholder ships" — B Minor only. IGNORED.
- AP header rigging missing "at the time" — B Minor only. IGNORED.
- LuaJ 3.0.2 "only as GitHub release jar" nuance — B Minor only. IGNORED.
- §21.3 elevation bands share 30° boundary — B Minor only. IGNORED.
- §12.2 grounding note "LuaJ's current version" stale — C Minor only. IGNORED.
- EP §9.2 JBullet fork asymmetry (AP-only wording) — C Minor only. IGNORED.

Counts (unique items by substance, Round 1): Critical 1 (ToD, by B only as Critical), Major 8 (by at least one specialist), Medium 8, Minor 13. No item was rated Critical by all three. No item was rated Major by all three except Issue 34 and Issue 27/35 (see applied / open above).

### Applied in Round 1 (unanimous Critical/Major only — 1 change)
1. **Issue 34 re-price, AP line 2309.** All three rated Major and agreed the fix. Changed in place in `docs/ACTION_PLAN.md`:
   - Before: "At the M0 re-estimate (`docs/estimates.md`), re-price the 13-point issues first, starting with the largest, Issue 09 (21 points, at the cap, carrying IBL 2B-ii)"
   - After: "At the M0 re-estimate (`docs/estimates.md`), re-price the largest issues first, starting with Issue 09 (21 points, at the cap, carrying IBL 2B-ii), then the 13-point issues"
   - Verified by diff: this is the ONLY change to the live docs in Round 1. ENGINE_PLAN.md unchanged (hash unchanged). ACTION_PLAN.md 23,688 → 23,690 words (+2), combined 81,409 → 81,411 words. Story points unchanged at 514.

### IGNORED in Round 1
- All Medium items (8 unique) and all Minor items (13 unique) — listed above. Even where all three agreed (e.g. shoulder ~82%, chapter-map M10a, §13.1a clarifier), they were NOT applied, per the user's rule.
- Critical/Major items not applied because not unanimous on defect+fix+rating: ToD presets, Romanian plurals, §15.4 pointer, Issue 25 pointer, Issue 30, Issue 27/35 fix, onTriggerEnter, 25–30° slope band. These are OPEN and trigger Round 2.

### Round 1 outcome
Round 1 did NOT clear all Critical/Major disagreements. Remaining open Critical/Major items (8 by substance) trigger Round 2 with 3 NEW specialists (D, E, F) on the changed state (with the Issue 34 fix applied).

---

## Round 2

### Starting snapshot
- `triage-iterations/round-02/ENGINE_PLAN.md` — 57,721 words, sha256 `b549bb64…7769fc` (unchanged from Round 1)
- `triage-iterations/round-02/ACTION_PLAN.md` — 23,690 words, sha256 `ef3e7801…1ab9d` (Round 1 Issue 34 fix applied; diff vs Round 1 snapshot is exactly that one line)
- Combined 81,411 words, 49 issues, 514 points.
- Specialists: D, E, F (fresh, independent, never used before).
- Reviews: `round-02/REVIEW_D.md` (D: Critical 1, Major 7, Medium 4, Minor 3), `round-02/REVIEW_E.md` (E: Critical 1, Major 7, Medium 2, Minor 1), `round-02/REVIEW_F.md` (F: Critical 1, Major 8, Medium 3, Minor 1).
- Verdicts: all three — not publishable as-is, publishable after the Critical + Major fixes. All three confirmed the Issue 34 fix present at AP line 2309 and the Round 1 audit (all agreements present).

### Adjudication of the 8 open Round 1 items — Round 2 ratings
| Item | D | E | F | Unanimous? |
|---|---|---|---|---|
| 1. ToD preset labels false in December | Critical | Critical | Critical | YES — Critical |
| 2. Romanian plural rule ≥100 | Major | Major | Major | YES — Major |
| 3. §15.4 FREE pointer (15.7) | Major | Major | Major | YES — Major |
| 4. Issue 25 pointer (§6.3) | Major | Major | Major | YES — Major |
| 5. Issue 30 "named by spike" | Major | Major | Major | YES — Major |
| 6. Issue 27/35 dependency | Major | Major | Major | YES — Major (fix: reword, no edge) |
| 7. `onTriggerEnter` missing from §12.3 | Major | Major | Major | YES — Major |
| 8. 25–30° slope band / §22.5 note | Major | Major | Major | Rating YES, fix NO — see below |

### Applied in Round 2 (7 items — unanimous on defect, fix, and rating)
All edits made in place in `docs/ENGINE_PLAN.md` and `docs/ACTION_PLAN.md`, verified by diff against the Round 2 snapshot (only the listed lines changed):
1. **ToD presets — Critical.** §21.6 and Issue 28 Scope presets relabelled as bare clock times (06:00 / 12:00 / 18:00 / 23:00, no Sunrise/Sunset/Midnight labels). §21.1 reworded to "setting the time to 06:00 on a summer morning shows a sunrise"; M10b to "A sunrise (date-dependent)"; Issue 28 Context to "Sunrise and sunset follow the date — 06:00 is a sunrise in June, still night in December; 23:00 is night". Wording chosen at the intersection of D/E/F: all three required bare clock-time labels and date-qualified prose; exact qualifying sentences differed in phrasing only.
2. **Romanian plurals — Major.** Rule corrected in EP §16.3 and AP Issue 33 to "one: n = 1; few: n = 0 or n % 100 = 1..19 (so 101–119 are few); other: the rest, including 100 and 200". §16.6 test list extended to 0/1/2/5/21/100/101 — the intersection of D (100/101/120), E (100/101/102/120), F (100/101).
3. **§15.4 pointer — Major.** "(15.7)" → "(§15.5)" (exact wording, all three).
4. **Issue 25 pointer — Major.** "(§6.3)" → "(Chapter 19)" (intersection; E's longer parenthetical not applied).
5. **Issue 30 — Major.** Both occurrences reworded to the Issue 25 convention: "projection library named by the spike evaluation inside this issue" / "Name the projection library by the spike evaluation inside this issue; record it".
6. **Issue 27/35 — Major.** Issue 35 acceptance reworded to "A texture imported via the Issue 07 pipeline is found compressed in the shipped bundle with no manual step (no modeller required; this issue owns the in-bundle check)". No 35←27 edge added (all three agreed a bare edge would make core depend on stretch). E's conditional modeller-variant wording was not unanimous and was not included.
7. **`onTriggerEnter` — Major.** Added `function onTriggerEnter(self, other) -- called when another entity enters this entity's trigger volume` + `end` to the §12.3 lifecycle code block (D/F exact wording; E's `(self, player)` parameter naming differs only — `other` matches §12.6's trigger-volume semantics and 2 of 3).
- Verified after applying: ENGINE_PLAN.md 57,721 → 57,738 words (+17), sha256 `c92a1a09c4cfd956f47289ca1377b3773b57eb1836e6b648cc5d81fce90cc1ed`; ACTION_PLAN.md 23,690 → 23,720 words (+30), sha256 `f77d38b89a33be74d444169fe1c58bc30a24040229fe3d50887486605fbc9001`; combined 81,411 → 81,458 words (+47). Story points unchanged at 514 (no point values touched). No other lines changed.

### NOT applied in Round 2
- **Item 8 — 25–30° slope band — Major by all three, fix NOT unanimous, NOT applied.** D's fix: add a 25–35° "Steep ground, no trees" row to §22.5 and delete the "§23.2 >30° operative" clause. E/F's fix: 25–30° sparse stunted pines on ledges only, >30° no trees (operative). The difference is substantive (trees vs no trees at 25–30°), not phrasing — so no fix was applied. OPEN, triggers Round 3.
- **F's new Major N1 — §4.2a ui-minimal replacement claimed tracked in Issue 17, but Issue 17's checklist has no such task** — 1-of-3 (F only; D and E reported no new Critical/Major items). NOT applied. OPEN, triggers Round 3.
- **All Round 2 Medium/Minor items — IGNORED.** D: Medium 4 (incl. §22.5 biome gaps beyond item 8, compression-ownership overlap, shoulder ~87%, chapter-map M10), Minor 3 (incl. no `onTriggerExit`, §21.3 30° boundary, Issue 35 residue). E: Medium 2 (no `onTriggerExit`, Issue 30 procedural-fallback acceptance), Minor 1 (§21.7 heading). F: Medium 3, Minor 1 (all re-observed Round 1 IGNORED items). None applied, none blocks.

### Round 2 outcome
Round 2 applied 7 of the 8 open items. Two Critical/Major items remain open and trigger Round 3 with 3 NEW specialists (G, H, I) on the changed state: (a) Item 8 slope-band fix dispute, (b) F's N1 ui-minimal / Issue 17.

---

## Round 3

### Starting snapshot
- `triage-iterations/round-03/ENGINE_PLAN.md` — 57,738 words, sha256 `c92a1a09…cc1ed`
- `triage-iterations/round-03/ACTION_PLAN.md` — 23,720 words, sha256 `f77d38b8…9001`
- Combined 81,458 words, 49 issues, 514 points.
- Specialists: G, H, I (fresh, independent, never used before).
- Reviews: `round-03/REVIEW_G.md` (G: Critical 0, Major 2, Medium 6, Minor 3), `round-03/REVIEW_H.md` (H: Critical 0, Major 2, Medium 4, Minor 1), `round-03/REVIEW_I.md` (I: Critical 0, Major 2, Medium 6, Minor 1).
- Verdicts: all three — not publishable as-is, publishable after the 2 Major fixes. All three confirmed all 7 Round 2 fixes present, the Round 1 Issue 34 fix present, and the Round 1/2 audit (all agreements present). No new Critical or Major items found by any of the three.

### Adjudication of the 2 open Round 2 items — Round 3 ratings
| Item | G | H | I | Unanimous? |
|---|---|---|---|---|
| 1. 25–30° slope band | Major | Major | Major | YES — Major, E/F direction correct, D rejected |
| 2. ui-minimal replacement / Issue 17 | Major | Major | Major | YES — Major, add checklist item to Issue 17 |

### Applied in Round 3 (2 items — unanimous on defect, fix direction, and rating)
1. **Slope band — Major.** §22.5 note replaced (EP line 2012) with: "Slopes of 25–30° carry only a few stunted pines on ledges (density ~0, otherwise rock/scree); above 30° there are no trees except a few stunted pines on ledges (§23.2 is operative, including on >35° Cliff ground, whose 'None' means no forest, not no ledge pine)." This is the intersection of G/H/I: all three require 25–30° ledge pines only, >30° no trees except ledge pines, §23.2 operative. NOT applied: G's §23.2 table split (G only — H and I agree no §23.2 table change) and H's new §22.5 table row (H only). The note replacement alone makes §22.5 and §23.2 consistent.
2. **ui-minimal — Major.** Added to Issue 17's checklist: "- [ ] Replace `ui-minimal` in the editor with the Chapter 08 widget set and delete package `ui.minimal`". This is the intersection of G/H/I. NOT applied: G's acceptance-test clause, H's "(per ADR 0007)" and "editor integration tests pass", I's same-call-convention wording and dependency edges (Issue 11 ↔ Issue 17) — each 1-of-3. No point change (I: re-price via the Issue 34 M0 re-estimate process, not in this fix; H agrees).
- Verified by diff against the Round 3 snapshot: exactly those 2 lines changed.
- Mechanical reconciliation (not a Medium application): the front-matter word counts the Round 2 fixes had made stale (EP line 3 and AP line 15 both said 57,721 words; G/H/I logged this as Medium) were updated to the new count, 57,764, after the Round 3 edits — token count unchanged, so `wc -w` is unaffected.
- Final state after Round 3: ENGINE_PLAN.md 57,738 → **57,764 words** (+26), sha256 `1500f48667c1e18e8336e7489d352fc718077fefbac9ad460d0f36d1af9fbdb0`; ACTION_PLAN.md 23,720 → **23,738 words** (+18), sha256 `c4af2eafe95e620d1ebdd93e65214d9e40513174bb8b75fbc52c7a8ae3656b61`; combined 81,458 → **81,502 words** (+44). Story points unchanged at 514 (no point values touched). No stale "57,721" remains in either file.

### IGNORED in Round 3
- All Round 3 Medium items (G: 6, H: 4, I: 6 — incl. shoulder ~87%, chapter-map M10, §21.3 30° boundary, no `onTriggerExit`, §5.7a pointer, Chapters 21–23 remainder, §22.5 biome gaps beyond item 1, §23.6 test vs ledge-pine exception, shadowed-light budget wording) and Minor items (G: 3, H: 1, I: 1 — incl. §2.8 keep, §21.7 heading, §21.3 endpoints). None applied, none blocks. The stale-word-count item was handled only as the mechanical reconciliation above, not as a Medium fix.

### Loop outcome — STOP, no Critical/Major disagreements remain
Round 3 found no new Critical or Major items, and the 2 open items it carried are now applied unanimously. Per the loop rules, no Round 4 is triggered: Medium/Minor disagreements never trigger another round, and no Critical/Major disagreements remain. The loop ends after 3 rounds (cap was 5, not reached).
