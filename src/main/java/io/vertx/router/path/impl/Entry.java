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

/**
 * A pattern added to a matcher.
 */
final class Entry {

  // The index of the pattern
  final int index;
  // The names of the params, in the order of the pattern
  final String[] paramNames;

  Entry(int index, String[] paramNames) {
    this.index = index;
    this.paramNames = paramNames;
  }
}
