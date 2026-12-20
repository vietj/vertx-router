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
import io.vertx.router.path.pattern.PathPattern;
import org.junit.jupiter.api.Test;

import java.util.Iterator;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static io.vertx.router.tests.path.PatternDsl.pattern;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Matching of patterns that the Vert.x Web syntax does not express.
 */
public class PatternMatchingTest {

  private static PathMatch match(PathPattern pattern, String path) {
    Iterator<PathMatch> it = PathMatcher.builder().add(pattern).build().match(path);
    if (!it.hasNext()) {
      return null;
    }
    PathMatch match = it.next();
    assertFalse(it.hasNext());
    return match;
  }

  @Test
  public void testExactWithoutTrailingSlash() {
    PathPattern pattern = pattern().segment("foo").exact();
    assertNotNull(match(pattern, "/foo"));
    assertNull(match(pattern, "/foo/"));
  }

  @Test
  public void testOptionalSlashAfterEmptySegment() {
    PathPattern pattern = pattern().segment("foo").segment().optionalSlash();
    assertNull(match(pattern, "/foo"));
    assertNotNull(match(pattern, "/foo/"));
    assertNotNull(match(pattern, "/foo//"));
    assertNull(match(pattern, "/foo///"));
  }

  @Test
  public void testLiteralsInSegment() {
    PathPattern pattern = pattern().segment(segment -> segment.literal("fo").literal("o")).segment("bar").exact();
    assertNotNull(match(pattern, "/foo/bar"));
    assertNull(match(pattern, "/fo/bar"));
  }

  @Test
  public void testNonGreedyParams() {
    PathPattern pattern = pattern()
      .segment(segment -> segment.text("name", false).literal(".").text("ext", false))
      .exact();
    PathMatch match = match(pattern, "/a.tar.gz");
    assertEquals("a", match.param("name"));
    assertEquals("tar.gz", match.param("ext"));
  }

  @Test
  public void testGreedyAndNonGreedyParams() {
    PathMatch match = match(pattern()
      .segment(segment -> segment.text("a", false).literal("-").text("b", true).literal("-").text("c", true))
      .exact(), "/1-2-3-4");
    assertEquals("1", match.param("a"));
    assertEquals("2-3", match.param("b"));
    assertEquals("4", match.param("c"));
    match = match(pattern()
      .segment(segment -> segment.text("a", true).literal("-").text("b", false).literal("-").text("c", true))
      .exact(), "/1-2-3-4");
    assertEquals("1-2", match.param("a"));
    assertEquals("3", match.param("b"));
    assertEquals("4", match.param("c"));
  }

  @Test
  public void testNonGreedyParamWithAny() {
    PathPattern pattern = pattern().segment("v").segment(segment -> segment.text("version", false)).any();
    PathMatch match = match(pattern, "/v/12/x");
    assertEquals("1", match.param("version"));
    assertEquals("2/x", match.rest());
    pattern = pattern().segment("v").segment(segment -> segment.integer("n", false)).any();
    match = match(pattern, "/v/-12abc");
    assertEquals("-1", match.param("n"));
    assertEquals("2abc", match.rest());
  }

  @Test
  public void testGreedyTypedParamWithAny() {
    PathPattern pattern = pattern().segment("v").segment(segment -> segment.integer("n")).any();
    PathMatch match = match(pattern, "/v/123abc/x");
    assertEquals("123", match.param("n"));
    assertEquals("abc/x", match.rest());
    pattern = pattern().segment(segment -> segment.number("n")).any();
    match = match(pattern, "/12.34.5");
    assertEquals("12.34", match.param("n"));
    assertEquals(".5", match.rest());
    match = match(pattern, "/12.x");
    assertEquals("12", match.param("n"));
    assertEquals(".x", match.rest());
  }

  @Test
  public void testAdjacentTypedParams() {
    PathMatch match = match(pattern().segment(segment -> segment.integer("a").integer("b")).exact(), "/123");
    assertEquals("12", match.param("a"));
    assertEquals("3", match.param("b"));
    match = match(pattern().segment(segment -> segment.integer("a", false).integer("b")).exact(), "/123");
    assertEquals("1", match.param("a"));
    assertEquals("23", match.param("b"));
  }

  /**
   * Compare the matching of segments made of greedy and non greedy params with the matching of the
   * equivalent regex, which is the reference for what a param captures.
   */
  @Test
  public void testParamsCaptureLikeARegex() {
    Random random = new Random(42);
    String alphabet = "ab-.";
    int matched = 0;
    for (int i = 0; i < 20_000; i++) {
      PatternDsl.PatternBuilder builder = pattern();
      StringBuilder regex = new StringBuilder("/");
      int params = 0;
      int parts = 1 + random.nextInt(5);
      boolean any = random.nextInt(4) == 0;
      String[] kinds = new String[parts];
      boolean[] greedy = new boolean[parts];
      String[] literals = new String[parts];
      for (int j = 0; j < parts; j++) {
        // No two literals in a row
        boolean literal = random.nextInt(3) == 0 && (j == 0 || kinds[j - 1] != null);
        if (literal) {
          literals[j] = String.valueOf(alphabet.charAt(random.nextInt(alphabet.length())));
          regex.append(Pattern.quote(literals[j]));
        } else {
          kinds[j] = "text";
          greedy[j] = random.nextBoolean();
          regex.append("(?<p").append(params++).append(">[^/]+").append(greedy[j] ? "" : "?").append(")");
        }
      }
      if (any) {
        regex.append("(?<rest>.*)");
      }
      PathPattern pattern;
      PatternDsl.PatternBuilder segments = builder.segment(segment -> {
        int index = 0;
        for (int j = 0; j < parts; j++) {
          if (kinds[j] == null) {
            segment.literal(literals[j]);
          } else {
            segment.text("p" + index++, greedy[j]);
          }
        }
      });
      pattern = any ? segments.any() : segments.exact();
      StringBuilder path = new StringBuilder("/");
      int length = random.nextInt(8);
      for (int j = 0; j < length; j++) {
        path.append(alphabet.charAt(random.nextInt(alphabet.length())));
      }
      if (any && random.nextBoolean()) {
        path.append("/a.b");
      }
      Matcher expected = Pattern.compile(regex.toString()).matcher(path);
      PathMatch match = match(pattern, path.toString());
      String msg = regex + " on " + path;
      if (expected.matches()) {
        matched++;
        assertNotNull(match, msg);
        for (int j = 0; j < params; j++) {
          assertEquals(expected.group("p" + j), match.param("p" + j), msg);
        }
        assertEquals(any ? expected.group("rest") : null, match.rest(), msg);
      } else {
        assertNull(match, msg);
      }
    }
    // Make sure the test compares matches
    assertTrue(matched > 5_000, "Only " + matched + " matches");
  }
}
