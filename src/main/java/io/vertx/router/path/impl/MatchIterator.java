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

import java.util.Arrays;
import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * Iterates the matches of a path: a walk of the trie that stops when a pattern matches, and resumes when
 * the next match is asked.
 * <p>
 * The walk follows the items of the nodes in order, so it finds the patterns in the order of their
 * indexes. The iterator keeps the nodes it is walking in a stack, there is one node per path segment.
 */
final class MatchIterator implements Iterator<PathMatch> {

  /**
   * A node being walked.
   */
  private static final class Frame {

    Node node;
    // The next item of the node
    int item;
    // The start and the end of the path segment to match against the node, -1 when the path has no more segment
    int start;
    int end;
    // The number of params captured before the node
    int count;

  }

  private final String path;
  // The start and end of the params captured during the walk
  private final int[] captures;
  // The nodes being walked, a frame is created the first time its level is reached and is reused after
  private final Frame[] stack;
  // The top of the stack, -1 when the walk is over
  private int top = -1;
  private PathMatch next;

  MatchIterator(Node root, String path, int maxParams, int maxSegments) {
    this.path = path;
    this.captures = new int[2 * maxParams];
    this.stack = new Frame[maxSegments + 1];
    if (!path.isEmpty() && path.charAt(0) == '/') {
      push(root, 1, 0);
    }
  }

  @Override
  public boolean hasNext() {
    if (next == null) {
      next = findNext();
    }
    return next != null;
  }

  @Override
  public PathMatch next() {
    if (!hasNext()) {
      throw new NoSuchElementException();
    }
    PathMatch match = next;
    next = null;
    return match;
  }

  /**
   * Walk a node.
   *
   * @param start the start of the path segment to match against the node, or {@code -1} when the path has
   *              no more segment
   * @param count the number of params captured so far
   */
  private void push(Node node, int start, int count) {
    int end = -1;
    if (start != -1) {
      end = path.indexOf('/', start);
      if (end == -1) {
        end = path.length();
      }
    }
    Frame frame = stack[++top];
    if (frame == null) {
      frame = stack[top] = new Frame();
    }
    frame.node = node;
    frame.item = 0;
    frame.start = start;
    frame.end = end;
    frame.count = count;
  }

  private PathMatch findNext() {
    while (top >= 0) {
      Frame frame = stack[top];
      if (frame.item == frame.node.items.size()) {
        // Done with this node
        top--;
        continue;
      }
      Node.Item item = frame.node.items.get(frame.item++);
      int start = frame.start;
      int end = frame.end;
      int count = frame.count;
      if (start == -1) {
        if (item instanceof Node.End) {
          return match(((Node.End) item).entry, -1);
        } else if (item instanceof Node.Any) {
          Node.Any any = (Node.Any) item;
          if (any.parts.isEmpty()) {
            // The path misses the last empty segment of the pattern
            return match(any.entry, -1);
          }
        }
        continue;
      }
      boolean last = end == path.length();
      int following = last ? -1 : end + 1;
      if (item instanceof Node.Literals) {
        Node child = ((Node.Literals) item).children.get(path.substring(start, end));
        if (child != null) {
          push(child, following, count);
        }
      } else if (item instanceof Node.Edge) {
        Node.Edge edge = (Node.Edge) item;
        if (SegmentMatcher.match(edge.parts, path, start, end, true, captures, 2 * count) != -1) {
          push(edge.child, following, count + edge.params);
        }
      } else if (item instanceof Node.Any) {
        Node.Any any = (Node.Any) item;
        int rest = SegmentMatcher.match(any.parts, path, start, end, false, captures, 2 * count);
        if (rest != -1) {
          return match(any.entry, rest);
        }
      } else {
        Node.End pattern = (Node.End) item;
        // The extra trailing slash
        if (pattern.optionalSlash && last && start == end) {
          return match(pattern.entry, -1);
        }
      }
    }
    return null;
  }

  // The pattern matches
  private PathMatch match(Entry entry, int rest) {
    return new PathMatchImpl(entry, path, Arrays.copyOf(captures, 2 * entry.paramNames.length), rest);
  }
}
