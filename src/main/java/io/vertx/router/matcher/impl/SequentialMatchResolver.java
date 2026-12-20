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

import io.vertx.router.matcher.PathMatcher;
import io.vertx.router.matcher.PathMatch;
import io.vertx.router.matcher.MatchRequest;


import java.util.SortedMap;

/**
 * A resolver that tries its routes one after the other, each with its own {@link PathMatcher}.
 */
public final class SequentialMatchResolver implements MatchResolver {

  // The positions of the routes, in order
  private final int[] positions;
  // What matches the path of each of them, null for a route without a path: it matches any request
  private final PathMatcher[] matchers;

  /**
   * @param matchers what matches the path of each route, by the position of the route: {@code null} for a route
   *                 without a path
   */
  public SequentialMatchResolver(SortedMap<Integer, PathMatcher> matchers) {
    this.positions = matchers.keySet().stream().mapToInt(Integer::intValue).toArray();
    this.matchers = matchers.values().toArray(new PathMatcher[0]);
  }

  @Override
  public MatchIterator resolve(MatchRequest request) {
    return new MatchIterator() {

      // Where the iterator is in the positions
      private int offset = -1;

      @Override
      public boolean hasNext() {
        return offset + 1 < positions.length;
      }

      @Override
      public void next() {
        offset++;
      }

      @Override
      public int index() {
        return offset == -1 ? -1 : positions[offset];
      }

      @Override
      public PathMatch match() {
        PathMatcher matcher = matchers[offset];
        return matcher != null ? matcher.match(request) : PathMatch.NOTHING;
      }
    };
  }
}
