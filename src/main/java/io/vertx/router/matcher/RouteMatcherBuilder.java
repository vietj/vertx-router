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
package io.vertx.router.matcher;

import io.vertx.router.matcher.impl.DefaultRouteMatcher;
import io.vertx.router.matcher.impl.MatchResolver;
import io.vertx.router.matcher.impl.RegexPathMatcher;
import io.vertx.router.matcher.impl.SequentialMatchResolver;
import io.vertx.router.matcher.impl.TrieResolver;
import io.vertx.router.path.PathSyntax;
import io.vertx.router.path.pattern.PathPattern;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Builds the routing of the routes of a router: the routes are added in order, each with how its path is matched.
 * <ul>
 *   <li>{@link #add(Object)}: a route without a path, that matches any request</li>
 *   <li>{@link #addPath(Object, String)}: a route with a path, matched with the other paths by a trie</li>
 *   <li>{@link #addRegex(Object, String, List)}: a route with a regex, matched as provided</li>
 *   <li>{@link #add(Object, PathMatcher)}: a route with its own matcher</li>
 * </ul>
 * A route is validated when it is added.
 *
 * @param <R> what a route is for who builds the routing: a match gives it back
 */
public final class RouteMatcherBuilder<R> {

  // The routes, in order
  private final List<R> routes = new ArrayList<>();
  // The routes tried one after the other, each with its matcher: a route without a path has none
  private final SortedMap<Integer, PathMatcher> matchers = new TreeMap<>();
  // The routes matched together
  private final TrieResolver.Builder trie = new TrieResolver.Builder();

  /**
   * Add a route without a path.
   */
  public RouteMatcherBuilder<R> add(R route) {
    matchers.put(routes.size(), null);
    routes.add(route);
    return this;
  }

  /**
   * Add a route with a path in the Vert.x Web syntax.
   *
   * @throws IllegalArgumentException when the path is not valid
   */
  public RouteMatcherBuilder<R> addPath(R route, String path) {
    return addPath(route, path, PathSyntax.VERTX_WEB);
  }

  /**
   * Add a route with a path.
   *
   * @param syntax how the path is written
   * @throws IllegalArgumentException when the path is not valid
   */
  public RouteMatcherBuilder<R> addPath(R route, String path, PathSyntax syntax) {
    return addPath(route, syntax.parse(path));
  }

  /**
   * Add a route with the pattern of its path.
   */
  public RouteMatcherBuilder<R> addPath(R route, PathPattern pattern) {
    trie.add(routes.size(), pattern);
    routes.add(route);
    return this;
  }

  /**
   * Add a route with a regex, that takes the whole path.
   *
   * @param params the path params of the route, that the groups of the regex give
   * @throws IllegalArgumentException when the regex is not valid, or when it does not have the group of a param
   */
  public RouteMatcherBuilder<R> addRegex(R route, String regex, List<RegexParam> params) {
    return add(route, new RegexPathMatcher(regex, params));
  }

  /**
   * Add a route that is matched on its own.
   *
   * @param matcher what matches the path of the route
   */
  public RouteMatcherBuilder<R> add(R route, PathMatcher matcher) {
    matchers.put(routes.size(), Objects.requireNonNull(matcher));
    routes.add(route);
    return this;
  }

  /**
   * @return the routing of the routes that were added
   */
  public RouteMatcher<R> build() {
    List<MatchResolver> resolvers = new ArrayList<>();
    if (!matchers.isEmpty()) {
      resolvers.add(new SequentialMatchResolver(matchers));
    }
    if (!trie.isEmpty()) {
      resolvers.add(trie.build());
    }
    return new DefaultRouteMatcher<>(routes.toArray(), resolvers.toArray(new MatchResolver[0]));
  }
}
