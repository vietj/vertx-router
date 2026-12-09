# vertx-router

A path matcher for Vert.x Web, written from scratch. It is a prototype.

Before working here, read:

1. `.claude/memory/MEMORY.md`, the index of the project memory, and `.claude/memory/current-state.md` first among
   the files it lists. The memory records the decisions made with the user and how they want the work done.
2. `GOALS.md`: goals, non goals, constraints and design.
3. `TESTS.md`: the triage of the Vert.x Web path tests.

Save new memories in `.claude/memory/` with a line in its `MEMORY.md`, and commit them with the repository.

Build and test: `mvn test`. Install for Vert.x Web to use it: `mvn -q install -DskipTests`.
