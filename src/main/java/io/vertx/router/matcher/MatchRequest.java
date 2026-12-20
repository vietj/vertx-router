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
 * A request made to a routing: what a routing is asked to find the routes for, which is a path.
 * <p>
 * It is the reading side of what a routing does, {@link MatchResponse} is the writing side.
 */
public interface MatchRequest {

  /**
   * @return the path that the routes match, {@code null} when the request has no path
   * @throws IllegalArgumentException when the path of the request is not valid
   */
  String path();

}
