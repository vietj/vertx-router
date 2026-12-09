---
name: simplifications-welcome
description: User welcomes simplifications that follow from a refactoring; do them in the same commit and report them
metadata:
  type: feedback
---

When a refactoring makes some code dead or redundant, simplify it in the same commit instead of leaving it untouched, and say so in the report. User (2026-12-10), about removing a now-unreachable `else continue` in vertx-web's `iterateNext` after moving the handler check to the caller: "any simplification is welcome".

**Why:** the user is cleaning up vertx-web routing code through small "move things where they belong" commits (see [[vertx-web-oracle]]) and wants the code to end up simpler, not just rearranged.

**How to apply:** applies to refactoring commits in ~/vertx-web and ~/vertx-router. Keep it to simplifications that are provably equivalent; flag anything that changes behaviour separately. My interpretation: this is not a licence for unrelated rewrites.
