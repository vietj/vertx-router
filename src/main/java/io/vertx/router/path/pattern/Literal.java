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
 * A part matching an exact text.
 */
public final class Literal extends Part {

  private final String value;

  /**
   * @param value the text to match, not empty and without {@code /}
   */
  public Literal(String value) {
    if (value.isEmpty()) {
      throw new IllegalArgumentException("A literal cannot be empty");
    }
    if (value.indexOf('/') != -1) {
      throw new IllegalArgumentException("A literal cannot contain a /: " + value);
    }
    this.value = value;
  }

  public String value() {
    return value;
  }

  @Override
  public boolean equals(Object obj) {
    return obj instanceof Literal && ((Literal) obj).value.equals(value);
  }

  @Override
  public int hashCode() {
    return value.hashCode();
  }
}
