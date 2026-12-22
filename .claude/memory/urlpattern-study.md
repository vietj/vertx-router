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

**How to apply:** continue from level 2; URLPattern rules were given from memory, check the standard before relying on details. Related: [[next-generation-router]], [[flow-interception-facts]].
