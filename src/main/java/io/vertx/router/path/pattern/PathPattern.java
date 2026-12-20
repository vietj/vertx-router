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

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A pattern matching a path: the segments to match, in order, and how the pattern ends.
 * <p>
 * The pattern describes what follows the leading {@code /} of a path, e.g. {@code /foo/bar} has the
 * segments {@code foo} and {@code bar}, {@code /foo/} has the segment {@code foo} and an empty segment.
 */
public final class PathPattern {

  /**
   * How a pattern ends.
   */
  public enum End {

    /**
     * The path ends where the pattern ends.
     */
    EXACT,

    /**
     * The path ends where the pattern ends, or has one extra trailing {@code /}.
     */
    OPTIONAL_SLASH,

    /**
     * After the parts of the last segment, everything that remains in the path matches, {@code /} included,
     * possibly nothing. When the last segment is empty, it can be absent from the path.
     */
    ANY
  }

  private final List<Segment> segments;
  private final End end;

  /**
   * @param segments the segments, at least one
   * @param end how the pattern ends
   */
  public PathPattern(List<Segment> segments, End end) {
    if (segments.isEmpty()) {
      throw new IllegalArgumentException("A pattern has at least one segment");
    }
    if (end == null) {
      throw new NullPointerException();
    }
    Set<String> names = new HashSet<>();
    for (Segment segment : segments) {
      for (Part part : segment.parts()) {
        if (part instanceof Param && !names.add(((Param) part).name())) {
          throw new IllegalArgumentException("Cannot use the param " + ((Param) part).name() + " more than once in a pattern");
        }
      }
    }
    this.segments = List.copyOf(segments);
    this.end = end;
  }

  public List<Segment> segments() {
    return segments;
  }

  public End end() {
    return end;
  }

  @Override
  public boolean equals(Object obj) {
    if (!(obj instanceof PathPattern)) {
      return false;
    }
    PathPattern that = (PathPattern) obj;
    return segments.equals(that.segments) && end == that.end;
  }

  @Override
  public int hashCode() {
    return 31 * segments.hashCode() + end.hashCode();
  }
}
