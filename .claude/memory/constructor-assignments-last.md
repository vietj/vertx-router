---
name: constructor-assignments-last
description: In constructors, do the computations first into locals and put the field assignments last
metadata:
  type: feedback
---

In a constructor, compute first (into local variables) and assign the fields last, in one block at the end. Do not interleave `this.x = ...` with loops or other computation.

**Why:** the user asked for it on 2026-12-18 while reviewing `MatcherRouting` in vertx-web ("I would like in constructors to have assignements last and computations done before"). My interpretation: the fields then read as the result of the constructor, in one place.

**How to apply:** to the code written for this work (the routing packages of vertx-web, and vertx-router). Upstream vertx-web code is not restyled. Related: [[working-style]].
