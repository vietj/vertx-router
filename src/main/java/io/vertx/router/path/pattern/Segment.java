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

import java.util.List;

/**
 * A path segment of a {@link PathPattern}: the parts to match, in order, between two {@code /}.
 * <p>
 * A segment without parts matches an empty path segment.
 */
public final class Segment {

  private final List<Part> parts;

  public Segment(List<Part> parts) {
    this.parts = List.copyOf(parts);
  }

  public Segment(Part... parts) {
    this(List.of(parts));
  }

  public List<Part> parts() {
    return parts;
  }

  @Override
  public boolean equals(Object obj) {
    return obj instanceof Segment && ((Segment) obj).parts.equals(parts);
  }

  @Override
  public int hashCode() {
    return parts.hashCode();
  }
}
