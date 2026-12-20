/*
 * Copyright (c) 2011-2026 Contributors to the Eclipse Foundation
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0, or the Apache License, Version 2.0
 * which is available at https://www.apache.org/licenses/LICENSE-2.0.
 *
 * SPDX-License-Identifier: EPL-2.0 OR Apache-2.0
 */
package io.vertx.router.path.pattern;

/**
 * A part capturing a named value: one or more characters of a path segment.
 * <p>
 * Each kind of param is a subclass, the kind tells which text the param captures.
 */
public abstract class Param extends Part {

  private final String name;
  private final boolean greedy;

  // The set of params is closed for now
  Param(String name, boolean greedy) {
    if (name.isEmpty()) {
      throw new IllegalArgumentException("A param name cannot be empty");
    }
    this.name = name;
    this.greedy = greedy;
  }

  public String name() {
    return name;
  }

  /**
   * @return whether the param captures as much of its segment as it can ({@code true}) or as little as it
   *         can ({@code false}), when the other parts of the segment leave a choice
   */
  public boolean greedy() {
    return greedy;
  }

  @Override
  public boolean equals(Object obj) {
    if (obj == null || obj.getClass() != getClass()) {
      return false;
    }
    Param that = (Param) obj;
    return name.equals(that.name) && greedy == that.greedy;
  }

  @Override
  public int hashCode() {
    return 31 * (31 * getClass().hashCode() + name.hashCode()) + Boolean.hashCode(greedy);
  }
}
