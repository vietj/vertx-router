---
name: platform-constraints
description: Platform and dependency constraints
metadata:
  type: project
---
- Vert.x 5.3 (master, 5.3.0-SNAPSHOT), JDK 11 baseline (box has Temurin 11 + Maven 3). Java 11 language level: no records/sealed/switch patterns.
- Depends only on vertx-core (never vertx-web, no third-party runtime libs). Whether the core itself is fully dependency-free with vertx-core only in an adapter is still open.
