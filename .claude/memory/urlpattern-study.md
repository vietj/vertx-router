---
name: urlpattern-study
description: Study of using the WHATWG URLPattern in vertx-router (started 2026-12-22): levels and what the user decided so far
metadata:
  type: project
---

The user wants "to study how URLPattern could be used in the vertx-router project" (2026-12-22). Study only so far, no code.

Three levels I described (the user found the first explanation unclear; concrete code examples made it clear): 1. the pathname notation as a second parser to `PathPattern`, refusing what the model cannot express; 2. the whole pathname notation, trie when expressible, regex route otherwise, through `RouteMatcherBuilder` (which already merges trie and regex routes by route order); 3. the whole URL (host, port, search) as route criteria.

Level 2 is the one discussed. Findings: the builder is enough except that `addPath(R, String)` parses with `VertxWebSyntax` inside `TrieResolver.Builder.add`; it needs an entry taking a `PathPattern`. New code would be the URLPattern parser, the "expressible" decision, and the translation to regex + `RegexParam.of(name, index)`.

**User decision:** "I think optional group should use the trie whenever possible" (`/users/:id?` = one route, two patterns in the trie), not the regex fallback.

**Implemented 2026-12-22 after "ok then let's go with that, leave uncommited", UNCOMMITTED:** `io.vertx.router.path.UrlPatternSyntax` (`parse(pathname)` -> `regex()`, `groups()` (names in order, unnamed ones `0`, `1`…), `patterns()` (empty when the model does not express the pathname)); `RouteMatcherBuilder.addUrlPattern(R, String)` (patterns -> trie, else `addRegex` with `RegexParam.of(name, index)`) and `addPath(R, PathPattern)`; `TrieResolver.Builder.add(position, PathPattern)` (several patterns per position allowed, the string parsing moved to the builder). Trie rule: text and names only (names are non-greedy `TextParam`), end `EXACT`; optional groups expanded, kept only if all alternatives have different segment counts (so at most one matches), at most 16 alternatives; regex otherwise (regex groups, `*`, `+`/`*` modifiers, adjacent names, optional inside a segment). Test `tests.matcher.UrlPatternTest` (15) runs each case twice, as added and with every pathname forced to its regex, so trie and regex must agree. 137 tests; vertx-web unchanged, 3,426 pass.

Not done / to tell the user again if relevant: the parse and regex-generation rules were written from memory of the standard, not checked against it; no normalization or percent-encoding of the pathname; no ignoreCase; user regexes are passed to `java.util.regex` as written; a final `/*` goes to a regex (the trie's `End.ANY` also matches without the slash and reports a rest, not a group).

**`PathSyntax` (user, 2026-12-23), UNCOMMITTED, replaces `addUrlPattern`:** user: "introduce a PathSyntax enum that would actually produce a PathPattern from a string ... called internally when the string is given" and, on pathnames that are not one pattern, "I think we should fail when it is not exactly one pattern" (this supersedes, for the builder, the earlier "optional group should use the trie whenever possible"). `io.vertx.router.path.PathSyntax { VERTX_WEB, URL_PATTERN }` with `PathPattern parse(String)`; `URL_PATTERN` throws `IllegalArgumentException` unless `UrlPatternSyntax.parse(path).patterns()` has exactly one pattern. Builder: `addPath(R, String)` (Vert.x Web), `addPath(R, String, PathSyntax)`, `addPath(R, PathPattern)`; `addUrlPattern` removed. `UrlPatternSyntax` still computes `regex()`, `groups()` and the expanded `patterns()`; the builder no longer uses them (kept, not deleted, told to the user). `UrlPatternTest` checks the regex of every case and, when all pathnames are single patterns, the same assertions through `addPath(..., URL_PATTERN)`.

**Syntax classes made internal (user, 2026-12-23: keep `UrlPatternSyntax` as it is "but with a visibility that is package private, same for vertx web syntax, perhaps we can move that in a package that is not exported"), UNCOMMITTED:** `VertxWebSyntax` and `UrlPatternSyntax` moved to `io.vertx.router.path.impl` (public classes, package not exported, since `PathSyntax` in `path` calls them). `PathSyntax` is the only public way to parse a path. The module has `exports io.vertx.router.path.impl to io.vertx.router.tests` because `UrlPatternTest` uses the regex of `UrlPatternSyntax` as its reference; the other tests use `PathSyntax.VERTX_WEB.parse`.

**How to apply:** continue from level 2; URLPattern rules were given from memory, check the standard before relying on details. Related: [[next-generation-router]], [[flow-interception-facts]].
