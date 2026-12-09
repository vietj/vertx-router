# Triage of vertx-web path tests (working document)

What vertx-web's tests and documentation say about path matching, sorted into what the engine
must reproduce and what stays in vertx-web.

## Sources

- vertx-web at 5.3.0-SNAPSHOT, read from the branch carrying the pending security work (the new
  baseline). It differs from master only by that work, as far as routing is concerned.
- Tests: `RouterTest` (257 tests), `SubRouterTest` (53), `it/RouterExtendedParamTest` (2), and
  the smaller routing tests (`VirtualHostTest`, `RouterValidationTest`, `UtilsTest`,
  `RoutingContextNullCurrentRouteTest`, `impl/RoutingContextImplTest`).
- Documentation: `index.adoc` (routing sections) and the examples it includes from
  `WebExamples.java`.
- Probes: behaviors marked **probed** below were not found in any test. They were observed by
  running requests against the published vertx-web 5.3.0-SNAPSHOT jar (master, without the
  security work) with a throwaway harness, twice, with identical results.

Most probed behaviors are now covered by tests added to vertx-web, see "Tests added to
vertx-web" below.

Not examined: handler tests (static, template, SockJS, ...) and the other vertx-web modules
(OpenAPI router, validation, proxy). They use routes but test their own features.

## Summary

| Group | RouterTest tests | For the engine? |
|---|---|---|
| Exact paths | 20 | yes |
| Prefix paths (`*`) | 15 | yes |
| Path parameters, including typed | 29 | yes |
| Pattern validation | 5 | yes (parser / model) |
| Several routes matching one path | 5 | yes (order of candidates) |
| Routes without a path | 12 | no, vertx-web (see finding 6) |
| Route matched on the raw path | 1 | vertx-web for now |
| Regex routes | 20 | postponed |
| Pending security work | 4 | no, vertx-web |
| Everything else | 146 | no, vertx-web |

`RouterExtendedParamTest` (2 tests) belongs with path parameters. `SubRouterTest` is entirely
vertx-web-level (mounting), but its mount patterns constrain the engine (see finding 1).

## Engine cases

Notation: `pattern` + input path -> result. "no" means no match. Inputs are shown as the request
sent them; vertx-web normalizes before matching (`//` collapsed, dot segments resolved,
escapes of unreserved characters decoded) and decodes parameter values after.

### Exact paths

Rule: the whole path must match. A pattern without a trailing slash also accepts one trailing
slash; a pattern with a trailing slash requires it.

| Pattern | Matches | Does not match | Source |
|---|---|---|---|
| `/foo` | `/foo`, `/foo/`, `/foo//`, `//foo/////` | | testSlashPaths2, testRouteNormalized1 |
| `/foo/` | `/foo/`, `/foo//`, `//foo//` | `/foo` | testSlashPaths, testRouteNormalized2 |
| `/` | `/`, `//`, `///` | | testRouteNormalized3, testIssue170b |
| `/blah` | `/blah` | `/blahwibble`, `/blah/wibble`, `/blah/wibble/floob`, `/bla`, `/` | testRoutePathOnly, testRoutePathAndMethod, builder variants |
| `/foo/bar/` | `/foo/bar/` | `/foo/bar`, `/foo/bar/baz`, `/foo/b`, `/f` | testRouteMatching |
| `/somepath/` | `/somepath/` | `/somepath`, `/somepath/whatever`, `/otherpath/whatever` | test{Get,Post,Put,Delete,Options,Head}WithPathExact |
| `/swagger` | `/swagger`, `/swagger/` | `/swagger/whatever` | testGetWithPathBeginShouldNotMatchPrefix |

Probed: matching is case-sensitive (`/a` does not match `/A`).

### Prefix paths

Rule: a trailing `*` matches any remainder, exposed as the `*` parameter. The prefix is compared
as characters, not as segments.

| Pattern | Input | Result | Source |
|---|---|---|---|
| `/*` | `/` | match | testSimpleRoute2 |
| `/blah*` | `/blah`, `/blahwibble`, `/blah/wibble`, `/blah/wibble/floob` | match | testRoutePathOnlyBegin and variants |
| `/blah*` | `/bla`, `/` | no | same |
| `/some/path/*` | `/some/path/`, `/some/path/wibble` | match | testRoutePathWithTrailingSlashOnlyBegin |
| `/some/path/*` | `/some/pathwibble` | no | same |
| `/somepath/*` | `/somepath/whatever` | match | test{Get,...}WithPathBegin |
| `/swagger-ui/*` | `/swagger-ui/`, `/swagger-ui/whatever` | match | testGetWithPathBeginShouldNotMatchPrefix |
| `/p*` | `/p` | `*` = `` (empty) | testRouteRestParam |
| `/p*` | `/pa` | `*` = `a` | same |
| `/p*` | `/q` | no | same |

Probed:

| Pattern | Input | Result |
|---|---|---|
| `/some/path/*` | `/some/path` | match, `*` = `/` |
| `/some/path/*` | `/some/path/` | `*` = `` |
| `/some/path/*` | `/some/path/x` | `*` = `x` |
| `/foo*` | `/foobar/x` | `*` = `bar/x` |
| `/foo*` | `/foo/` | `*` = `/` |
| `/*` | `/abc/def` | `*` = `abc/def` |
| `/c/*` | `/c/a%20b/c` | `*` = `a b/c` (decoded) |
| `/c/*` | `/c/../c/x` | `*` = `x` |

### Path parameters

Rule: `:name` matches one or more characters other than `/`. A pattern without a trailing slash
also accepts one trailing slash. Values are percent-decoded after the match.

| Pattern | Input | Result | Source |
|---|---|---|---|
| `/:abc` | `/tim`, `/tim/` | abc=tim | testPattern1 (+WithMethod, WithBuilder) |
| `/:abc` | `/tim/wibble`, `/tim/wibble/blibble` | no | same |
| `/blah/:abc` | `/blah/tim` | abc=tim | testPattern2 |
| `/blah/:abc/blah` | `/blah/tim/blah` | abc=tim | testPattern3 |
| `/blah/:abc/foo` | `/blah/tim/foo` | abc=tim | testPattern4 |
| `/blah/:abc/:def/:ghi` | `/blah/tim/julien/nick` | three params | testPattern5 |
| `/blah/:abc/:def/:ghi/blah` | `/blah/tim/julien/nick/blah` | three params | testPattern6 |
| `/blah/:abc/quux/:def/eep/:ghi` | `/blah/tim/quux/julien/eep/nick` | three params | testPattern7, testPathParamsAreFulfilled |
| `/foo/:id` | `/foo/123`, `/foo/123/`, `/foo//123/`, `/foo//123//` | id=123 | testSlashPathsWithParams, testRouteGetPathWithParamsInHandler |
| `/:account_id` | `/foo` | account_id=foo | testUnderscoreOnRoutePath |
| `/blah/:percenttext` | `/blah/abc%25xyz` | value `abc%xyz` | testPercentEncoding |
| `/demo/:abc` | `/demo/Hello%20World!` | value `Hello World!` | testParamEscape |
| `/demo/:abc` | `/demo/Hello%2FWorld!` | value `Hello/World!` | testParamEscape2 |
| `/demo/:abc` | `/demo/http%3A%2F%2Fwww.google.com` | value `http://www.google.com` | testParamEscape3 |
| `/:var` | `/%2Fping` | value `/ping` | testParamEscape4 |

Parameters inside a segment:

| Pattern | Input | Result | Source |
|---|---|---|---|
| `/flights/:from-:to` | `/flights/LAX-SFO` | from=LAX, to=SFO | testRouteDashVariableOK |
| `/foo/:my-id` | `/foo/123` | no (param `my` then literal `-id`) | testRouteDashVariable |
| `/blah/:a:foo` | `/blah/xy` | a=x, foo=y (two adjacent params) | testTypedParamUnknownTypeIsAnotherParam |
| `/id:foo` | `/idbar` | foo=bar | testInvalidTypeAfterLiteralIsAParam |
| `/id:foo` | `/id` | no | same |

Probed:

| Pattern | Input | Result |
|---|---|---|
| `/files/:name.:ext` | `/files/a.tar.gz` | name=a.tar, ext=gz |
| `/files/:name.:ext` | `/files/a.`, `/files/.b`, `/files/ab` | no |
| `/blah/:a:foo` | `/blah/xyz` | a=xy, foo=z |
| `/blah/:a:foo` | `/blah/x` | no |
| `/file/:name.json` | `/file/a.b.json` | name=a.b |
| `/file/:name.json` | `/file/.json`, `/file/ajson` | no |
| `/foo/:id` | `/foo/`, `/foo` | no |
| `/foo/:id/` | `/foo/1` | no |
| `/foo/:id/` | `/foo/1/`, `/foo/1//` | id=1 |
| `/b/:p` | `/b/%61` | p=a |
| `/b/:p` | `/b/a+b` | p=a+b (`+` is not a space) |

Parameter followed by `*`:

| Pattern | Input | Result | Source |
|---|---|---|---|
| `/blah/:id::integer/*` | `/blah/42/sub/path` | id=42, `*` = `sub/path` | testTypedParamWithWildcard |
| `/foo/:id/*` | `/foo/1` | id=1, `*` = `/` (changed on the `vertx-router` branch; master: no match) | testPathBeginWithParamMatchesWithoutSlash |
| `/foo/:id/*` | `/foo/1/` | id=1, `*` = `` | probed |
| `/v/:version*` | `/v/1/files` | version=1, `*` = `/files` | probed (pattern from SubRouterTest) |
| `/v/:version*` | `/v/12` | version=12, `*` = `` | probed |
| `/v/:version*` | `/v/` | no | probed |
| `/d/:id/*` | `/d/1/a%20b` | `*` = `a%20b` (not decoded) | probed |

Typed parameters (`:name::type`, types `integer`, `number`, `boolean`, `uuid`):

| Pattern | Matches | Does not match | Source |
|---|---|---|---|
| `/blah/:id::integer` | `123`, `-5` | `abc`, `12abc`, `1.5` | testTypedParamInt |
| `/blah/:val::number` | `3.14`, `10`, `-2.5` | `3.`, `abc` | testTypedParamNumber |
| `/flag/:enabled::boolean` | `true`, `false` | `TRUE`, `yes` | testTypedParamBool |
| `/blah/:id::uuid` | lower and upper case UUIDs | truncated, non-hex | testTypedParamUUID |
| `/cat/:type/:id::integer` | `/cat/tools/42` | `/cat/tools/drill` | testTypedParamMixedWithUntypedParams |
| `/blah/:integer` | `/blah/abc` (a param named like a type) | | testParamNamedLikeType |
| `/t/:a::integer-:b::integer` | `/t/1-2`, `/t/-1--2` | `/t/1-x` | probed |

Extended parameter names (system property `io.vertx.web.route.param.extended-pattern`, names may
contain `-` and `$`), from `RouterExtendedParamTest`:

| Pattern | Input | Result |
|---|---|---|
| `/foo/:my-id` | `/foo/123` | my-id=123 |
| `/flights/:from-:to` | `/flights/LAX-SFO` | matches; `from` is not set, `from-` is |

### Pattern validation

| Pattern | Result | Source |
|---|---|---|
| `blah` (no leading `/`) | rejected | testInvalidPath |
| `` (empty) | rejected | testIssue170 |
| `/blah/:!!!/` | rejected (invalid parameter name) | testInvalidPattern (+WithBuilder) |
| `/blah/:abc/:abc` | rejected (duplicate name) | testGroupMoreThanOne |
| `/blah/:id::integer/:id` | rejected (duplicate name) | testTypedParamNameClash |
| `/blah/:id::foo` | rejected (unknown type) | testTypedParamUnknownTypeThrows |

### Several routes matching one path

Rule: every matching route is offered, in route order.

| Routes, in order | Input | Offered | Source |
|---|---|---|---|
| `/:p/*`, `/:p/test` | `/abc/test` | both, in order | testParamFirst |
| `/test/:p` three times | `/test/abc` | all three, in order | testDuplicateParams |
| `/foo/:param1` (PUT), `/foo/:param2` (GET) | GET `/foo/bar` | path matches both; vertx-web skips the first on method | testOverlappingRoutes |
| `/blah` three times | `/blah` | all three, in order | testChaining |
| `/path` twice | `/path` | both, in order | testMultipleSetHandlerMultipleRouteObject |
| `/x/:p/*`, `/x/:p/test`, `/x/a/test`, `/x/*` | `/x/a/test` | all four, in order | probed |
| `/x/:p/*`, `/x/:p/test`, `/x/a/test`, `/x/*` | `/x/a/` | first and fourth | probed |
| `/users/me`, `/users/:id` | `/users/me` | both, in order | probed |

### Regex routes (postponed)

20 tests: testRegex1, testRegex1WithBuilder, testRegex1WithMethod, testRegex2, testRegex3,
testRegexWithNamedParams, testRegexWithNamedParamsKeepsIndexedParams,
test{Get,Post,Put,Delete,Options,Head}WithRegex, testSetRegexGroupsNamesMethod (and the
WithUnorderedGroups, WithNestedRegex variants), testRegexGroupsNamesWithMethodOverride,
testRegexGroupsNames, testRegexGroupsNamesWithNestedGroups, testRegexOptionals.

What they establish: the regex must match the whole path, with no optional trailing slash;
groups become `param0`, `param1`, ...; named groups also become parameters under their name;
group names can be supplied separately.

## vertx-web-level tests (not for the engine)

- **Routes without a path** (12): testSimpleRoute, testRouteNoPath, testRouteNoPath2,
  testRouteNoPathWithMethod, testNoRoutes, testGet, testPost, testPut, testDelete, testOptions,
  testHead, testBadURL. See finding 6.
- **Method, consumes, produces, virtual host, locale** and their status codes (about 60).
- **Handler chaining, order, `last`, enable, disable, remove, clear** (about 15).
- **Failure and error handlers** (about 30). testFailureHandler2 and
  testFailureHandler2CallFail use the pattern `/bl*`.
- **Sub-routers**: all of `SubRouterTest`, plus testSubRouterNPE, testQuarkusStar,
  testRouterMetadata, testGetRoutesRecursive in `RouterTest`.
- **Reroute**: testPathParamsWithReroute, testDuplicateParams2.
- **Query parameters**: testQueryRoute, testPathParamsDoesNotOverrideQueryParam,
  testCorrectQueryParamatersEncapsulation, testEscapeURIParam, testSpecialParams, ...
- **Request checks before matching**: testRoutePathNoSlashBegin, testErrorHandlerInvokedOnce,
  testMissingHostHeader*, testDecodingError, and the tests of the pending security work.
- **Raw-path route**: testGetWithPlusPath2 (`useNormalizedPath(false)`).
- **Response, context, pause/resume, metadata** and the rest.

## Tests added to vertx-web

17 tests added to `RouterTest` and 1 to `SubRouterTest` on the local branch `vertx-router` of
`~/vertx-web` (from master). The first commit records current behavior and changes no main
code. The second changes one behavior (finding 2) and its test. The module passes (2112 tests).

| Test | Records |
|---|---|
| testPathBeginWithTrailingSlashMatchesWithoutSlash | `/some/path/*` matches `/some/path` (`*` = `/`), `/some/path/`, `/some/path/x`; not `/some/patha` |
| testPathBeginWithParamMatchesWithoutSlash | `/foo/:id/*` matches `/foo/1` (`*` = `/`), `/foo/1/`, `/foo/1/x/y`; not `/foo`, `/foo/` (behavior changed on the branch, see finding 2) |
| testNormalizedWithParams (SubRouterTest) | sub-router on `/api/:version/*` with a `/` route: `/api/1/` matches, `/api/1` does not, as for `/api/*` |
| testRouteRestParamValue | `/foo*`: `*` is empty for `/foo`, `/` for `/foo/`, `bar/x` for `/foobar/x` |
| testRouteRestParamValueOnRoot | `/*`: `*` is empty, `abc`, `abc/def` |
| testRouteRestParamAfterParam | `/v/:version*` on `/v/1/files`, `/v/12`, `/v/1x/y`; not `/v/` |
| testRouteRestParamIsDecoded | `/c/*` on `/c/a%20b/c` gives `a b/c` |
| testRouteRestParamAfterParamIsNotDecoded | `/d/:id/*` on `/d/1/a%20b` gives `a%20b` |
| testParamsInSegmentAreGreedy | `/files/:name.:ext` on `a.gz`, `a.tar.gz` (name=a.tar); not `a.`, `.b`, `ab` |
| testParamWithLiteralSuffix | `/file/:name.json` on `a.json`, `a.b.json`; not `.json`, `ajson` |
| testAdjacentParams | `/blah/:a:foo` on `xyz` gives a=xy, foo=z; not `x` |
| testParamRequiresValue | `/foo/:id` does not match `/foo/` or `/foo` |
| testSlashPathsWithParamsStrict | `/foo/:id/` does not match `/foo/123`; matches `/foo/123/`, `/foo/123//` |
| testParamValueIsDecoded | `/b/:p` on `%61` gives `a`; on `a+b` gives `a+b` |
| testTypedParamsInSegment | `/t/:a::integer-:b::integer` on `1-2`, `-1--2`; not `1-x` |
| testExactPathAndParamBothMatch | `/users/me` then `/users/:id`: both called for `/users/me` |
| testMatchingRoutesAreCalledInOrder | four overlapping routes: `0123` for `/x/a/test`, `03` for `/x/a/`, `013` for `/x/b/test` |
| testPathIsCaseSensitive | `/foo` does not match `/Foo` |

Still only probed, deliberately not pinned by a test: the regex characters leaking into
parameter patterns (finding 7) and the comparison of escapes as written (finding 9). Both look
accidental, and a test would make them official.

## Findings that affect the design

1. **A prefix is not segment-aligned.** `/blah*` matches `/blahwibble`, and `/foo*` on
   `/foobar/x` gives `*` = `bar/x`. Tests rely on it, and so do mount points (`/subpath*`,
   `/v/:version*`, `/:id*`). In the model, the rest can start in the middle of the last
   segment, after literal or parameter parts.
2. **`/foo/*` also matches `/foo`**, and reports `*` as `/`. A parameter pattern does not do
   this: `/foo/:id/*` does not match `/foo/1`. History in vertx-web:
   - 2019, issue #1428: `/swagger-ui/*` matched any prefix of itself (e.g. `/swagger`). Fixed so
     that the request must match the route path fully; `/api/*` then stopped matching `/api`.
   - 2021, commit "Relax the match rule /*": `/some/path/*` deliberately matches `/some/path`
     again, "to preserve compatibility with many client libraries", with testQuarkusStar
     (`/swagger/*` matches `/swagger`, not `/swagge` or `/swaggery`). Only the code path for
     patterns without parameters was changed. A follow-up commit the same day set `*` to `/` in
     that case, under a comment saying it is "always known to be empty".
   - 2023, issue #2395: a user reports that patterns with parameters do not get this
     (`/:id/*` does not match `/123`). The answer was that the rules are not as the reporter
     expected, and the example comment was changed to say the final slash is never optional.
     That is true for patterns with parameters and false for patterns without. The reporter's
     tests (PR #2396) are still open.

   So the relaxed rule is deliberate and tested, and the strict rule for parameter patterns
   was never given the same treatment: such patterns go through a generated regex, and the 2021
   change was only made in the string matcher.

   Decided: both kinds of pattern behave the same, with the rule that is the most tested and
   was explicitly fixed, which is the relaxed one. Measured on vertx-web's own tests (2111):
   removing the relaxed rule breaks 8 existing tests (testQuarkusStar and 7 health-check tests
   mounting a sub-router on `/no-route/*`); extending it to parameter patterns breaks none.
   vertx-web is changed accordingly on the `vertx-router` branch: `/foo/:id/*` matches `/foo/1`
   with `*` = `/`, and a sub-router mounted on such a path keeps the final slash in its mount
   point, as for a path without parameters.
3. **Adjacent parameters are tested behavior** (`/blah/:a:foo` on `xy` gives a=x, foo=y), and
   the extended-names mode produces them too. The model cannot reject them.
4. **Typed parameters are tested** (9 tests), so parity needs them.
5. **Trailing slash**: a pattern without one accepts an optional trailing slash; a pattern with
   one requires it. After normalization there is at most one.
6. **A route without a path matches every request** and takes its place in the route order
   among the others. Such routes are very common (`router.route().handler(...)`). Decided: this
   is intrinsic to the vertx-web router, so vertx-web keeps those routes and interleaves them
   with the engine's candidates; the engine has no "matches anything" pattern. testBadURL then
   holds naturally: a router with only such routes never calls the engine, so a path with a
   malformed escape is never normalized.
7. **Regex characters leak into parameter patterns** (probed): `/ab?/:id` matches `/a/1`;
   `/a[bc]/:id` matches `/ab/1` and not `/a[bc]/1`; `/a|b/:id` matches `/a` with no parameter;
   `/a/*/:id` matches `/a/1`. Without a parameter the same characters are literal: `/a/*/b`
   matches only `/a/*/b`. `+`, `.`, `(`, `)`, `$` are always literal.
8. **The `*` value is decoded for a plain prefix and not for a parameter pattern**
   (`/c/*` gives `a b/c`, `/d/:id/*` gives `a%20b`). This is vertx-web's decoding, outside the
   engine, but the adapter has to reproduce it.
9. **Escapes that normalization leaves alone are compared as written**: `/caf%C3%A9` matches
   `/caf%C3%A9` and not `/caf%c3%a9` (probed).
10. **Parameter names depend on a system property.** The vertx-web syntax parser needs the
    naming rule as an option.

## Documentation compared with behavior

| Documentation says | Observed |
|---|---|
| "Routing by exact path": a route on `/some/path/` is also called for `/some/path` | It is not (testSlashPaths; the example's own comment says so too) |
| Example for prefix routes: `/some/path/*` is not called for `/some/path` | It is, with `*` = `/` (testQuarkusStar in a sub-router; the comment was changed in 2023 for issue #2395, see finding 2) |
| Example `/flights/:from-:to`: "will not work as expected when the naming pattern is not the extended one" | Reversed: it works with the default rule and breaks with the extended one (RouterExtendedParamTest) |
| Regex example: "matches paths that start with something like `/foo/bar`" | The regex must match the whole path |
| "You can also capture `*` as path param `*`" | Tested (testRouteRestParam, testTypedParamWithWildcard) |
| Parameter names: letters, digits, underscore; extended rule adds `-` and `$` | Tested |
| Typed parameters and their four types | Tested |
