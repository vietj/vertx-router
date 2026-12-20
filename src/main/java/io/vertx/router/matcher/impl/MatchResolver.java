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

import io.vertx.router.matcher.MatchRequest;

/**
 * Finds, among some of the routes of a router, those whose path matches the path of a request. A routing is made of
 * resolvers, how a resolver finds its routes is its own business. It does not change and is used by the requests
 * concurrently.
 */
public interface MatchResolver {

  /**
   * Resolve a request.
   *
   * @return what iterates the routes of this resolver for the request, nothing is searched yet
   */
  MatchIterator resolve(MatchRequest request);

}
