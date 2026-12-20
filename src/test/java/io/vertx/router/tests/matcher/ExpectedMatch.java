/*
 * Copyright 2026 Red Hat, Inc.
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

import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * What a match of a routing gives, to say what is expected of a routing: the route, its path params and the rest
 * of the path.
 * <pre>
 * route(0)                                  the first route matches, it gives nothing else
 * route(2).param("id", "42")                the third route matches, the path param id is 42
 * route(1).rest("a/b")                      the second route matches, what remains of the path is a/b
 * route(1).param("id", "42").rest("a/b")    both
 * route(1).missingSlash()                   the second route matches a path that stops before its final slash
 * </pre>
 */
public final class ExpectedMatch {

  /**
   * @param index the position of the route among the routes of the router, the first route is at 0
   * @return the match of this route, that gives no path param and no rest
   */
  public static ExpectedMatch route(int index) {
    return new ExpectedMatch(index);
  }

  private final int index;
  // Sorted by name
  private final Map<String, String> params = new TreeMap<>();
  // null when there is no rest
  private String rest;
  private boolean missingSlash;

  private ExpectedMatch(int index) {
    this.index = index;
  }

  /**
   * The match gives a path param.
   *
   * @param value the value as it is in the path, not decoded
   */
  public ExpectedMatch param(String name, String value) {
    params.put(name, value);
    return this;
  }

  /**
   * The path of the route has a final {@code *}, the match gives what remains of the path.
   *
   * @param rest the rest of the path, that can be empty
   */
  public ExpectedMatch rest(String rest) {
    this.rest = rest;
    return this;
  }

  /**
   * The path of the route ends with {@code /*} and the path of the request stops before this slash, for instance
   * {@code /files/*} and {@code /files}: the route matches, and there is no rest to take from the path.
   */
  public ExpectedMatch missingSlash() {
    this.missingSlash = true;
    return this;
  }

  @Override
  public boolean equals(Object obj) {
    if (!(obj instanceof ExpectedMatch)) {
      return false;
    }
    ExpectedMatch that = (ExpectedMatch) obj;
    return index == that.index && params.equals(that.params) && Objects.equals(rest, that.rest)
      && missingSlash == that.missingSlash;
  }

  @Override
  public int hashCode() {
    return Objects.hash(index, params, rest, missingSlash);
  }

  /**
   * @return this match as it is written in a test
   */
  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder("route(").append(index).append(')');
    params.forEach((name, value) -> sb.append(".param(\"").append(name).append("\", \"").append(value).append("\")"));
    if (rest != null) {
      sb.append(".rest(\"").append(rest).append("\")");
    }
    if (missingSlash) {
      sb.append(".missingSlash()");
    }
    return sb.toString();
  }
}
