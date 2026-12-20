/*
 * Copyright 2026 Red Hat, Inc.
 *
 *  All rights reserved. This program and the accompanying materials
 *  are made available under the terms of the Eclipse Public License v1.0
 *  and Apache License v2.0 which accompanies this distribution.
 *
 *  The Eclipse Public License is available at
 *  http://www.eclipse.org/legal/epl-v10.html
 *
 *  The Apache License v2.0 is available at
 *  http://www.opensource.org/licenses/apache2.0.php
 *
 *  You may elect to redistribute this code under either of these licenses.
 */
package io.vertx.router.tests.matcher;

import io.vertx.router.matcher.RouteMatcherBuilder;
import io.vertx.router.matcher.RouteMatch;
import io.vertx.router.matcher.RouteMatcher;
import io.vertx.router.matcher.MatchRequest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The routes of a router and their routing, to check what the routing gives for a path.
 * <p>
 * An assertion gives a path and the matches that are expected for it, in the order of the routes: see
 * {@link ExpectedMatch}. The number of matches, their order and what each one gives are checked. For instance,
 * with the routes {@code /users/:id}, {@code /files/*} and a route without a path:
 * <pre>
 * assertMatches("/users/42", route(0).param("id", "42"), route(2))
 * assertMatches("/files/a/b", route(1).rest("a/b"), route(2))
 * assertMatches("/other", route(2))
 * </pre>
 */
public final class TestRouter {

  private final RouteMatcher<Integer> routing;
  private final Function<String, MatchRequest> requests;

  /**
   * @param requests creates the request of a path
   * @param routes the routes, in order
   * @throws IllegalArgumentException when a route is not valid
   */
  TestRouter(Function<String, MatchRequest> requests, TestRoute... routes) {
    RouteMatcherBuilder<Integer> builder = new RouteMatcherBuilder<>();
    for (int i = 0; i < routes.length; i++) {
      routes[i].addTo(builder, i);
    }
    this.routing = builder.build();
    this.requests = requests;
  }

  /**
   * Check the matches of a path.
   *
   * @param path the path of the request
   * @param expectedMatches the matches that are expected, in order. None when no route is expected to match
   */
  public TestRouter assertMatches(String path, ExpectedMatch... expectedMatches) {
    return assertMatches(requests.apply(path), expectedMatches);
  }

  /**
   * Check that each path matches no route.
   */
  public TestRouter assertNoMatch(String... paths) {
    for (String path : paths) {
      assertMatches(path);
    }
    return this;
  }

  /**
   * Check the matches of a request.
   *
   * @param expectedMatches the matches that are expected, in order. None when no route is expected to match
   */
  public TestRouter assertMatches(MatchRequest request, ExpectedMatch... expectedMatches) {
    Iterator<RouteMatch<Integer>> matches = routing.matches(request);
    List<ExpectedMatch> actual = new ArrayList<>();
    while (matches.hasNext()) {
      RouteMatch<Integer> match = matches.next();
      MockMatchResponse response = new MockMatchResponse(match.route());
      match.update(response);
      actual.add(response.match());
    }
    assertEquals(Arrays.asList(expectedMatches), actual, "Matches of " + request.path());
    return this;
  }
}
