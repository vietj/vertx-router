---
name: git-history
description: User wants vertx-router commit history kept clean by folding changes into existing commits
metadata:
  type: feedback
---
In vertx-router, whenever possible fold follow-up changes into the commit they belong to (amend, fixup + autosquash, rebase) instead of adding fix-up commits.

**Why:** user wants a clean, meaningful commit history.
**How to apply:** local, unpushed history only; before rewriting, check the commit has not been pulled elsewhere (ask if unsure, since the user pulls from this box). Non-interactive only (no `git rebase -i`): use `git commit --fixup` + `GIT_SEQUENCE_EDITOR=true git rebase --autosquash`. Keep unrelated changes in separate commits (e.g. the .gitignore change stayed alone). Same applies in ~/vertx-web branches, see [[vertx-web-oracle]].
