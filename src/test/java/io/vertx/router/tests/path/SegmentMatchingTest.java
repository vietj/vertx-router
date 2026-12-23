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
package io.vertx.router.tests.path;

import io.vertx.router.path.PathMatch;
import io.vertx.router.path.PathMatcher;
import io.vertx.router.path.PathSyntax;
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
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The match of a path segment that declares several params: what the params capture, and what it costs.
 */
public class SegmentMatchingTest {

  private static final String[] LITERALS = {"-", ".", "--", "a", "x-", "1", ".5", "true"};
  private static final String[] PIECES = {"x", "1", "-", ".", "a", "t", "0", "12", "true", "false", "--", "1.5",
    "3f2b8c1e-9d4a-4b7f-8e21-5a6c7d8e9f01"};

  private static List<Part> randomParts(Random random) {
    List<Part> parts = new ArrayList<>();
    int size = 1 + random.nextInt(6);
    boolean literal = false;
    for (int i = 0; i < size; i++) {
      if (!literal && random.nextInt(3) == 0) {
        parts.add(new Literal(LITERALS[random.nextInt(LITERALS.length)]));
        literal = true;
      } else {
        String name = "p" + i;
        boolean greedy = random.nextInt(4) != 0;
        switch (random.nextInt(8)) {
          case 0:
            parts.add(new IntegerParam(name, greedy));
            break;
          case 1:
            parts.add(new NumberParam(name, greedy));
            break;
          case 2:
            parts.add(new BooleanParam(name, greedy));
            break;
          case 3:
            parts.add(new UuidParam(name, greedy));
            break;
          default:
            parts.add(new TextParam(name, greedy));
            break;
        }
        literal = false;
      }
    }
    return parts;
  }

  private static String randomSegment(Random random) {
    StringBuilder segment = new StringBuilder();
    int size = 1 + random.nextInt(8);
    for (int i = 0; i < size; i++) {
      segment.append(PIECES[random.nextInt(PIECES.length)]);
    }
    return segment.toString();
  }

  /**
   * The params capture what a search trying each way to split the segment in order finds first: the longest
   * capture first for a greedy param, the shortest first otherwise.
   */
  @Test
  public void testSameAsBacktracking() {
    Random random = new Random(0);
    int matches = 0;
    for (int i = 0; i < 10_000; i++) {
      List<Part> parts = randomParts(random);
      boolean any = random.nextInt(4) == 0;
      PathPattern pattern = new PathPattern(List.of(new Segment(parts)), any ? PathPattern.End.ANY : PathPattern.End.EXACT);
      PathMatcher matcher = PathMatcher.builder().add(pattern).build();
      for (int j = 0; j < 20; j++) {
        String path = "/" + randomSegment(random);
        int[] captures = new int[2 * parts.size()];
        int expected = match(parts, 0, path, 1, path.length(), !any, captures, 0);
        Iterator<PathMatch> it = matcher.match(path);
        String desc = pattern.segments() + " " + any + " " + path;
        if (expected == -1) {
          assertFalse(it.hasNext(), desc);
        } else {
          matches++;
          assertTrue(it.hasNext(), desc);
          PathMatch match = it.next();
          int index = 0;
          for (Part part : parts) {
            if (part instanceof Param) {
              String value = path.substring(captures[index], captures[index + 1]);
              assertEquals(value, match.param(((Param) part).name()), desc);
              index += 2;
            }
          }
          if (any) {
            assertEquals(expected, match.restIndex(), desc);
          }
        }
      }
    }
    // The comparison is not vacuous
    assertTrue(matches > 10_000, "Only " + matches + " matches");
  }

  private static String crafted(String prefix, String unit, int length) {
    StringBuilder path = new StringBuilder(prefix);
    while (path.length() + unit.length() <= length) {
      path.append(unit);
    }
    return path.toString();
  }

  private static void assertNoMatch(String route, String path) {
    PathMatcher matcher = PathMatcher.builder().add(PathSyntax.VERTX_WEB.parse(route)).build();
    assertTimeoutPreemptively(Duration.ofSeconds(10), () -> {
      Iterator<PathMatch> it = matcher.match(path);
      assertFalse(it.hasNext(), route);
    });
  }

  /**
   * Requests made to be expensive: a short string repeated in a long segment that can be split in many ways
   * between the params, none of which matches. A search of the ways to split the segment does not finish.
   */
  @Test
  public void testCraftedSegments() {
    int length = 16_000;
    // The segment does not end with the literal
    assertNoMatch("/files/:name.:ext!", crafted("/files/", "x.xx", length));
    assertNoMatch("/:year-:month-:day!", crafted("/", "x-xx", length));
    assertNoMatch("/bbox/:minx--:miny--:maxx--:maxy!", crafted("/bbox/", "x---", length));
    assertNoMatch("/data/:a--:b--:c--:d--:e--:f--:g--:h!", crafted("/data/", "x---", length));
    assertNoMatch("/music/:artist - :album - :track - :title!", crafted("/music/", "- ", length));
    assertNoMatch("/:a:b:c:d:e!", crafted("/", "x", length));
    // The last param is not an integer
    assertNoMatch("/:year-:month-:day::integer", crafted("/", "x-xx", length));
    assertNoMatch("/geo/:from-:lat::number,:lng::number-:to-:n::integer", crafted("/geo/", "1-1,", length));
  }

  @Test
  public void testLongSegment() {
    String path = crafted("/files/", "x.xx", 16_000);
    PathMatcher matcher = PathMatcher.builder().add(PathSyntax.VERTX_WEB.parse("/files/:name.:ext")).build();
    Iterator<PathMatch> it = matcher.match(path);
    assertTrue(it.hasNext());
    PathMatch match = it.next();
    // The first param is greedy: it captures up to the last dot
    assertEquals(path.substring("/files/".length(), path.lastIndexOf('.')), match.param("name"));
    assertEquals("xx", match.param("ext"));
  }

  // The search: each way to split the segment, in order

  private static int match(List<Part> parts, int index, String path, int pos, int end, boolean whole, int[] captures, int capturesIndex) {
    if (index == parts.size()) {
      return !whole || pos == end ? pos : -1;
    }
    Part part = parts.get(index);
    if (part instanceof Literal) {
      String value = ((Literal) part).value();
      if (end - pos < value.length() || !path.startsWith(value, pos)) {
        return -1;
      }
      return match(parts, index + 1, path, pos + value.length(), end, whole, captures, capturesIndex);
    }
    Param param = (Param) part;
    if (param.greedy()) {
      for (int to = end; to > pos; to--) {
        int result = capture(parts, index, param, path, pos, to, end, whole, captures, capturesIndex);
        if (result != -1) {
          return result;
        }
      }
    } else {
      for (int to = pos + 1; to <= end; to++) {
        int result = capture(parts, index, param, path, pos, to, end, whole, captures, capturesIndex);
        if (result != -1) {
          return result;
        }
      }
    }
    return -1;
  }

  private static int capture(List<Part> parts, int index, Param param, String path, int from, int to, int end, boolean whole, int[] captures, int capturesIndex) {
    if (!accepts(param, path, from, to)) {
      return -1;
    }
    int result = match(parts, index + 1, path, to, end, whole, captures, capturesIndex + 2);
    if (result != -1) {
      captures[capturesIndex] = from;
      captures[capturesIndex + 1] = to;
    }
    return result;
  }

  /**
   * Whether a param can capture the non empty text of the path from {@code from} to {@code to}.
   */
  private static boolean accepts(Param param, String path, int from, int to) {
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
