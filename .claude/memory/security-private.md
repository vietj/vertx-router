---
name: security-private
description: Handling of private vertx-web path security fixes
metadata:
  type: feedback
---
The user is working on recent vertx-web path/%2F security fixes that are currently private. They are intended as input to the security section but have not been shared with me.

**Why:** private until disclosed.
**How to apply:** do not record vulnerability details in GOALS.md, commits, tests or comments until the user says it is safe; keep the security section generic. Public commits I looked at (e.g. #2900, the normalizedPath docs) are not assumed to be the private fixes. A security section is required later.

Update 2026-12-09: the user pointed me to the unreleased security work: it is on the `sec/` branches of ~/vertx-web (the user named the one to read in conversation; ask if unsure which). I read it. It will be "the new vertx-web normal", so parity is measured against vertx-web with that work, not plain master. Still keep its details out of docs/commits/tests.

Design consequence (safe to record): request-path validation/rejection happens in vertx-web before the engine is called; the engine does not decode, splits on a literal `/` only, and returns positions in the string it was given. See [[design-decisions]].

