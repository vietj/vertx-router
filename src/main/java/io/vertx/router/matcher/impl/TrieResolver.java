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
package io.vertx.router.matcher.impl;

import io.vertx.router.matcher.PathMatch;
import io.vertx.router.matcher.PathParam;
import io.vertx.router.matcher.MatchRequest;
import io.vertx.router.matcher.MatchResponse;
import io.vertx.router.path.pattern.Param;
import io.vertx.router.path.pattern.Part;
import io.vertx.router.path.pattern.PathPattern;
import io.vertx.router.path.pattern.Segment;
import io.vertx.router.path.VertxWebSyntax;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

/**
 * A path matcher of vertx-router, which is a trie, and the routes it finds.
 */
public final class TrieResolver implements MatchResolver {

  private final io.vertx.router.path.PathMatcher matcher;
  // The route of each pattern of the matcher, in order
  private final TrieRoute[] routes;

  private TrieResolver(TrieRoute[] routes) {
    io.vertx.router.path.PathMatcher.Builder builder = io.vertx.router.path.PathMatcher.builder();
    for (TrieRoute route : routes) {
      builder.add(route.pattern);
    }
    this.matcher = builder.build();
    this.routes = routes;
  }

  /**
   * Builds a trie from the paths of routes.
   */
  public static final class Builder {

    private final List<TrieRoute> routes = new ArrayList<>();

    /**
     * @param position the position of the route among the routes of the router: the routes are added in order
     * @throws IllegalArgumentException when the path is not valid
     */
    public void add(int position, String path) {
      routes.add(new TrieRoute(position, VertxWebSyntax.parse(path)));
    }

    public boolean isEmpty() {
      return routes.isEmpty();
    }

    public TrieResolver build() {
      return new TrieResolver(routes.toArray(new TrieRoute[0]));
    }
  }

  /**
   * A route of the trie: what is kept of its path.
   */
  private static final class TrieRoute {

    // The position of the route
    final int position;
    final PathPattern pattern;
    // Whether the path has no final *
    final boolean exact;
    // The params that the path declares, in order
    final PathParam[] params;

    TrieRoute(int position, PathPattern pattern) {
      List<PathParam> params = new ArrayList<>();
      for (Segment segment : pattern.segments()) {
        for (Part part : segment.parts()) {
          if (part instanceof Param) {
            params.add(PathParam.of(((Param) part).name()));
          }
        }
      }
      this.position = position;
      this.pattern = pattern;
      this.exact = pattern.end() != PathPattern.End.ANY;
      this.params = params.toArray(new PathParam[0]);
    }
  }

  @Override
  public MatchIterator resolve(MatchRequest request) {
    return new Search(request);
  }

  /**
   * The routes of the trie for a request. It is also what the match of its current route gives: no object is
   * created for a match.
   * <p>
   * The first route it iterates is the first route of the trie, whether it matches or not: the path of the
   * request is given to the path matcher when this route is matched, or left. The routes after it are those the
   * path matcher finds.
   */
  private final class Search implements MatchIterator, PathMatch {

    private final MatchRequest request;
    // Whether the iterator is on a route
    private boolean started;
    // What the path matcher finds, null as long as the path of the request was not given to it
    private Iterator<io.vertx.router.path.PathMatch> matches;
    // The path given to the matcher
    private String path;
    // What the path matcher found for the current route, null when it does not match
    private io.vertx.router.path.PathMatch found;
    // What the path matcher found after it, null when there are no more
    private io.vertx.router.path.PathMatch ahead;

    Search(MatchRequest request) {
      this.request = request;
    }

    @Override
    public boolean hasNext() {
      if (!started) {
        return routes.length > 0;
      }
      find();
      return ahead != null;
    }

    @Override
    public void next() {
      if (!started) {
        started = true;
      } else {
        find();
        found = ahead;
        ahead = following();
      }
    }

    @Override
    public int index() {
      if (!started) {
        return -1;
      }
      return found != null ? routes[found.index()].position : routes[0].position;
    }

    @Override
    public PathMatch match() {
      find();
      return found != null ? this : null;
    }

    @Override
    public void update(MatchResponse response) {
      TrieRoute route = routes[found.index()];
      // the path matcher gives no index when the path misses the final slash
      int rest = route.exact ? -1 : found.restIndex() == -1 ? path.length() + 1 : found.restIndex();
      PathMatch.rest(response, path, rest);
      for (PathParam param : route.params) {
        response.param(param, found.param(param.name()));
      }
    }

    private void find() {
      if (matches == null) {
        path = request.path();
        // a request can have no path
        matches = path != null ? matcher.match(path) : Collections.emptyIterator();
        ahead = following();
        if (ahead != null && ahead.index() == 0) {
          // the first route of the trie matches
          found = ahead;
          ahead = following();
        }
      }
    }

    private io.vertx.router.path.PathMatch following() {
      return matches.hasNext() ? matches.next() : null;
    }
  }
}
