# vertx-router: goals, non-goals, constraints (working draft)

Status: prototyping. The aim is to define the global shape; details are refined later.
Items marked **OPEN** are undecided and do not block the prototype: where undecided, the
prototype provisionally follows current vertx-web behavior.

## Summary

A from-scratch path matcher that can fully replace vertx-web's path routing. It matches a path
string against registered patterns and lets the caller pull candidates one at a time. It knows
nothing about HTTP.

## Goals

- **Path matching only.** Input is a string. Output is an ordered, lazily produced sequence of
  candidates (pattern index, params, rest). A pattern is identified by its index, incremented by
  one for each pattern added to the builder; the caller keeps its own handles.
- **Pull design.** `match(path)` returns an `Iterator` of immutable `PathMatch`, in index order; the
  next match is computed when it is asked. The host (vertx-web)
  applies all further conditions: method, consumes/produces, virtual host, enabled/disabled,
  failure chains, and mounting.
- **Immutable and thread-safe.** Built once from a builder. Runtime changes are the adapter's job:
  it rebuilds and swaps the matcher. Enable/disable is host-side filtering.
- **Segment-based trie, for hierarchy only.** One trie level per path segment. Matching a single
  segment is done by a segment matcher on the edge (literal, param, composite, explicit regex,
  rest), not by the trie. Patterns share nodes when the order of the patterns allows it (see
  ordering below), so the lookup cost depends on the path for patterns declared grouped by
  prefix, and degrades towards trying patterns one by one for alternating declarations.
- **Ordering from the builder.** Registration order is the priority. The engine has no `order`
  property. The adapter sorts by (order, registration) before building. The trie is
  built to keep that order: the items of a node are ordered and a new pattern only shares the
  last item of a node, so one walk of the trie meets the patterns in index order.
- **Allocation-light (phase 2).** Segments are index ranges into the input; params and rest are
  offsets and are materialized lazily. Not a requirement on the first implementation.
- **Exact vertx-web behavior.** Used through the vertx-web syntax, the engine must work exactly
  like vertx-web path matching, verified against vertx-web as an oracle.
- **Behavior described in the model.** Matching behaviors that vertx-web gets implicitly (e.g. a
  param being greedy within its segment) are explicit attributes of the pattern objects, not
  hard-wired in the engine. The vertx-web parser sets the values that reproduce vertx-web.
- **No regex unless a regex is specified.** Ordinary patterns never go through `java.util.regex`.
- **Structured patterns, no coupled syntax.** The matcher takes pattern objects: a pattern is an
  ordered list of segments, and a segment is an ordered list of parts to match (literal text,
  param, ...). `users` is `[literal]`, `:id` is `[param]`, `:from-:to` is
  `[param, literal, param]`; there is no separate "mixed segment" kind. Parts are literals and
  params only.
- **Part hierarchy.** A part is either a literal or a param. `Param` is abstract and carries what
  all params share: the name and the `greedy` boolean. Each kind of param is a subclass that
  defines which text it accepts: any text (vertx-web `:id`), integer (`:id::integer`), number,
  boolean, uuid. A param is always exactly one kind; there is no optional constraint.
- **The pattern model is configuration only.** It is the input of the engine: plain data with no
  matching logic (no `accepts` method or similar). What an integer or a uuid looks like, and how
  candidates are tried, is engine logic. The set of part and param kinds is sealed (package-private
  constructors, Java 11 has no sealed classes), since the engine must handle each kind; a new
  kind is a new class plus its handling in the engine. A later explicit-regex param would be
  one more kind. Class names are working names.
- **Greediness on each param.** A param part says whether it is greedy (takes as much of its
  segment as it can) or not (takes as little as it can); either way it takes at least one
  character and never crosses a `/`. It is carried at the finest granularity, the param, so a
  segment can mix both. The vertx-web parser sets every param to greedy. Both directions are
  implemented and tested from the start, including mixed segments.
- **How a pattern ends.** An enum on the pattern, with three values (working names). Being a
  single attribute of the pattern, it needs no validation and has no meaningless combination.
  - `EXACT`: the path must end where the pattern ends. vertx-web `/foo/`, which is `[foo]` `[]`
    (`[]` is an empty segment, standing for the required trailing slash).
  - `OPTIONAL_SLASH`: one extra trailing slash is tolerated. vertx-web `/foo`, which is `[foo]`
    and matches `/foo` and `/foo/`.
  - `ANY`: after the parts of the last segment, everything that remains matches, slashes
    included, possibly nothing. vertx-web's trailing `*`: `/foo*` is `[foo]`, `/foo/*` is
    `[foo]` `[]`, `/v/:version*` is `[v]` `[version]`. When the last segment is empty, it may be
    absent from the input (`/foo/*` matches `/foo`). The engine reports the remainder as a
    position; "absent" and "empty" are distinct results.

  Empty segments are ordinary segments; a param never matches one. A `*` elsewhere in a
  vertx-web path is not a wildcard.

## Non-goals

- HTTP types, headers, methods, hosts, content negotiation, status resolution (404/405/406/415).
- Handler chaining, `RoutingContext`, failure handling, sub-router dispatch. These stay in the
  vertx-web layer.
- Sub-routers and mounting. vertx-web handles them entirely; the engine only exposes the rest
  of the path for a prefix match.
- A router with HTTP concepts (methods, headers, content negotiation, handlers). One may be
  developed later on top of the engine, which is where asynchronous code and tests would appear,
  but it is not the goal here.
- Routes without a path. A vertx-web route created without a path matches every request; that is
  intrinsic to the vertx-web router, so vertx-web keeps those routes and interleaves them with
  the engine's candidates by route order. The engine has no "matches anything" pattern.
- Runtime mutation of a built matcher.
- Source compatibility with the vertx-web API in the core.
- A public, user-facing API. The engine is consumed by a system (vertx-web), never used
  directly: no API stability, ergonomics or encapsulation goals. The API may change freely.
  The behavioral contract (candidates, order, params, rest) is what matters, and the
  conformance suite defines it.

## Constraints

- Vert.x 5.3 (master) and JDK 11 (Java 11 language level).
- Depends only on `vertx-core`.
- A single Maven module for now, for simplicity (engine, model, vertx-web syntax parser, tests).
- The vertx-web integration (plugging the engine into vertx-web) is not an item yet; it is rolled
  out after the engine exists.
- **vertx-web quirks must not distort the engine.** Behavior needed only for vertx-web parity is
  expressed in the pattern model or handled in vertx-web, never as a special case in the engine.
  If that is not possible for a given quirk, vertx-web keeps its existing code for it.
- Terminology: "path matcher" in the core, not "router". Working name `PathMatcher`
  (rename later if wanted). The pull side is an
  `Iterator<PathMatch>`.

## Implementation phases

1. **Interpreter.** Walks the trie as plain objects. Focus on correctness and parity; no
   premature optimization.
2. **Array encoding.** The trie flattened into arrays for speed, with identical behavior.

The same conformance suite runs against both; the interpreter serves as an oracle for the
array version.

## Design notes

- Trie edges: literal segment, param (`:id`), terminal wildcard (`*`, exposes rest), explicit
  regex segment (only if specified).
- Backtracking across literal/param/wildcard edges is bounded by pattern shapes.
- Segments are split before decoding. Params are decoded when materialized.
- `rest` is an offset into the same string that was matched, never recomputed from a
  transformed string.

## Route matcher

The package `io.vertx.router.matcher` is what a router is built on: it finds, for the path of a
request, the routes of a router whose path matches, in the order of the routes. It has no HTTP
concept, no handler and no sub-router, see the non-goals. Vert.x Web uses it for its path routing,
and the next router can be built on it.

- `RouteMatcherBuilder<R>` builds a `RouteMatcher<R>`: the routes are added in order, each as a route
  without a path, with a path (matched together with the others by the path matcher), with a
  regex, or with its own `PathMatcher`. `R` is what a route is for who builds the routing.
- `RouteMatcher.matches(MatchRequest)` gives the `RouteMatch`es of a path. A match gives back the
  route and writes the path params (`PathParam`) and the rest of the path to a `MatchResponse`.
- The tests (`RouteMatcherTest`, `RouteMatcherBuilderExamplesTest`) only use these types. They are
  published as a test jar: Vert.x Web runs `RouteMatcherTest` with each of its matching engines.

## Input string

- vertx-web normalizes the request path, then gives it to the engine; it decodes params after
  the match. The engine never normalizes or decodes and makes no assumption that its input is
  normalized.
- Routes with `useNormalizedPath(false)` are matched on the raw path. Provisional plan: for the
  prototype vertx-web falls back to its existing matching for them (simplest: per router, if any
  route has the flag off). Later they can be emulated with a second matcher fed the raw path,
  merged by route order, once raw-path cases are covered by the conformance suite.
  Constraint: emulation must not distort the engine. No raw-path mode, flag or special case in
  the engine; it lives entirely in vertx-web. If the engine's general behavior on arbitrary
  strings does not reproduce vertx-web on raw paths, the fallback stays.

## Regex-inferred semantics to carry in the model

vertx-web compiles param paths to a regex, so its behavior is what that regex does. The model
must express the same semantics explicitly:

- a param matches at least one character and never crosses `/` (`[^/]+`);
- params are greedy with backtracking: earlier params take as much as possible and give back
  only as needed for the rest of the segment to match;
  This is the result, not the method: a segment is matched in a time proportional to its length
  (a table over parts and positions, filled from the last part), never by trying the ways to
  split it;
- exact paths not ending in `/` accept an optional trailing slash (`/?`);
- a trailing `*` captures a rest that may be empty and spans slashes (`(?<rest>.*)`);
- typed params constrain the param content (`-?\d+`, ...);
- the whole path must be consumed (full match).

This is a leak of vertx-web's regex implementation, but a structured one: each behavior is a
named attribute in the model, visible and testable. Whether each is kept is decided later.

Known parity question: vertx-web escapes only `( ) $ + .`, so in a path with a param other
regex characters (`?`, `[`, `|`, `{`, `\`, a non-final `*`) keep their regex meaning. Reproduce,
treat as literals, or reject in the parser: to decide at refinement.

## Testing

- Tests are plain JUnit 5 (Jupiter) tests: the engine is synchronous and the project has no
  asynchronous tests for now.
- vertx-web (`~/vertx-web`, 5.3.0-SNAPSHOT) is the oracle and may be modified (separate branches,
  stated purpose, behavior changes need sign-off).
- Port the path-matching intent of vertx-web's routing tests (`RouterTest`, `SubRouterTest`,
  `VirtualHostTest`, `RouterValidationTest`, `UtilsTest`) into a table-driven conformance suite:
  patterns in order + input -> expected candidates, params, rest. Keep the source test name and
  licence headers for traceability.
- Adapter-level behavior (method, consumes/produces, vhost, failure chains) becomes the
  acceptance suite for the future adapter.
- A separate differential module may depend on vertx-web; the matcher artifact never does.
- Add cases vertx-web lacks: cross-branch ordering, backtracking, malformed input, bounds.
- Non-greedy and mixed params have no vertx-web equivalent. Their tests use Java regexes as a
  reference (`[^/]+` greedy, `[^/]+?` reluctant): build the equivalent regex for a list of parts
  and check that the engine captures the same values. Regexes are used by the tests only, never
  by the engine.

## Security

Stub. A security section is required. Input will come from recent vertx-web path-handling
security work that is not yet public; details are deliberately not recorded here.
Division of responsibility (settled): the consuming system runs its own checks on the request
path (e.g. empty path, missing leading `/`) and may reject the request before the engine is
called. The engine has no notion of an invalid path: it never rejects or throws on input, it
returns the candidates that match, possibly none. The engine does not decode, splits segments on a literal `/`
only, and returns positions in the string it was given. Parity is measured against vertx-web
including its pending security work, not plain master.

Generic topics to cover: complexity bounds (explicit regex segments), input size limits,
normalization contract and who owns it, decoding rules, shadowing by ordering, fail-closed
behavior on malformed input, build-time validation, fuzzing and differential testing.

## Open questions (to refine later)

See `TESTS.md` for the triage of vertx-web's path tests and the findings behind several of
these.

1. Whole-path regex (`pathRegex`): **postponed**. Drop, or non-indexed side list merged by
   registration index. Until decided, do not assume every pattern is segment-based.
2. Regex characters left unescaped by vertx-web in param paths: reproduce, literal, or reject.
3. Which inherited regex semantics are kept.
4. When to run the vertx-web routing tests as a baseline.

Closed: naming (working names, internal API); mixed segments (a segment is a list of parts);
module layout (single module); normalization (done by vertx-web before the engine);
sub-routers (vertx-web); routes without a path (vertx-web); missing final slash before `*`
(optional for every prefix pattern, vertx-web aligned on the `vertx-router` branch); the rest
and the
trailing slash (the enum saying how a pattern ends).
