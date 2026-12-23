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

import io.vertx.router.path.pattern.BooleanParam;
import io.vertx.router.path.pattern.IntegerParam;
import io.vertx.router.path.pattern.Literal;
import io.vertx.router.path.pattern.NumberParam;
import io.vertx.router.path.pattern.Param;
import io.vertx.router.path.pattern.Part;
import io.vertx.router.path.pattern.PathPattern;
import io.vertx.router.path.pattern.Segment;
import io.vertx.router.path.pattern.TextParam;
import io.vertx.router.path.pattern.UuidParam;

import java.util.ArrayList;
import java.util.List;

/**
 * The Vert.x Web path syntax, e.g. {@code /users/:id}, {@code /files/*} or {@code /items/:id::integer}.
 */
public final class VertxWebSyntax {

  private VertxWebSyntax() {
  }

  /**
   * Parse a Vert.x Web path.
   *
   * @param path the path, e.g. {@code /users/:id}
   * @return the pattern
   * @throws IllegalArgumentException when the path is not valid
   */
  public static PathPattern parse(String path) {
    if (path.isEmpty() || path.charAt(0) != '/') {
      throw new IllegalArgumentException("Path must start with /");
    }
    int length = path.length();
    PathPattern.End end;
    if (path.charAt(length - 1) == '*') {
      // only a final * is a wildcard
      end = PathPattern.End.ANY;
      length--;
    } else if (path.charAt(length - 1) == '/') {
      end = PathPattern.End.EXACT;
    } else {
      end = PathPattern.End.OPTIONAL_SLASH;
    }
    List<Segment> segments = new ArrayList<>();
    int from = 1;
    while (true) {
      int to = path.indexOf('/', from);
      if (to == -1 || to > length) {
        to = length;
      }
      segments.add(parseSegment(path, from, to));
      if (to == length) {
        break;
      }
      from = to + 1;
    }
    return new PathPattern(segments, end);
  }

  private static Segment parseSegment(String path, int from, int to) {
    List<Part> parts = new ArrayList<>();
    int pos = from;
    while (pos < to) {
      int colon = path.indexOf(':', pos);
      if (colon == -1 || colon >= to) {
        colon = to;
      }
      if (colon > pos) {
        parts.add(new Literal(path.substring(pos, colon)));
      }
      if (colon == to) {
        break;
      }
      int nameEnd = nameEnd(path, colon + 1, to);
      if (nameEnd == colon + 1) {
        throw new IllegalArgumentException("path param does not follow the variable naming rules: " + path);
      }
      String name = path.substring(colon + 1, nameEnd);
      pos = nameEnd;
      String type = null;
      if (path.startsWith("::", nameEnd)) {
        int typeEnd = nameEnd(path, nameEnd + 2, to);
        if (typeEnd > nameEnd + 2) {
          type = path.substring(nameEnd + 2, typeEnd);
          pos = typeEnd;
        }
      }
      parts.add(param(name, type));
    }
    return new Segment(parts);
  }

  // Params are always greedy
  private static Param param(String name, String type) {
    if (type == null) {
      return new TextParam(name, true);
    }
    switch (type) {
      case "integer":
        return new IntegerParam(name, true);
      case "number":
        return new NumberParam(name, true);
      case "boolean":
        return new BooleanParam(name, true);
      case "uuid":
        return new UuidParam(name, true);
      default:
        throw new IllegalArgumentException("Unknown path parameter type: " + type + ". Known types: [integer, number, boolean, uuid]");
    }
  }

  // The end of the name starting at the given position: letters, digits and _
  private static int nameEnd(String path, int from, int to) {
    int pos = from;
    while (pos < to) {
      char c = path.charAt(pos);
      if ((c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '_') {
        pos++;
      } else {
        break;
      }
    }
    return pos;
  }
}
