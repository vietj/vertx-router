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

import io.vertx.router.path.impl.UrlPatternSyntax;
import io.vertx.router.path.impl.VertxWebSyntax;
import io.vertx.router.path.pattern.PathPattern;

import java.util.List;

/**
 * How a path is written: a syntax gives the pattern of a path.
 */
public enum PathSyntax {

  /**
   * The Vert.x Web path syntax, e.g. {@code /users/:id} or {@code /files/*}.
   */
  VERTX_WEB {
    @Override
    public PathPattern parse(String path) {
      return VertxWebSyntax.parse(path);
    }
  },

  /**
   * The pathname syntax of the <a href="https://urlpattern.spec.whatwg.org/">URL Pattern standard</a>, e.g.
   * {@code /users/:id}. A pathname that is not exactly one pattern is not valid: one with an optional group,
   * a regex, a wildcard or a repetition.
   */
  URL_PATTERN {
    @Override
    public PathPattern parse(String path) {
      List<PathPattern> patterns = UrlPatternSyntax.parse(path).patterns();
      if (patterns.size() != 1) {
        throw new IllegalArgumentException("Not a single pattern: " + path);
      }
      return patterns.get(0);
    }
  };

  /**
   * @return the pattern of a path
   * @throws IllegalArgumentException when the path is not valid
   */
  public abstract PathPattern parse(String path);
}
