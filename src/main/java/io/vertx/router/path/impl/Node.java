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

import io.vertx.router.path.pattern.Param;
import io.vertx.router.path.pattern.Part;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A node of the trie, there is one level of nodes per path segment.
 * <p>
 * The items of a node are in the order of the pattern indexes: the patterns of an item have a lower index
 * than the patterns of the next item. A walk of the trie that follows the items in order finds the
 * patterns in the order of their indexes.
 * <p>
 * To keep this order, a pattern added to the trie only shares the last item of a node, otherwise it gets
 * a new item.
 */
final class Node {

  /**
   * An item of a node.
   */
  abstract static class Item {
  }

  /**
   * A pattern that ends at the node.
   */
  static final class End extends Item {

    final Entry entry;
    // Whether the pattern also matches an extra trailing slash
    final boolean optionalSlash;

    End(Entry entry, boolean optionalSlash) {
      this.entry = entry;
      this.optionalSlash = optionalSlash;
    }
  }

  /**
   * A pattern that ends with any, attached to the node preceding its last segment.
   */
  static final class Any extends Item {

    // The parts of the last segment, possibly none
    final List<Part> parts;
    final Entry entry;

    Any(List<Part> parts, Entry entry) {
      this.parts = parts;
      this.entry = entry;
    }
  }

  /**
   * The children for segments made of a literal, the empty segment is the empty literal. A path segment
   * matches one literal at most, so the order of these children does not matter.
   */
  static final class Literals extends Item {

    final Map<String, Node> children = new HashMap<>();

  }

  /**
   * A child for a segment that has params.
   */
  static final class Edge extends Item {

    final List<Part> parts;
    // The number of params among the parts
    final int params;
    final Node child = new Node();

    Edge(List<Part> parts) {
      int params = 0;
      for (Part part : parts) {
        if (part instanceof Param) {
          params++;
        }
      }
      this.parts = parts;
      this.params = params;
    }
  }

  final List<Item> items = new ArrayList<>();

  Item lastItem() {
    return items.isEmpty() ? null : items.get(items.size() - 1);
  }
}
