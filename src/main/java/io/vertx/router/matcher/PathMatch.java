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
 * What the match of the path of a request with the path of a route gives: the rest of the path and the path params.
 */
public interface PathMatch {

  /**
   * Gives nothing: the match of a route without a path.
   */
  PathMatch NOTHING = response -> {
  };

  /**
   * Gives no rest and no path param: the match of a path that has no final {@code *} and declares no param.
   */
  PathMatch EXACT = response -> response.rest(null, -1, false);

  /**
   * Write what the match gives.
   */
  void update(MatchResponse response);

  /**
   * @param path the path that was matched
   * @param rest the index in the path where the rest starts, as for {@link #rest(MatchResponse, String, int)}
   * @return what gives the rest of the path, and no path param
   */
  static PathMatch of(String path, int rest) {
    return rest == -1 ? EXACT : response -> rest(response, path, rest);
  }

  /**
   * Write the rest of a path.
   *
   * @param path the path that was matched
   * @param rest the index in the path where the rest starts, or -1 when there is no rest. The index is one more
   *             than the length of the path when the path misses the final slash of the path of the route
   */
  static void rest(MatchResponse response, String path, int rest) {
    if (rest > path.length()) {
      // the path misses the final slash
      response.rest(path, path.length(), true);
    } else {
      response.rest(path, rest, false);
    }
  }
}
