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


/**
 * Iterates the routes of a {@link MatchResolver} for a request, in the order of the routes. It starts before the first
 * route, and {@link #next()} moves it to the next route while {@link #hasNext()} says there is one. The route it is
 * on is the current route.
 * <p>
 * The routes it iterates are those that can match: {@link #match()} says whether the current route does.
 */
public interface MatchIterator {

  /**
   * @return whether there is a route after the current one
   * @throws IllegalArgumentException when the path of the request is not valid
   */
  boolean hasNext();

  /**
   * Move to the next route. To call when {@link #hasNext()} is {@code true}.
   */
  void next();

  /**
   * @return the index of the current route among the routes of the router, or -1 when the iterator is not on a
   *         route yet
   */
  int index();

  /**
   * Match the current route. This does not move: calling it again gives the same result.
   *
   * @return what the match gives, or {@code null} when the path does not match. It is valid until {@link #next()}
   *         is called
   * @throws IllegalArgumentException when the path of the request is not valid
   */
  PathMatch match();

}
