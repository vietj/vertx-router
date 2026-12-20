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
 * A param capturing an integer or decimal number: an optional {@code -}, one or more digits, optionally
 * followed by a {@code .} and one or more digits.
 */
public final class NumberParam extends Param {

  public NumberParam(String name, boolean greedy) {
    super(name, greedy);
  }
}
