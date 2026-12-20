---
name: complexity-is-the-stop-signal
description: The user nearly gave up on the routing extraction for lack of simplicity; the bar is "is this simple?", not "is this too complex?"; propose the simple shape instead of adding another workaround
metadata:
  type: feedback
---

User, 2026-12-20, looking back at the extraction of the routing package: "TBH at some point before the builder last step I was about to give up because I was not happy with the complexity". The uncommitted, live-reviewed way of working is what let them "apply corrections" in time.

What the complexity was (my reading): to keep `routing(Collection<RouteConfig>)`, each Vert.x Web need got its own indirect mechanism: the `RouteConfig` hierarchy, the `PathEngine.matcher` hook, the wrapper `MountPointPathEngine`, `RouteConfigBase` and a cast in the context. Each step was locally reasonable; together they were heavy. The user's own question ("what if we would use a builder approach") removed most of it at once; their reaction to the result: "oh this is very simple and easy to understand".

Correction by the user right after: "complexity: actually lack of simplicity". The bar is positive: the result must be simple, i.e. read obviously (like `PathRoutes.add`, one `if` read top to bottom). Code that is merely "not too complex", or where each piece is justified, does not meet it. So do not ask "is this too complex?" but "is this simple?".

**Why:** the user judges the work by how simple the result reads; several small workarounds in a row are a sign the shape is wrong, and they will drop the effort rather than accept it.

**How to apply:** when a step needs a second workaround of the same kind (a wrapper, a hook in a contract, an `instanceof`, a cast, a marker type), stop and say so plainly: name what is accumulating and propose the simpler shape, even if it means redoing earlier steps. Do not wait for the user to find it. When asked "does this look weird", answer what the root cause is, not only how to patch it. Related: [[uncommitted-changes]], [[explicit-go-before-large-steps]].
