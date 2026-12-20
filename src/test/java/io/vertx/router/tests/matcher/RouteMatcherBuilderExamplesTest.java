/*
 * Copyright 2025 Red Hat, Inc.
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

import io.vertx.router.matcher.PathMatch;
import io.vertx.router.matcher.RouteMatcherBuilder;
import io.vertx.router.matcher.PathParam;
import io.vertx.router.matcher.RegexParam;
import io.vertx.router.matcher.RouteMatch;
import io.vertx.router.matcher.RouteMatcher;
import io.vertx.router.matcher.MatchResponse;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Examples of a {@link RouteMatcherBuilder}, each with the routes of a router of Vert.x Web it is the equivalent of.
 * <p>
 * A routing only finds the routes whose path matches. What a route is for the routing is up to who builds it: here
 * it is a name, in Vert.x Web it is the route.
 */
public class RouteMatcherBuilderExamplesTest {

  /**
   * A response that keeps what a match writes to it.
   */
  private static final class Response implements MatchResponse {

    final Map<String, String> params = new LinkedHashMap<>();
    // The params as they were given, in order
    final List<PathParam> given = new ArrayList<>();
    // What remains of the path after what the route matched, null when there is no rest
    String rest;

    @Override
    public void rest(String path, int restIndex, boolean missingSlash) {
      rest = restIndex == -1 ? null : path.substring(restIndex);
    }

    @Override
    public void param(PathParam param, String value) {
      params.put(param.name(), value);
      given.add(param);
    }
  }

  // Routes with a path: exact, with params, and a prefix
  //
  //   router.route("/").handler(home);
  //   router.route("/users/:id").handler(user);
  //   router.route("/files/*").handler(files);

  @Test
  public void testPaths() {
    RouteMatcher<String> routing = new RouteMatcherBuilder<String>()
      .addPath("home", "/")
      .addPath("user", "/users/:id")
      .addPath("files", "/files/*")
      .build();

    // a request is a path
    Iterator<RouteMatch<String>> matches = routing.matches(new MockMatchRequest("/users/42"));

    // the routes whose path matches are given one by one
    assertTrue(matches.hasNext());
    RouteMatch<String> match = matches.next();
    // a match gives back what the route was added with
    assertEquals("user", match.route());
    // and writes what the path gives to a response
    Response response = new Response();
    match.update(response);
    assertEquals(Map.of("id", "42"), response.params);
    assertNull(response.rest);
    assertFalse(matches.hasNext());

    // a prefix gives the rest of the path
    matches = routing.matches(new MockMatchRequest("/files/docs/readme.txt"));
    match = matches.next();
    assertEquals("files", match.route());
    response = new Response();
    match.update(response);
    assertEquals("docs/readme.txt", response.rest);
    assertEquals(Map.of(), response.params);
    assertFalse(matches.hasNext());

    // no route
    assertFalse(routing.matches(new MockMatchRequest("/other")).hasNext());
  }

  // A route without a path matches any request, at its position among the routes
  //
  //   router.route().handler(log);
  //   router.route("/users/:id").handler(user);
  //   router.route().handler(notFound);

  @Test
  public void testNoPath() {
    RouteMatcher<String> routing = new RouteMatcherBuilder<String>()
      .add("log")
      .addPath("user", "/users/:id")
      .add("notFound")
      .build();

    // the matches are in the order of the routes
    Iterator<RouteMatch<String>> matches = routing.matches(new MockMatchRequest("/users/42"));
    assertEquals("log", matches.next().route());
    assertEquals("user", matches.next().route());
    assertEquals("notFound", matches.next().route());
    assertFalse(matches.hasNext());

    matches = routing.matches(new MockMatchRequest("/other"));
    RouteMatch<String> match = matches.next();
    assertEquals("log", match.route());
    // a route without a path writes nothing
    Response response = new Response();
    match.update(response);
    assertEquals(Map.of(), response.params);
    assertNull(response.rest);
    assertEquals("notFound", matches.next().route());
    assertFalse(matches.hasNext());
  }

  // A route with a regex. Vert.x Web names the groups itself: a group with a name gives a param with this name,
  // and each group also gives param0, param1, ... With the builder, the params are said.
  //
  //   router.routeWithRegex("/users/(?<id>\\d+)").handler(user);

  @Test
  public void testRegex() {
    RouteMatcher<String> routing = new RouteMatcherBuilder<String>()
      .addRegex("user", "/users/(?<id>\\d+)", List.of(RegexParam.of("id", "id"), RegexParam.of("param0", 0)))
      .build();

    Iterator<RouteMatch<String>> matches = routing.matches(new MockMatchRequest("/users/42"));
    RouteMatch<String> match = matches.next();
    assertEquals("user", match.route());
    Response response = new Response();
    match.update(response);
    assertEquals(Map.of("id", "42", "param0", "42"), response.params);

    // the regex takes the whole path
    assertFalse(routing.matches(new MockMatchRequest("/users/42/books")).hasNext());
    assertFalse(routing.matches(new MockMatchRequest("/users/julien")).hasNext());
  }

  // A regex whose groups are named: the group at an index gives the param
  //
  //   router.routeWithRegex("/files/([^/]+)\\.([a-z]+)").setRegexGroupsNames(List.of("name", "ext")).handler(files);

  @Test
  public void testRegexGroups() {
    RegexParam name = RegexParam.of("name", 0);
    RegexParam ext = RegexParam.of("ext", 1);
    RouteMatcher<String> routing = new RouteMatcherBuilder<String>()
      .addRegex("files", "/files/([^/]+)\\.([a-z]+)", List.of(name, ext))
      .build();

    RouteMatch<String> match = routing.matches(new MockMatchRequest("/files/readme.txt")).next();
    Response response = new Response();
    match.update(response);
    assertEquals(Map.of("name", "readme", "ext", "txt"), response.params);
    // the response is given the params the route was added with
    assertSame(name, response.given.get(0));
    assertSame(ext, response.given.get(1));
  }

  // A route with its own matcher: it is tried at its position, with the routes of the trie. There is no equivalent
  // in Vert.x Web, it is how Vert.x Web itself adds a route that the trie does not match.

  @Test
  public void testOwnMatcher() {
    RouteMatcher<String> routing = new RouteMatcherBuilder<String>()
      .addPath("exact", "/health")
      .add("anyCase", request -> "/health".equalsIgnoreCase(request.path()) ? PathMatch.EXACT : null)
      .addPath("user", "/users/:id")
      .build();

    Iterator<RouteMatch<String>> matches = routing.matches(new MockMatchRequest("/health"));
    assertEquals("exact", matches.next().route());
    assertEquals("anyCase", matches.next().route());
    assertFalse(matches.hasNext());

    matches = routing.matches(new MockMatchRequest("/HEALTH"));
    assertEquals("anyCase", matches.next().route());
    assertFalse(matches.hasNext());
  }

  // What a route is for the routing can be anything: a match gives back the same object
  //
  //   router.route("/users/:id").handler(user);

  @Test
  public void testRouteIsAnyObject() {
    Runnable user = () -> {
    };
    RouteMatcher<Runnable> routing = new RouteMatcherBuilder<Runnable>()
      .addPath(user, "/users/:id")
      .build();

    assertSame(user, routing.matches(new MockMatchRequest("/users/42")).next().route());
  }
}
