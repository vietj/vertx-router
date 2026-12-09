---
name: platform-constraints
description: Platform and dependency constraints
metadata:
  type: project
---
- Vert.x 5.3 (master, 5.3.0-SNAPSHOT), JDK 11 baseline (box has Temurin 11 + Maven 3). Java 11 language level: no records/sealed/switch patterns.
- Depends only on vertx-core (never vertx-web, no third-party runtime libs). Whether the core itself is fully dependency-free with vertx-core only in an adapter is still open.
- Build: single pom.xml reusing the vertx-core/vertx-web pom structure (user request): parent io.vertx:vertx5-parent:15, version 5.3.0-SNAPSHOT, vertx-dependencies BOM import, dual EPL-2.0/Apache-2.0 licence, vertx-core dependency, tests use plain JUnit 5 (junit-jupiter 5.14.0), see [[testing-style]]. No codegen/docgen (internal engine). Resolves from this box (compiler release = 11).
