---
name: testing-style
description: Tests are plain JUnit 5 (Jupiter); no async tests for now, no vertx-junit5 dependency
metadata:
  type: feedback
---
Tests are plain JUnit 5: `org.junit.jupiter:junit-jupiter` 5.14.0 (test scope, version set in pom.xml since the Vert.x BOM/parent does not manage it; 5.14.0 is what vertx-junit5 5.3 uses). No JUnit 4, no vertx-junit5 dependency.

**Why:** the user first asked for vertx-junit5 with declarative `Checkpoint` (and no `VertxTestContext`), then noted the project has no async tests for now, "so plain junit5" (2026-12-09).
**How to apply:** write plain Jupiter `@Test` methods. If async tests are ever needed, the user's stated preference is vertx-junit5 with `@VertxTest` and declarative `Checkpoint` method parameters as in ~/vertx-web master, never `VertxTestContext`; add the dependency then. See [[vertx-web-oracle]], [[platform-constraints]].

**JPMS layout (user, 2026-12-10):** tests live in package `io.vertx.router.tests`, in their own module (`src/test/java/module-info.java`, `open module io.vertx.router.tests`, requires `io.vertx.router`), like vertx-core/vertx-web. To test internal (non-public-API) packages, use a qualified export in the main module-info, e.g. `exports io.vertx.router.impl to io.vertx.router.tests;` (user's usual practice, as in vertx-core). Tests build expected patterns with the test DSL `PatternDsl` and compare with `assertEquals` (model classes have equals/hashCode; the user had toString removed).
