---
name: test-triage
description: Triage of vertx-web path tests and docs is in TESTS.md; key findings and how the probes were run
metadata:
  type: project
---
~/vertx-router/TESTS.md (written 2026-12-09) is the triage of vertx-web's path tests (RouterTest 257 tests, SubRouterTest 53, RouterExtendedParamTest 2, read from the branch with the pending security work) and of the routing docs. 87 RouterTest tests concern path matching, 20 are regex routes (postponed), the rest is vertx-web-level. Next step after it: turn the "Engine cases" tables into the conformance suite.

Findings that change earlier assumptions (details in TESTS.md):
- Prefix `*` is character-based, not segment-aligned: `/foo*` matches `/foobar/x` (rest `bar/x`); mount points rely on it (`/subpath*`, `/v/:version*`). The rest can start inside the last segment.
- `/foo/*` also matches `/foo` (rest reported as `/`), but `/foo/:id/*` does not match `/foo/1`.
- Adjacent params are tested behavior (`/blah/:a:foo`), so the model cannot reject them. Typed params have 9 tests.
- Routes without a path match everything and sit in route order: decided, vertx-web merges them; no match-anything pattern in the engine (see [[design-decisions]]).
- Regex leak, corrected: my earlier example `/a?/:id` matching `/1` was WRONG. Verified: `/ab?/:id` matches `/a/1`; `/a|b/:id` matches `/a`; `/a[bc]/:id` matches `/ab/1`; `/a/*/:id` matches `/a/1`.
- Docs contradict behavior in three places (exact path with trailing slash, `/some/path/*` vs `/some/path`, the `:from-:to` comment about extended names).

**How behaviors were probed:** a throwaway Maven project depending on io.vertx:vertx-web:5.3.0-SNAPSHOT (published master jar, without the security work), starting an HTTP server per case on its own port and reading status+body in one composed future. Two pitfalls hit: reusing one port across servers and calling `resp.body()` after `await()` both gave random empty results. The harness lived in the session scratchpad and is not kept; it must not be added to the main module (vertx-web dependency). See [[vertx-web-oracle]].

**History of the `/foo/*` vs `/foo` behavior (investigated 2026-12-09, at the user's request, "it could be a bug"):** 2019 #1428 made a prefix route require the full route path (`/api/*` stopped matching `/api`); 2021 commit 68d4b9b54 "Relax the match rule /*" deliberately made `/some/path/*` match `/some/path` again for client-library compatibility (testQuarkusStar), only in the non-param code path; ee5ed496d set `*` to `/` there; 2023 issue #2395 reported that param patterns lack it, answered "rules are not as expected" with a doc change saying the slash is never optional (true only for param patterns); PR #2396 with tests still open. Correction to my triage: the relaxed rule WAS tested (testQuarkusStar, inside a sub-router), I had called it untested. Decided: relaxed rule for all prefix patterns, vertx-web changed on the branch, see [[design-decisions]].
