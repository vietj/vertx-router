---
name: memory-location
description: Where memory and working documents are stored for this project
metadata:
  type: feedback
---
Save memory in ~/vertx-router/.claude/memory (gitignored via .claude); working documents (e.g. GOALS.md) go in ~/vertx-router.

**Why:** the box is an incus-spawn container; the user will later pull files from it for backup.
**How to apply:** do not rely on ~/.claude/projects/... memory; update the files here. No pushes/PRs unless asked; local commits fine.
