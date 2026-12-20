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
 * The response of a routing to a {@link MatchRequest}: what the match of the path of a route gives, which is the
 * rest of the path and the path params. A {@link RouteMatch} writes them to it.
 * <p>
 * A routing only finds what matches: what becomes of it (decoding, the params of the request, the {@code *} path
 * param) is left to the implementation.
 */
public interface MatchResponse {

  /**
   * Set what remains of the path of the request after what the path of the route matched. It is called once for
   * the route that matches, when the route has a path.
   *
   * @param path the path that was matched
   * @param restIndex the index in the path where the rest starts, or -1 when the path of the route has no final
   *                  {@code *} and there is no rest
   * @param missingSlash whether the path of the route ends with {@code /*} and the path that was matched stops
   *                     before this slash: there is nothing after {@code restIndex}
   */
  void rest(String path, int restIndex, boolean missingSlash);

  /**
   * Set a path param of the route that matches. It is called for each param of the path of the route.
   *
   * @param param the param: for a route with a regex, the {@link RegexParam} the route was added with
   * @param value the value as it is in the path, not decoded
   */
  void param(PathParam param, String value);

}
