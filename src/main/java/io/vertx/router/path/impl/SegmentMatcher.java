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
import io.vertx.router.path.pattern.TextParam;
import io.vertx.router.path.pattern.UuidParam;

import java.util.List;

/**
 * Matches the parts of a pattern segment against a path segment, in a time proportional to the length of the
 * path segment and to the size of the parts.
 * <p>
 * The parts are matched in order. A param captures at least one char: a greedy param captures as much as it
 * can, a non greedy param as little as it can, as long as the following parts match.
 * <p>
 * Whether the parts from a given part match from a given position of the path segment does not depend on what the
 * params before captured. It is computed once for each part and each position, from the last part to the first
 * one. Given that, what a param captures from a position is found without a search: the furthest or the closest
 * position among those it can capture up to, from which the following parts match.
 */
final class SegmentMatcher {

  /**
   * Match the parts against the path segment that starts at {@code start} and ends at {@code end}.
   *
   * @param parts the parts
   * @param path the path
   * @param start the start of the path segment
   * @param end the end of the path segment
   * @param whole whether the parts match the whole path segment, or only its beginning
   * @param captures where the start and end of each param is written, from {@code capturesIndex}
   * @return the index in the path where the match ends, or {@code -1} when the parts do not match
   */
  static int match(List<Part> parts, String path, int start, int end, boolean whole, int[] captures, int capturesIndex) {
    int size = parts.size();
    int params = 0;
    int param = -1;
    for (int i = 0; i < size; i++) {
      if (parts.get(i) instanceof Param) {
        params++;
        param = i;
      }
    }
    if (params == 0) {
      int pos = matchLiterals(parts, 0, size, path, start, end);
      return pos == -1 || (whole && pos != end) ? -1 : pos;
    }
    if (params == 1 && whole) {
      return matchOneParam(parts, param, path, start, end, captures, capturesIndex);
    }
    return new SegmentMatcher(parts, path, start, end, whole).match(captures, capturesIndex);
  }

  /**
   * Match the literals of the parts in {@code [from, to)}.
   *
   * @return the index in the path where the match ends, or {@code -1}
   */
  private static int matchLiterals(List<Part> parts, int from, int to, String path, int pos, int end) {
    for (int i = from; i < to; i++) {
      String value = ((Literal) parts.get(i)).value();
      if (end - pos < value.length() || !path.startsWith(value, pos)) {
        return -1;
      }
      pos += value.length();
    }
    return pos;
  }

  /**
   * The most common case, a single param that matches the whole path segment with the literals around it: the
   * param captures what the literals leave.
   */
  private static int matchOneParam(List<Part> parts, int index, String path, int start, int end, int[] captures, int capturesIndex) {
    int from = matchLiterals(parts, 0, index, path, start, end);
    if (from == -1) {
      return -1;
    }
    int to = end;
    for (int i = index + 1; i < parts.size(); i++) {
      to -= ((Literal) parts.get(i)).value().length();
    }
    if (to <= from
      || matchLiterals(parts, index + 1, parts.size(), path, to, end) == -1
      || !accepts((Param) parts.get(index), path, from, to)) {
      return -1;
    }
    captures[capturesIndex] = from;
    captures[capturesIndex + 1] = to;
    return end;
  }

  // The general case. The positions are relative to the start of the path segment, from 0 to length.

  private final List<Part> parts;
  private final String path;
  private final int start;
  private final int length;
  // For each part and each position, the furthest position up to this one from which the parts from this part
  // match, or -1. The parts match from a position when it is this position. The last row is the end of the parts.
  private final int[][] last;
  // The same with the closest position from this one, for the parts that follow a non greedy param
  private final int[][] first;
  // For each position, where the digits that start there end. Created when a param needs it.
  private int[] digitsEnd;

  private SegmentMatcher(List<Part> parts, String path, int start, int end, boolean whole) {
    this.parts = parts;
    this.path = path;
    this.start = start;
    this.length = end - start;
    int size = parts.size();
    this.last = new int[size + 1][length + 1];
    this.first = new int[size + 1][];
    for (int index = size; index >= 0; index--) {
      int[] row = last[index];
      for (int pos = 0; pos <= length; pos++) {
        boolean matches;
        if (index == size) {
          matches = !whole || pos == length;
        } else {
          Part part = parts.get(index);
          if (part instanceof Literal) {
            String value = ((Literal) part).value();
            int to = pos + value.length();
            matches = to <= length && path.startsWith(value, start + pos) && last[index + 1][to] == to;
          } else {
            matches = capture((Param) part, index, pos) != -1;
          }
        }
        row[pos] = matches ? pos : pos == 0 ? -1 : row[pos - 1];
      }
      if (index > 0 && parts.get(index - 1) instanceof Param && !((Param) parts.get(index - 1)).greedy()) {
        int[] closest = first[index] = new int[length + 1];
        for (int pos = length; pos >= 0; pos--) {
          closest[pos] = row[pos] == pos ? pos : pos == length ? -1 : closest[pos + 1];
        }
      }
    }
  }

  private int match(int[] captures, int capturesIndex) {
    if (last[0][0] != 0) {
      return -1;
    }
    int pos = 0;
    for (int index = 0; index < parts.size(); index++) {
      Part part = parts.get(index);
      if (part instanceof Literal) {
        pos += ((Literal) part).value().length();
      } else {
        int to = capture((Param) part, index, pos);
        captures[capturesIndex++] = start + pos;
        captures[capturesIndex++] = start + to;
        pos = to;
      }
    }
    return start + pos;
  }

  /**
   * @return the position up to which the param captures from {@code pos}, or {@code -1} when the parts do not
   *         match from the param at {@code pos}
   */
  private int capture(Param param, int index, int pos) {
    boolean greedy = param.greedy();
    if (param instanceof TextParam) {
      return among(index, greedy, pos + 1, length);
    } else if (param instanceof IntegerParam) {
      // An optional - followed by one or more digits
      int digits = afterMinus(pos);
      return among(index, greedy, digits + 1, digitsEnd(digits));
    } else if (param instanceof NumberParam) {
      // An integer, optionally followed by a . and one or more digits
      int digits = afterMinus(pos);
      int integerEnd = digitsEnd(digits);
      int integer = among(index, greedy, digits + 1, integerEnd);
      int decimal = -1;
      if (integerEnd > digits && integerEnd < length && path.charAt(start + integerEnd) == '.') {
        decimal = among(index, greedy, integerEnd + 2, digitsEnd(integerEnd + 1));
      }
      // The values with decimals are the longest
      return greedy ? (decimal != -1 ? decimal : integer) : (integer != -1 ? integer : decimal);
    } else if (param instanceof BooleanParam) {
      int to = path.startsWith("true", start + pos) ? pos + 4 : path.startsWith("false", start + pos) ? pos + 5 : -1;
      return to != -1 ? among(index, greedy, to, to) : -1;
    } else if (param instanceof UuidParam) {
      return pos + 36 <= length && isUuid(path, start + pos, start + pos + 36) ? among(index, greedy, pos + 36, pos + 36) : -1;
    } else {
      throw new IllegalArgumentException("Unsupported param " + param.getClass().getName());
    }
  }

  /**
   * @return the position in {@code [from, to]} from which the parts after the param {@code index} match: the
   *         furthest one for a greedy param, the closest one otherwise, or {@code -1}
   */
  private int among(int index, boolean greedy, int from, int to) {
    if (from > to || to > length) {
      return -1;
    }
    if (greedy) {
      int pos = last[index + 1][to];
      return pos >= from ? pos : -1;
    } else {
      int pos = first[index + 1][from];
      return pos != -1 && pos <= to ? pos : -1;
    }
  }

  private int afterMinus(int pos) {
    return pos < length && path.charAt(start + pos) == '-' ? pos + 1 : pos;
  }

  /**
   * @return where the digits that start at {@code pos} end, {@code pos} when there is no digit
   */
  private int digitsEnd(int pos) {
    if (pos >= length) {
      return pos;
    }
    if (digitsEnd == null) {
      digitsEnd = new int[length + 1];
      digitsEnd[length] = length;
      for (int i = length - 1; i >= 0; i--) {
        char c = path.charAt(start + i);
        digitsEnd[i] = c >= '0' && c <= '9' ? digitsEnd[i + 1] : i;
      }
    }
    return digitsEnd[pos];
  }

  /**
   * Whether a param can capture the non empty text of the path from {@code from} to {@code to}.
   */
  static boolean accepts(Param param, String path, int from, int to) {
    if (param instanceof TextParam) {
      return true;
    } else if (param instanceof IntegerParam) {
      return isInteger(path, from, to);
    } else if (param instanceof NumberParam) {
      return isNumber(path, from, to);
    } else if (param instanceof BooleanParam) {
      return is(path, from, to, "true") || is(path, from, to, "false");
    } else if (param instanceof UuidParam) {
      return isUuid(path, from, to);
    } else {
      throw new IllegalArgumentException("Unsupported param " + param.getClass().getName());
    }
  }

  // An optional - followed by one or more digits
  private static boolean isInteger(String path, int from, int to) {
    if (path.charAt(from) == '-') {
      from++;
    }
    return isDigits(path, from, to);
  }

  // An integer, optionally followed by a . and one or more digits
  private static boolean isNumber(String path, int from, int to) {
    if (path.charAt(from) == '-') {
      from++;
    }
    int dot = path.indexOf('.', from);
    if (dot == -1 || dot >= to) {
      return isDigits(path, from, to);
    }
    return isDigits(path, from, dot) && isDigits(path, dot + 1, to);
  }

  private static boolean isDigits(String path, int from, int to) {
    if (from >= to) {
      return false;
    }
    for (int i = from; i < to; i++) {
      char c = path.charAt(i);
      if (c < '0' || c > '9') {
        return false;
      }
    }
    return true;
  }

  private static boolean is(String path, int from, int to, String value) {
    return to - from == value.length() && path.startsWith(value, from);
  }

  // 32 hexadecimal digits in groups of 8-4-4-4-12 separated by -
  private static boolean isUuid(String path, int from, int to) {
    if (to - from != 36) {
      return false;
    }
    for (int i = 0; i < 36; i++) {
      char c = path.charAt(from + i);
      if (i == 8 || i == 13 || i == 18 || i == 23) {
        if (c != '-') {
          return false;
        }
      } else if (!((c >= '0' && c <= '9') || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F'))) {
        return false;
      }
    }
    return true;
  }
}
