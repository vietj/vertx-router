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
 * Matches the path of a request against the path of one route, on its own.
 * <p>
 * A matcher is created from what a route is configured with and holds what is compiled from it. It does not change and is used by the requests concurrently.
 */
public interface PathMatcher {

  /**
   * Match the path of a request.
   *
   * @return what the match gives, or {@code null} when the path does not match
   * @throws IllegalArgumentException when the path of the request is not valid
   */
  PathMatch match(MatchRequest request);

}
