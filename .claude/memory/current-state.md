---
name: current-state
description: Start here. Where the work stands on 2026-12-13, which repositories and branches hold it, what is paused and what comes next
metadata:
  type: project
---

Read this first, then `GOALS.md` and `TESTS.md` at the root of the repository. The other memories are the detail. [[vertx-web-oracle]] and [[design-decisions]] were appended to in time order: where an older paragraph disagrees with a later one or with this file, the later one wins (for example `RoutePath`/`RoutePathMatch` in vertx-web were created and later removed).

**What exists**

- `vertx-router` (this repository, branch `master`): the path matcher. `PathMatcher.builder().add(PathPattern)…build()`, `Iterator<PathMatch> match(String)`; pattern model in `io.vertx.router.pattern`; `VertxWebSyntax.parse`; ordered segment trie; `SegmentMatcher` is linear in the segment length since 2026-12-12. 61 tests. History is folded into a few commits by subject ([[git-history]]).
- vertx-web, three local branches (they are NOT in this repository and were never pushed by the agent; the user pulls them from the container):
  - `vertx-router`: on vertx-web master. Ten commits independent of vertx-router (tests, final slash, cleanups moving code to the routing context), then "Encapsulate how a router finds the routes of a request" (`impl/routing/Routing`, `Cursor.next/matched/apply`, `SequentialRouting`, factory function on `RouterImpl`), then "Route with the path matcher of vertx-router" (`MatcherRouting`, system property `io.vertx.web.router.path-matcher`). 2,112 tests pass with both routings.
  - `vertx-router-comparison`: `PathMatcherComparisonTest`, on an OLDER history of the branch above; needs rebuilding.
  - `vertx-router-benchmark`: JMH `PathMatchingBenchmark` on top of `vertx-router`.
- vertx-web also has the user's pending security branches (`sec/…`), among them the linear regex mode ([[linear-regex-router]], [[security-private]]).

**What the user values (2026-12-13):** vertx-router itself, and beside it "the abstraction that was created over the router impl in vertx-web": the `Routing`/`Cursor` contract and the cleanup commits before it. Both matter; the user did not rank the abstraction above the matcher (I first read it that way and was corrected). When redoing the integration, keep the abstraction and the cleanups independent of vertx-router and fit to go to vertx-web master on their own, with the vertx-router routing as one implementation behind it.

**Paused, waiting for the user**

1. The linear mode must be merged into vertx-web master first (user, 2026-12-12). Then redo the vertx-web integration on the new master, align vertx-router with the linear mode (integer/number limits, rejected paths), and benchmark against it.
2. No optimization work: the user will consult a performance expert. Candidates recorded in [[design-decisions]].
3. Not started: security section of `GOALS.md`, whole-path regex patterns.

**If the container was recreated**

The user backed up the three vertx-web branches on 2026-12-13 and said a new agent will get all of them: `vertx-router` at `a8b2781a1`, `vertx-router-benchmark` at `c4bd0fb9a`, `vertx-router-comparison` at `503890eb5`. Check that ~/vertx-web has them at those commits; if one is missing or differs, ask the user before redoing anything. To run vertx-web's tests against the matcher, install it first: `mvn -q install -DskipTests` here. How to run things: [[vertx-web-oracle]] (suite, comparison test, benchmark) and [[test-triage]].

**How the user works** ([[prototyping-stage]], [[simplifications-welcome]], [[testing-style]]): short decisions one at a time; explain before large changes; fold changes into existing commits; local commits only, never push.
