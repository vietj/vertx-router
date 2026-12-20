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
 * A path param of a route: what a {@link MatchResponse} is given with the value of the param.
 * <p>
 * A path param is created when the routing is built, and the same object is given for each request.
 */
public class PathParam {

  /**
   * @param name the name of the path param
   */
  public static PathParam of(String name) {
    return new PathParam(name);
  }

  private final String name;

  protected PathParam(String name) {
    this.name = name;
  }

  /**
   * @return the name of the path param
   */
  public final String name() {
    return name;
  }

  @Override
  public String toString() {
    return name;
  }
}
