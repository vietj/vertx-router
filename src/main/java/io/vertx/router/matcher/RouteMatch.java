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

/**
 * A route whose path matches the path of a request: what a {@link RouteMatcher} gives for a {@link MatchRequest}.
 * <p>
 * A match is valid until the next match is asked: a routing can give the same object for each match of a request.
 */
public interface RouteMatch<R> {

  /**
   * @return the route, as it was given when the routing was built
   */
  R route();

  /**
   * Write what the match of the path gives: the rest of the path and the path params.
   *
   * @param response the response to write the match to
   */
  void update(MatchResponse response);

}
