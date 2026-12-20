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
package io.vertx.router.path.impl;

import io.vertx.router.path.PathMatch;
import io.vertx.router.path.PathMatcher;

import java.util.Iterator;

/**
 * A matcher that interprets the trie.
 */
public final class PathMatcherImpl implements PathMatcher {

  private final Node root;
  // The highest number of params of a pattern
  private final int maxParams;
  // The highest number of segments of a pattern
  private final int maxSegments;

  PathMatcherImpl(Node root, int maxParams, int maxSegments) {
    this.root = root;
    this.maxParams = maxParams;
    this.maxSegments = maxSegments;
  }

  @Override
  public Iterator<PathMatch> match(String path) {
    return new MatchIterator(root, path, maxParams, maxSegments);
  }
}
