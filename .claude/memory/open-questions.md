---
name: open-questions
description: Unresolved design questions
metadata:
  type: project
---
Open: whole-path regex (POSTPONED by user; drop vs non-indexed side list merged by registration index; keep design open to a non-segment pattern kind); whether to run baseline vertx-web routing tests now.

Parity question (refine later): vertx-web escapes only `( ) $ + .` when compiling a param path, so other regex chars (`?`, `[`, `|`, `{`, `\`, non-final `*`) keep regex meaning in param paths (not in param-less paths, which use string compare). Reproduce, treat as literals, or reject in parser.
