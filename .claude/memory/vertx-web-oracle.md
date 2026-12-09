---
name: vertx-web-oracle
description: How to use ~/vertx-web as the behavioral oracle and test source
metadata:
  type: project
---
~/vertx-web (5.3.0-SNAPSHOT, master) is the checkout used as parity oracle. It may be modified when needed.

Plan: reuse its routing tests (RouterTest ~250 tests, SubRouterTest ~50, VirtualHostTest, RouterValidationTest, UtilsTest) by extracting path-matching intent into a table-driven conformance suite (patterns in order, input, expected candidates/params/rest), keeping source test names for traceability and licence headers. Adapter-level tests (method, consumes/produces, vhost, failure chains) are deferred as acceptance tests for the future adapter. A differential module may depend on vertx-web, never the matcher artifact.

**How to apply:** modifications to vertx-web go on separate local branches with stated purpose; ask before changing behavior; never push.

**Branches:** all work in ~/vertx-web is done on dedicated local branches (never directly on master) so the user can pull them into their own copy. Keep commits focused and stated-purpose; one branch per concern; do not push.
