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
import io.vertx.router.matcher.RouteMatch;
import io.vertx.router.matcher.RouteMatcher;
import io.vertx.router.matcher.MatchRequest;
import io.vertx.router.matcher.MatchResponse;


import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * A routing made of resolvers: the routes are found by {@link MatchResolver}s, and their matches are given in
 * the order of the routes.
 */
public final class DefaultRouteMatcher<R> implements RouteMatcher<R> {

  // The routes, in order
  private final Object[] routes;
  // What finds the routes: each route is found by one of them
  private final MatchResolver[] resolvers;

  public DefaultRouteMatcher(Object[] routes, MatchResolver[] resolvers) {
    this.routes = routes;
    this.resolvers = resolvers;
  }

  @Override
  public Iterator<RouteMatch<R>> matches(MatchRequest request) {
    MatchIterator[] iterators = new MatchIterator[resolvers.length];
    for (int i = 0; i < resolvers.length; i++) {
      MatchIterator iterator = resolvers[i].resolve(request);
      if (iterator.hasNext()) {
        iterator.next();
        iterators[i] = iterator;
      }
    }
    return new RouteMatchIterator(iterators);
  }

  /**
   * The matches of a request. It is also the match it gives: no object is created for a match.
   */
  private final class RouteMatchIterator implements Iterator<RouteMatch<R>>, RouteMatch<R> {

    // The iterator of each resolver, on a route: null when it has no more routes
    private final MatchIterator[] iterators;
    // Which iterator is on the current match, -1 when there is none
    private int current = -1;
    // The route of the current match and what it gives
    private R route;
    private PathMatch match;
    // Whether the current match was not given yet
    private boolean pending;

    RouteMatchIterator(MatchIterator[] iterators) {
      this.iterators = iterators;
    }

    @Override
    @SuppressWarnings("unchecked")
    public boolean hasNext() {
      if (pending) {
        return true;
      }
      if (current != -1) {
        // leave the current match
        move(current);
        current = -1;
      }
      while (true) {
        // the iterator that is on the first route
        int first = -1;
        for (int i = 0; i < iterators.length; i++) {
          if (iterators[i] != null && (first == -1 || iterators[i].index() < iterators[first].index())) {
            first = i;
          }
        }
        if (first == -1) {
          return false;
        }
        MatchIterator iterator = iterators[first];
        PathMatch match = iterator.match();
        if (match != null) {
          this.current = first;
          this.route = (R) routes[iterator.index()];
          this.match = match;
          this.pending = true;
          return true;
        }
        move(first);
      }
    }

    private void move(int i) {
      MatchIterator iterator = iterators[i];
      if (iterator.hasNext()) {
        iterator.next();
      } else {
        iterators[i] = null;
      }
    }

    @Override
    public RouteMatch<R> next() {
      if (!hasNext()) {
        throw new NoSuchElementException();
      }
      pending = false;
      return this;
    }

    @Override
    public R route() {
      return route;
    }

    @Override
    public void update(MatchResponse response) {
      match.update(response);
    }
  }
}
