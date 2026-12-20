---
name: next-generation-router
description: The routing framework built in vertx-web is meant to move to vertx-router, to be reused for a next-generation router and used by vertx-web during the transition
metadata:
  type: project
---

The user wants to move part of vertx-web's `impl/routing` package into the vertx-router project, so that it can be reused to build a new router "for the next generation" while vertx-web uses it "for the transition" (said on 2026-12-18).

**Why:** the routing framework (resolvers, match iterators, the merge in route order, the trie resolver) is not specific to the current vertx-web and is the base the user wants for the next router.

**How to apply:** design choices in the routing packages should reduce coupling to vertx-web types. The user agreed it "needs more decoupling like the route state": `RouteState`, `RouteImpl` and `MatchingEngine` must not appear in what moves. vertx-router cannot depend on vertx-web. My earlier advice was to move only capabilities (regex patterns, match-anything patterns) and not the framework; the user's goal overrides that. Decouple in place in vertx-web first, with the test suite as guard, then move. See [[current-state]].

User, 2026-12-19: "I am not sure whether raw path matching is something I'd like to keep in the next router". This is why they want normalization (raw vs normalized path) out of the routing contracts: it should be something Vert.x Web adds on top for the transition, not something the reusable framework knows. Not decided yet whether the experiment that does this (see [[current-state]]) is kept.

User, 2026-12-19, confirmed: routing on the raw path (`useNormalizedPath(false)`) is "very narrow". Evidence found in vertx-web: one production use (the SockJS welcome route `/` in `SockJSImpl`, probably so that `//` gets a 404 as the SockJS protocol tests require; history does not say) and two tests. So every SockJS sub router mixes one raw route with normalized ones.

Vocabulary for the code to export (user, 2026-12-19): no notion of "sub router" there, only of a mount point; "mounted router" is fine ("we can accept that a router only handles a part of the path"). `assertMounted` and the `...MountedRouter` test names are kept. "Sub router" stays vertx-web vocabulary.

User, 2026-12-19: the sub router concern is moved to vertx-web entirely, "we don't need to manage it in vertx-router for the moment". The exported code only gets the path to match (`RoutingRequest.path()`); vertx-web passes what follows the mount point and handles routes on `/` and `/*` itself (`MountPointPathEngine`, `MountedRoutingRequest`).
User, same day: "perhaps we will import/copy that rule again but it's preferable for now to do without". If needed later: the trie-side version of the rule is the deleted `MountPointMatcher` (plus the skip in `Trie`), last present in `~/vertx-web` commit `66de857b5`; the vertx-web version is `LiteralPathMatcher` + `MountPointPathEngine`, and its cases are in `WebRoutingTest`.

User, 2026-12-20, on the move of `io.vertx.router.routing` to this project: "we might move these classes in another package but not export it" — i.e. the internal classes (`MatcherRouting`, `MatchResolver`, `MatchIterator`, `SequentialMatchResolver`, `RegexPathMatcher`, `TrieResolver`, the bridge to the library's `PathMatcher`/`PathMatch`) could go to a package that `module-info` does not export; they would then be public classes hidden by the module. Not decided ("might"); ask when doing the move.

User, 2026-12-20, on moving `io.vertx.router.routing` here: "I don't want to keep a trace of this in vertx-web so once the code is moved we will squash the vertx-web history to make like it was developed in vertx-router". So: no milestone commit in vertx-web for the staged package; after the move, the vertx-web branch history is to be squashed (rewrite of local commits: do it only when the user asks, and confirm the target shape first).

User, 2026-12-20: the commits of vertx-router must read as if the routing package was developed here; no mention that it was written in vertx-web and moved ("we only did it in vertx-web for convenience for me (because it was a single IDE project)"). Applies to commit messages and documents such as `GOALS.md`; Vert.x Web may be named as a user of the package. My interpretation: the project memory files still record where things were done, since they are working notes; ask before changing that.
