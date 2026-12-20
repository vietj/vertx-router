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
 * A path param of a route with a regex: a {@link PathParam}, and the group of the regex that gives its value. The group is
 * designated by its name, or by its index.
 */
public final class RegexParam extends PathParam {

  /**
   * @param name the name of the path param
   * @param group the name of the group in the regex
   */
  public static RegexParam of(String name, String group) {
    return new RegexParam(name, group, -1);
  }

  /**
   * @param name the name of the path param
   * @param index the index of the group in the regex, the first group is at 0
   */
  public static RegexParam of(String name, int index) {
    return new RegexParam(name, null, index);
  }

  private final String group;
  private final int index;

  private RegexParam(String name, String group, int index) {
    super(name);
    this.group = group;
    this.index = index;
  }

  /**
   * @return the name of the group in the regex, {@code null} when the group is designated by its index
   */
  public String group() {
    return group;
  }

  /**
   * @return the index of the group in the regex when it has no name here, the first group is at 0
   */
  public int index() {
    return index;
  }
}
