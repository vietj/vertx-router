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

import io.vertx.router.path.impl.PathMatcherBuilder;
import io.vertx.router.path.pattern.PathPattern;

import java.util.Iterator;

/**
 * Matches a path against patterns.
 * <p>
 * A matcher is immutable, it is built from patterns. A pattern is identified by its index: the number of
 * patterns added to the builder before it.
 */
public interface PathMatcher {

  /**
   * @return a builder of matcher
   */
  static Builder builder() {
    return new PathMatcherBuilder();
  }

  /**
   * Match a path. The path is matched as it is: it is not normalized nor decoded.
   *
   * @param path the path
   * @return the matches, in the order of the pattern indexes, the next match is computed when it is asked
   */
  Iterator<PathMatch> match(String path);

  /**
   * A builder of matcher.
   */
  interface Builder {

    /**
     * Add a pattern, its index is the number of patterns added before it: {@code 0} for the first
     * pattern, {@code 1} for the second, etc.
     *
     * @param pattern the pattern
     * @return this builder
     */
    Builder add(PathPattern pattern);

    /**
     * @return the matcher
     */
    PathMatcher build();

  }
}
