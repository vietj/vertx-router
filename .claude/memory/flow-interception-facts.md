---
name: flow-interception-facts
description: Facts and requirements the user listed about the flow of a request/response and interception, before any design (2026-12-20)
metadata:
  type: project
---

Topic opened by the user on 2026-12-20 after the route matcher was cleaned up: "the flow of a request and response (whathever it is, not necessarily HTTP) and how things can be applied / intercepted somehow". **No design yet**: "I don't know yet about the design, for now I am just listing facts related to interception that I noticed over the years. perhaps there are good ideas in other projects than vertx". Do not propose or build a design until asked; listen, restate briefly, let the user continue.

Facts the user gave, in order:

1. The natural first choice is the Vert.x Web flow (router + `RoutingContext`, `next()`); it has limitations.
2. It is HTTP based and often coupled to the HTTP response status code.
3. Why that is a limitation: some handlers are generic, like the vertx-auth integration, yet coupled to vertx-web; the auth integration should work on other things than HTTP, e.g. gRPC.
4. The Vert.x HTTP proxy interceptor design also has problems: when an interceptor fails it sets a response on the real `HttpServerResponse`; that does not communicate the intent to the interceptor chain, it acts directly on the response.
5. Example: the filter that buffers the body fails when the body is too large. The user "had to hack to make this work": it operates directly on the response; it works but with limitations.
6. Wants a concept of phases in the router: first the (request) header phase, then the body phase; possibly also response header and response body phases ("I don't know if that makes sense").
7. Likes a lot the vertx-web-client interceptor: internal machinery with an index that allows to skip phases, works better than a simple index. Pointed at `interceptorIdx` / `invoking` / `invokeNext` of `io.vertx.ext.web.client.impl.HttpContext` (`fire(phase)` resets the index and, when called from inside an interceptor, only sets `invokeNext`, so the loop continues in the new phase after the interceptor returns).

8. Netty: "I don't like the exception handler thing, it's bad" (`exceptionCaught` travelling the pipeline). Do not take it as a model for failures.

9. "servlet filters are really bad". Do not take them as a model either.

10. Envoy HTTP filters "seems indeed to have a phase" (decode/encode headers, data, trailers). "I think one thing we could have is filtering by phase eventually", clarified: "I mean like on vertx-web when we filter by HTTP GET or accept header". So filtering = the criteria that select whether a step applies to a request (method, Accept header, like a Vert.x Web route), and such criteria belong to a phase (those are known in the header phase). My first reading (a filter declares the phases it takes part in) was not what the user meant.

11. "yes some handler/interceptor would apply to header phase, some to content, etc...": a handler/interceptor belongs to a phase (so both hold: a step applies in a phase, and criteria like method/Accept select whether it applies).

12. "phase should actually be extensible so it might be something like a typed string": not a closed enum (the web client's `ClientPhase` is one); a phase is an identifier anyone can define. Then: "or something like an enum". The form is open (typed string, or enum-like constants); what is stated is that phases are named and extensible. Finally: "I mean the phases should not be hardcoded". That is the requirement; the form (string, enum-like) is secondary.

My readings (mine, not confirmed as decisions): outcomes must be protocol-neutral and travel through the chain, translated at the end; a step never touches the real response; request and response directions can overlap with streaming.

**Method the user intends (2026-12-20):** "I am not trying for now to infer a design"; "perhaps we will try to make emerge a design from the various use cases step by step". So: one use case at a time, the user leads; add only what the use case needs; no design proposed ahead of the use cases. I gave a survey of interception in other projects (Envoy, nginx/Kong, gRPC, JAX-RS, Netty, servlet, ASP.NET/Koa, Finagle/Tower, OkHttp) from memory, as observations; Envoy is the closest to the user's list (phases per direction, `sendLocalReply`).

**Document (asked by the user: "organize them in a document so I can read them again and perhaps then connect them"):** `FLOW.md` at the root of the repository, UNCOMMITTED: what exists and what is wrong/right with it, 12 requirements in five groups, the named use cases, open points, appendix on other projects. Requirements and observations only; connecting them is for the user to do or ask.

**How to apply:** when this topic resumes, start from these facts; the body-buffering filter written without a hack is a good test of any design. Related: [[next-generation-router]], [[complexity-is-the-stop-signal]], [[explicit-go-before-large-steps]].
