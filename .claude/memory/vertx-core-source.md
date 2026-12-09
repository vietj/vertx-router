---
name: vertx-core-source
description: Local clone of vert.x (vertx-core) used as read-only reference, e.g. for path normalization
metadata:
  type: reference
---
~/vert.x is a clone of https://github.com/eclipse-vertx/vert.x (master, 5.3.0-SNAPSHOT), fetched 2026-12-09 at the user's request and kept alongside ~/vertx-web and ~/vertx-router as reference.

Path normalization and decoding used by vertx-web live in vertx-core/src/main/java/io/vertx/core/internal/net/RFC3986.java (normalizePath, removeDotSegments, decodeURIComponent). vertx-web matches on normalizePath(request.path()) by default (per-route useNormalizedPath flag, default true) and decodes params after matching; see [[vertx-web-oracle]].
