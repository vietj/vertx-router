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
package io.vertx.router.tests.matcher;

import io.vertx.router.matcher.RouteMatcherBuilder;

/**
 * A route of a {@link TestRouter}: how it is added to the routing.
 */
public interface TestRoute {

  /**
   * @param route what the route is for the routing: its index among the routes of the router
   * @throws IllegalArgumentException when the route is not valid
   */
  void addTo(RouteMatcherBuilder<Integer> builder, Integer route);

}
