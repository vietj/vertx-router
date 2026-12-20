---
name: visual-pages-help
description: The user says the visual pages (diagrams of the routing structures) helped them a lot to follow and steer the design
metadata:
  type: feedback
---

User, 2026-12-20, looking back at the routing extraction: "what helped me a lot was the visual mockup we did". My reading: the diagram pages made during the work, "Routing data structures" (artifact slug `cbbf2ab1-16df-4185-a2b8-348121d9da13`) and "Route matching sequences" (slug `9a7ece6a-fef6-47d5-8c37-19e1bda5d6c5`); not confirmed which one they meant.

**Why:** like the uncommitted diff ([[uncommitted-changes]]), a picture of the structures lets the user see where the design is going and judge whether it is simple ([[complexity-is-the-stop-signal]]).

**How to apply:** when a design step changes the shape of the structures (what objects exist, who holds whom, what happens per request), offer to draw or update the page, and keep it in step with the code instead of letting it go stale. Both pages are stale as of 2026-12-20: they predate the builder and the single `io.vertx.router.routing` package. This session cannot render the pages: say "created/updated", never "published".

Same day: I offered to update the two stale pages to the current design; the user: "no I don't need it anymore". So do not update them or offer again for the routing package as it is; the practice applies to future design steps.
