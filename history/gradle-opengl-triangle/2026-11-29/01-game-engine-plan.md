# History — Gradle-opengl-triangle — 2026-11-29 — Conversation 01: game engine plan

Repo: tynutsu/Gradle-opengl-triangle. User: Tinu (tynutsu). Timezone: Europe/London.
Purpose of this file: after every conversation, save the decisions, open steps and
key exchanges here, per repo, so a later session can load it and see what was
done and what is still pending, against the plan.

## Where things stood in the morning (from earlier work, 2026-11-28/29)

- Andrei football: weekly Saturdays 10:00–10:45, Trinity High School, Renfrew,
  from 5 Dec 2026. Podiatrist: Mon 21 Dec 2026, 15:30–16:30, Pollok Health Centre.
  Premier Sports Cup Final Hibernian v Rangers: Sun 13 Dec 2026, 15:00–17:00,
  Hampden Park. Kairat Almaty vs Universitatea Craiova: Thu 10 Dec 2026,
  15:30–17:30, TV believed Prima Sport 1 (Digi Sport 1 unconfirmed) — re-verify
  nearer 10 Dec.
- Upgrade to Java 21, Gradle 9.9.3, LWJGL 3.4.1 is on main; GL golden-image test
  (3 aspect ratios) is green — user confirmed "All green" ~11:10.
- PR #2 merged by user 10:54. Main is the default branch.
- Test organisation for CI (unit / integration / smoke / visual split) — requested,
  NOT yet implemented.

## Game engine plan — started 2026-11-29 ~11:12

User goal: turn the project into a full game engine, step by step, like Unreal,
with levels, audio, video settings, input calibration, and publishing to
Google Play, Apple App Store and Windows.

Requirements (all must be in the plan):
- Minimum 100 A4 pages, very detailed (~45,000–55,000 words).
- End product like Unreal Engine 5 when it runs; minimum match UE5 in
  performance, visualisation and strengths, long-term aim to BE BETTER than UE5.
- Built-in 3D modelling engine, SketchUp-like controls (push/pull, inference,
  orbit-pan-zoom, groups/components, measurements), beginner can build a
  house/room in minutes.
- Textures on models, packaged into the shipped game (Windows/Android/iOS).
- Physics engine and particle engine, current with today's tech.
- Weather + daylight engine, realistic: sun position from real time/date/lat-long
  (06:00 sunrise correct position/light/shadows; 23:00 night, stars, moon).
- Terrain generator from real-world maps; vegetation/tree generator logical by
  map position (mountains = conifers/alpine, plains = smaller trees/grasses).
- Camera modes: first-person AND isometric (plus third-person / top-down as
  switchable modes); solid engine foundation first.
- Example game invented by the draft plan (not by the user): "Lantern Hall"
  (Sala Lanternei) — walk a hall, collect 3 lanterns, avoid a patrolling shadow,
  open a door, reach the exit. User asked where it came from; it came from the
  draft, as a linking example.
- Delivery: NO long summary in chat; short summary OK. Push BOTH files on one
  branch `docs/game-engine-plan` and open a PR to main, for the user to review.
  Plan file: `docs/ENGINE_PLAN.md`; review in a separate file:
  `docs/ENGINE_PLAN_REVIEW.md`.
- Plan must be grounded, not hallucinated: each chapter marks what is verified
  (repo state), what is a design decision, and what is an assumption to verify.
  Reviewer must hunt for invented APIs/libraries and unrealistic claims.
  Honest limits: Java/LWJGL does not natively target iOS; UE5 parity is not
  achievable by one Java developer — separate realistic / multi-year / not
  achievable per feature.

Progress during the day:
- ~11:20: 7 draft chapters, 16,408 words (~1/3).
- ~11:22: 13 chapters, 28,408 words.
- ~11:28: 25 chapters, 49,049 words.
- ~11:31: 26 chapters, 55,996 words.
- ~11:35: 27 chapters, 62,178 words.
- Drafts live in `~/workspace/upgrade/engine-plan/draft/` (00-overview.md …
  24-appendix.md plus later chapters). Coordinator subagent
  30664839-3ece-4b06-8f93-23c37ce25e0f still running at last check; final
  ENGINE_PLAN.md + REVIEW.md not yet assembled.
- User asked "Cam cât la sută știi?" — assistant answered honestly: no exact %
  visible, estimated ~1/3 at that point from the draft files present.

## Action plan + GitHub Projects / Issues — decided 2026-11-29

- After the game design plan, create a well-structured action plan:
  third file `docs/ACTION_PLAN.md`, one task per chapter/sub-phase, each
  1:1 mappable to a GitHub Issue.
- GitHub App cannot do Projects (no project tools; app permissions only repo,
  code, issues, PRs — no Workflows, no Projects, cannot create repos).
- Solution chosen by user: Personal Access Token with broad entitlements +
  GitHub CLI / GitHub API. Token created by user, 90 days, expires Sat 27 Feb 2027.
  Scopes: repo (full), workflow, project (full control) + read project.
  No packages, no admin, no Copilot, no SSH signing key needed.
  With the PAT, workflow files (.github/workflows/*) CAN be updated — the
  403 problem from the App disappears because the PAT acts as the user.
- Token stored in Secure Vault as custom.github. Verified by API call
  GET https://api.github.com/user → login `tynutsu`, id 5890846, name Tinu.
  Helper: `~/workspace/custom-connectors/custom.github/bin/check_login.py`.
  NEVER put the token value in chat, memory or files.
- Issues format (user: "facem totul ca la carte"): standard template for every
  issue — context/goal, scope, task checklist, acceptance criteria, definition
  of done, dependencies, labels, test/verification steps — with Fibonacci
  story points (1, 2, 3, 5, 8, 13, 21; split anything larger than 21).
- After the plan: create the GitHub Project + all issues from ACTION_PLAN.md,
  with the standard format and story points, in the Project board.

## Conversation history — decided 2026-11-29

- After every conversation, save the whole conversation in text in a history
  folder per repo, so it can be loaded into context later to check which steps
  from the plan were / were not done.
- This folder is it: `~/workspace/history/gradle-opengl-triangle/`,
  one file per day (`YYYY-MM-DD.md`). This file is the first one.

## Still open / next steps

1. Wait for coordinator to finish: final ENGINE_PLAN.md + ENGINE_PLAN_REVIEW.md
   + ACTION_PLAN.md (with Fibonacci points + standard issue template).
2. Verify word count (~45,000–55,000 words, 100+ A4 pages) and that the review
   file exists with all reviewer comments.
3. Push all three files to branch `docs/game-engine-plan`, open PR to main —
   user approval before the push, per his rule. Tell him when ready, short
   summary in chat + direct PR link, no long SHA read-out.
4. Create the GitHub Project + issues from ACTION_PLAN.md using the PAT
   (custom.github connector), standard format, Fibonacci points.
5. Re-verify Craiova TV channel (Prima Sport 1 / Digi Sport 1) nearer 10 Dec 2026.
6. Test organisation for CI (unit/integration/smoke/visual split) — still pending.
7. Avatar: feminine candidate avatar-1795945541319469922-0 awaiting an explicit
   user pick; never retry the denied baby avatar request.
