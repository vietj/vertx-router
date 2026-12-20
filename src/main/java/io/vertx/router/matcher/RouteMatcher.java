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

import java.util.Iterator;

/**
 * How a router finds the routes of a request: which routes to try, in which order, and whether the path of the
 * request matches the path of a route. The other conditions of a route (its handlers, whether it is enabled, the
 * method, the headers) are not part of it.
 * <p>
 * A routing is built from the routes of a router and does not change. It holds what is compiled from the paths of
 * the routes.
 *
 * @param <R> what a route is for who builds the routing: a match gives it back
 */
public interface RouteMatcher<R> {

  /**
   * @param request the request made to this routing
   * @return the routes whose path matches the path of the request, in order. They are searched as the iterator is
   *         consumed, and the iterator throws an {@code IllegalArgumentException} when the path of the request is
   *         not valid. It is used by a single request
   */
  Iterator<RouteMatch<R>> matches(MatchRequest request);
}
