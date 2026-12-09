---
name: project-scope
description: What vertx-router is: a from-scratch path matcher meant to replace vertx-web routing
metadata:
  type: project
---
Goal: reimplement vertx-web routing from scratch as a pure path matcher (user prefers the term "path matcher", not "router", in the core). Input is a string path only; it knows nothing about HTTP, headers, methods, hosts.

- Immutable, built from a builder; thread-safe.
- Segment-based tree/trie structure.
- Pull design: a per-input cursor (iterator) lazily yields route candidates in order; vertx-web pulls the next candidate and does extra matching (method, consumes/produces, virtual host, enabled/disabled filtering, failure chains).
- Candidate payload is an opaque T; params resolved lazily; rest exposed as offset, not substring.
- Mounting/sub-routers are handled by the host using rest.

**Why:** keeps the engine small, fast and testable; HTTP concerns stay in the vertx-web adapter.
**How to apply:** see [[design-decisions]] and [[open-questions]].

**Later direction (user, 2026-12-09):** after the engine, "we will develop a new router with HTTP concepts" on top of it (methods, headers, handlers...). The user was explicit that it is NOT the goal here: do not design or plan for it, just know it may come. This is where async code and async tests will appear (see [[testing-style]]). It is why the project is named vertx-router and depends on vertx-core. Relationship to the deferred "vertx-web integration" item is not yet clarified.
