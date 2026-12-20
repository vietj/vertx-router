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

import io.vertx.router.path.PathMatcher;
import io.vertx.router.path.pattern.Literal;
import io.vertx.router.path.pattern.Param;
import io.vertx.router.path.pattern.Part;
import io.vertx.router.path.pattern.PathPattern;
import io.vertx.router.path.pattern.Segment;

import java.util.ArrayList;
import java.util.List;

public final class PathMatcherBuilder implements PathMatcher.Builder {

  private final List<PathPattern> patterns = new ArrayList<>();

  @Override
  public PathMatcher.Builder add(PathPattern pattern) {
    if (pattern == null) {
      throw new NullPointerException();
    }
    patterns.add(pattern);
    return this;
  }

  @Override
  public PathMatcher build() {
    Node root = new Node();
    int maxParams = 0;
    int maxSegments = 0;
    for (int index = 0; index < patterns.size(); index++) {
      PathPattern pattern = patterns.get(index);
      List<String> names = new ArrayList<>();
      for (Segment segment : pattern.segments()) {
        for (Part part : segment.parts()) {
          if (part instanceof Param) {
            names.add(((Param) part).name());
          }
        }
      }
      maxParams = Math.max(maxParams, names.size());
      maxSegments = Math.max(maxSegments, pattern.segments().size());
      insert(root, pattern, new Entry(index, names.toArray(new String[0])));
    }
    return new PathMatcherImpl(root, maxParams, maxSegments);
  }

  private static void insert(Node root, PathPattern pattern, Entry entry) {
    List<Segment> segments = pattern.segments();
    Node node = root;
    // A pattern that ends with any is attached to the node preceding its last segment
    int length = pattern.end() == PathPattern.End.ANY ? segments.size() - 1 : segments.size();
    for (int i = 0; i < length; i++) {
      node = child(node, segments.get(i).parts());
    }
    switch (pattern.end()) {
      case EXACT:
        node.items.add(new Node.End(entry, false));
        break;
      case OPTIONAL_SLASH:
        node.items.add(new Node.End(entry, true));
        break;
      case ANY:
        node.items.add(new Node.Any(segments.get(length).parts(), entry));
        break;
    }
  }

  // The child of the node for the segment: only the last item of the node is shared, to keep the items in
  // the order of the pattern indexes
  private static Node child(Node node, List<Part> parts) {
    Node.Item last = node.lastItem();
    String literal = literal(parts);
    if (literal != null) {
      Node.Literals literals;
      if (last instanceof Node.Literals) {
        literals = (Node.Literals) last;
      } else {
        literals = new Node.Literals();
        node.items.add(literals);
      }
      return literals.children.computeIfAbsent(literal, k -> new Node());
    }
    if (last instanceof Node.Edge && ((Node.Edge) last).parts.equals(parts)) {
      return ((Node.Edge) last).child;
    }
    Node.Edge edge = new Node.Edge(parts);
    node.items.add(edge);
    return edge.child;
  }

  // The text of a segment made of literals only, null otherwise
  private static String literal(List<Part> parts) {
    StringBuilder sb = new StringBuilder();
    for (Part part : parts) {
      if (part instanceof Literal) {
        sb.append(((Literal) part).value());
      } else {
        return null;
      }
    }
    return sb.toString();
  }
}
