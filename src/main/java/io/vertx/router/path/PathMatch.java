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
package io.vertx.router.path;

/**
 * The match of a path by a pattern. A match is immutable.
 */
public interface PathMatch {

  /**
   * @return the index of the pattern
   */
  int index();

  /**
   * @param name the name of a param of the pattern
   * @return the text captured by the param, as it is in the path, or {@code null} when the pattern
   *         does not have this param
   */
  String param(String name);

  /**
   * @return the index in the path of what remains after a pattern that ends with any, or {@code -1} when
   *         there is no such thing
   */
  int restIndex();

  /**
   * @return what remains of the path after a pattern that ends with any, possibly empty, or {@code null}
   *         when there is no such thing
   */
  String rest();

}
