---
name: uncommitted-changes
description: Leave work in progress uncommitted so the user can observe the diff; commit only when asked
metadata:
  type: feedback
---

User, 2026-12-17, while I was refactoring the vertx-web integration: "I would like to have the code not committed and observe the changes as we go".

**Why:** the user reviews the working tree diff as the work advances; a commit (or a fold into an earlier commit) hides what just changed.

**How to apply:** in ~/vertx-web and here, leave new changes in the working tree and say which branch they sit on; do not commit, amend or fold until the user asks. My interpretation: it applies to work in progress from that message on, not to commits made before it. It takes precedence over the habit in [[git-history]] of folding changes right away; when the user asks to commit, the folding rules of [[git-history]] apply.
