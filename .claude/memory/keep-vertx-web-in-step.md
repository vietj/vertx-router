---
name: keep-vertx-web-in-step
description: After any change in vertx-router, check that vertx-web still builds and passes against it and adapt vertx-web when needed, without being asked each time
metadata:
  type: feedback
---

User, 2026-12-20, once the routing package lived in vertx-router: "now if we work on vertx-router, you can take care of check that we don't break in vertx-web and update it accordingly".

**Why:** vertx-web (`~/vertx-web`, branch `vertx-router-trie`) uses `io.vertx.router.routing` from the installed vertx-router snapshot, and runs its `RoutingTest` through the test jar; a change here can break it silently.

**How to apply:** after a change in vertx-router: `mvn test` here, then `mvn -q install -DskipTests` (it also installs the test jar), then in `~/vertx-web`: `mvn -B -ntp -q -pl vertx-web -DskipTests install -Dmaven.javadoc.skip=true` and `mvn -B -ntp -pl vertx-web test` (expected: 0 failures; `SockJSSessionTest` can error, flaky). If vertx-web needs changes, make them and report them. My interpretation, not stated by the user: leave those vertx-web changes uncommitted until the user asks ([[uncommitted-changes]]), and never push.
