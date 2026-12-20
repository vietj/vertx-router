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

public final class PathMatchImpl implements PathMatch {

  private final Entry entry;
  private final String path;
  // The start and end index in the path of each param of the pattern
  private final int[] captures;
  private final int restIndex;

  PathMatchImpl(Entry entry, String path, int[] captures, int restIndex) {
    this.entry = entry;
    this.path = path;
    this.captures = captures;
    this.restIndex = restIndex;
  }

  @Override
  public int index() {
    return entry.index;
  }

  @Override
  public String param(String name) {
    String[] names = entry.paramNames;
    for (int i = 0; i < names.length; i++) {
      if (names[i].equals(name)) {
        return path.substring(captures[2 * i], captures[2 * i + 1]);
      }
    }
    return null;
  }

  @Override
  public int restIndex() {
    return restIndex;
  }

  @Override
  public String rest() {
    return restIndex == -1 ? null : path.substring(restIndex);
  }
}
