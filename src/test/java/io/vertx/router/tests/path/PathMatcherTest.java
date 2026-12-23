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
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Matching of Vert.x Web paths, the cases come from the Vert.x Web tests (see TESTS.md).
 */
public class PathMatcherTest {

  /**
   * @return a matcher of the Vert.x Web paths
   */
  private static PathMatcher matcher(String... paths) {
    PathMatcher.Builder builder = PathMatcher.builder();
    for (String path : paths) {
      builder.add(PathSyntax.VERTX_WEB.parse(path));
    }
    return builder.build();
  }

  /**
   * @return the matches of the path, in order
   */
  private static List<PathMatch> matches(PathMatcher matcher, String path) {
    List<PathMatch> matches = new ArrayList<>();
    Iterator<PathMatch> it = matcher.match(path);
    while (it.hasNext()) {
      PathMatch match = it.next();
      matches.add(match);
    }
    return matches;
  }

  /**
   * @return the indexes of the patterns matching the path, in order
   */
  private static List<Integer> indexes(PathMatcher matcher, String path) {
    List<Integer> indexes = new ArrayList<>();
    for (PathMatch match : matches(matcher, path)) {
      indexes.add(match.index());
    }
    return indexes;
  }

  /**
   * @return the match of the path by the Vert.x Web path, or {@code null}
   */
  private static PathMatch match(String pattern, String path) {
    List<PathMatch> matches = matches(matcher(pattern), path);
    assertTrue(matches.size() <= 1);
    return matches.isEmpty() ? null : matches.get(0);
  }

  private static void assertMatch(String pattern, String... paths) {
    for (String path : paths) {
      assertNotNull(match(pattern, path), pattern + " should match " + path);
    }
  }

  private static void assertNoMatch(String pattern, String... paths) {
    for (String path : paths) {
      assertNull(match(pattern, path), pattern + " should not match " + path);
    }
  }

  private static void assertRest(String expected, String pattern, String path) {
    PathMatch match = match(pattern, path);
    assertNotNull(match, pattern + " should match " + path);
    assertEquals(expected, match.rest());
    assertEquals(expected == null ? -1 : path.length() - expected.length(), match.restIndex());
  }

  @Test
  public void testExactPath() {
    assertMatch("/foo", "/foo", "/foo/");
    assertNoMatch("/foo", "/foo//", "/fo", "/fooo", "/foo/bar", "/", "/Foo");
    assertMatch("/blah", "/blah");
    assertNoMatch("/blah", "/blahwibble", "/blah/wibble", "/blah/wibble/floob", "/bla", "/");
    assertMatch("/swagger", "/swagger", "/swagger/");
    assertNoMatch("/swagger", "/swagger/whatever");
  }

  @Test
  public void testExactPathWithTrailingSlash() {
    assertMatch("/foo/", "/foo/");
    assertNoMatch("/foo/", "/foo", "/foo//");
    assertMatch("/foo/bar/", "/foo/bar/");
    assertNoMatch("/foo/bar/", "/foo/bar", "/foo/bar/baz", "/foo/b", "/f");
    assertMatch("/somepath/", "/somepath/");
    assertNoMatch("/somepath/", "/somepath", "/somepath/whatever", "/otherpath/whatever");
  }

  @Test
  public void testRoot() {
    assertMatch("/", "/");
    assertNoMatch("/", "//", "/a");
  }

  @Test
  public void testExactPathHasNoRest() {
    assertRest(null, "/foo", "/foo");
    assertRest(null, "/foo", "/foo/");
    assertRest(null, "/foo/", "/foo/");
    assertRest(null, "/foo/:id", "/foo/1");
  }

  @Test
  public void testPathIsNotNormalized() {
    assertNoMatch("/foo/bar", "/foo//bar", "/foo/./bar", "/foo/x/../bar", "/foo/b%61r");
    assertMatch("/foo//bar", "/foo//bar");
    assertNoMatch("/foo//bar", "/foo/bar");
  }

  @Test
  public void testPathStartsWithSlash() {
    assertNoMatch("/foo", "", "foo", "foo/");
    assertNoMatch("/*", "", "foo");
    assertNoMatch("/:id", "", "foo");
  }

  @Test
  public void testAny() {
    assertRest("", "/*", "/");
    assertRest("abc/def", "/*", "/abc/def");
    assertMatch("/blah*", "/blah", "/blahwibble", "/blah/wibble", "/blah/wibble/floob");
    assertNoMatch("/blah*", "/bla", "/");
    assertRest("", "/p*", "/p");
    assertRest("a", "/p*", "/pa");
    assertNoMatch("/p*", "/q");
    assertRest("bar/x", "/foo*", "/foobar/x");
    assertRest("/", "/foo*", "/foo/");
  }

  @Test
  public void testAnyAfterSlash() {
    assertRest("", "/some/path/*", "/some/path/");
    assertRest("x", "/some/path/*", "/some/path/x");
    assertRest("wibble/floob", "/some/path/*", "/some/path/wibble/floob");
    assertRest("/", "/some/path/*", "/some/path//");
    assertNoMatch("/some/path/*", "/some/pathwibble", "/some/pat", "/some", "/");
    assertRest("a%20b/c", "/c/*", "/c/a%20b/c");
  }

  @Test
  public void testAnyAfterSlashMatchesWithoutSlash() {
    assertRest(null, "/some/path/*", "/some/path");
    assertRest(null, "/foo/:id/*", "/foo/1");
    assertEquals("1", match("/foo/:id/*", "/foo/1").param("id"));
    assertNoMatch("/foo/:id/*", "/foo", "/foo/");
  }

  @Test
  public void testParam() {
    assertEquals("tim", match("/:abc", "/tim").param("abc"));
    assertEquals("tim", match("/:abc", "/tim/").param("abc"));
    assertNoMatch("/:abc", "/tim/wibble", "/tim/wibble/blibble", "/", "//");
    assertEquals("tim", match("/blah/:abc", "/blah/tim").param("abc"));
    assertEquals("tim", match("/blah/:abc/blah", "/blah/tim/blah").param("abc"));
    assertEquals("foo", match("/:account_id", "/foo").param("account_id"));
    assertNoMatch("/foo/:id", "/foo/", "/foo", "/foo//123");
    assertNoMatch("/foo/:id/", "/foo/1", "/foo/1//");
    assertEquals("1", match("/foo/:id/", "/foo/1/").param("id"));
  }

  @Test
  public void testParams() {
    PathMatch match = match("/blah/:abc/quux/:def/eep/:ghi", "/blah/tim/quux/julien/eep/nick");
    assertEquals("tim", match.param("abc"));
    assertEquals("julien", match.param("def"));
    assertEquals("nick", match.param("ghi"));
    match = match("/blah/:abc/:def/:ghi/blah", "/blah/tim/julien/nick/blah");
    assertEquals("tim", match.param("abc"));
    assertEquals("julien", match.param("def"));
    assertEquals("nick", match.param("ghi"));
  }

  @Test
  public void testUnknownParam() {
    assertNull(match("/foo/:id", "/foo/1").param("other"));
    assertNull(match("/foo", "/foo").param("id"));
  }

  @Test
  public void testParamIsNotDecoded() {
    assertEquals("abc%25xyz", match("/blah/:percenttext", "/blah/abc%25xyz").param("percenttext"));
    assertEquals("Hello%2FWorld!", match("/demo/:abc", "/demo/Hello%2FWorld!").param("abc"));
    assertEquals("%2Fping", match("/:var", "/%2Fping").param("var"));
    assertEquals("a+b", match("/b/:p", "/b/a+b").param("p"));
  }

  @Test
  public void testParamsInSegment() {
    PathMatch match = match("/flights/:from-:to", "/flights/LAX-SFO");
    assertEquals("LAX", match.param("from"));
    assertEquals("SFO", match.param("to"));
    assertNoMatch("/foo/:my-id", "/foo/123");
    assertEquals("123", match("/foo/:my-id", "/foo/123-id").param("my"));
    assertEquals("bar", match("/id:foo", "/idbar").param("foo"));
    assertNoMatch("/id:foo", "/id");
  }

  @Test
  public void testParamsInSegmentAreGreedy() {
    PathMatch match = match("/files/:name.:ext", "/files/a.tar.gz");
    assertEquals("a.tar", match.param("name"));
    assertEquals("gz", match.param("ext"));
    assertNoMatch("/files/:name.:ext", "/files/a.", "/files/.b", "/files/ab");
    assertEquals("a.b", match("/file/:name.json", "/file/a.b.json").param("name"));
    assertNoMatch("/file/:name.json", "/file/.json", "/file/ajson");
  }

  @Test
  public void testAdjacentParams() {
    PathMatch match = match("/blah/:a:foo", "/blah/xy");
    assertEquals("x", match.param("a"));
    assertEquals("y", match.param("foo"));
    match = match("/blah/:a:foo", "/blah/xyz");
    assertEquals("xy", match.param("a"));
    assertEquals("z", match.param("foo"));
    assertNoMatch("/blah/:a:foo", "/blah/x");
  }

  @Test
  public void testParamWithAny() {
    PathMatch match = match("/blah/:id::integer/*", "/blah/42/sub/path");
    assertEquals("42", match.param("id"));
    assertEquals("sub/path", match.rest());
    assertRest("", "/foo/:id/*", "/foo/1/");
    assertRest("a%20b", "/d/:id/*", "/d/1/a%20b");
    match = match("/v/:version*", "/v/1/files");
    assertEquals("1", match.param("version"));
    assertEquals("/files", match.rest());
    match = match("/v/:version*", "/v/12");
    assertEquals("12", match.param("version"));
    assertEquals("", match.rest());
    assertNoMatch("/v/:version*", "/v/", "/v");
  }

  @Test
  public void testIntegerParam() {
    assertEquals("123", match("/blah/:id::integer", "/blah/123").param("id"));
    assertEquals("-5", match("/blah/:id::integer", "/blah/-5").param("id"));
    assertNoMatch("/blah/:id::integer", "/blah/abc", "/blah/12abc", "/blah/1.5", "/blah/-", "/blah/--5", "/blah/+5");
  }

  @Test
  public void testNumberParam() {
    assertMatch("/blah/:val::number", "/blah/3.14", "/blah/10", "/blah/-2.5");
    assertNoMatch("/blah/:val::number", "/blah/3.", "/blah/.5", "/blah/abc", "/blah/1.2.3", "/blah/-");
  }

  @Test
  public void testBooleanParam() {
    assertMatch("/flag/:enabled::boolean", "/flag/true", "/flag/false");
    assertNoMatch("/flag/:enabled::boolean", "/flag/TRUE", "/flag/yes", "/flag/truefalse", "/flag/tru");
  }

  @Test
  public void testUuidParam() {
    assertMatch("/blah/:id::uuid", "/blah/123e4567-e89b-12d3-a456-426614174000", "/blah/123E4567-E89B-12D3-A456-426614174000");
    assertNoMatch("/blah/:id::uuid", "/blah/123e4567-e89b-12d3-a456-42661417400", "/blah/123e4567-e89b-12d3-a456-42661417400g",
      "/blah/123e4567e89b-12d3-a456-4266141740000");
  }

  @Test
  public void testTypedParams() {
    assertMatch("/cat/:type/:id::integer", "/cat/tools/42");
    assertNoMatch("/cat/:type/:id::integer", "/cat/tools/drill");
    assertMatch("/blah/:integer", "/blah/abc");
    PathMatch match = match("/t/:a::integer-:b::integer", "/t/1-2");
    assertEquals("1", match.param("a"));
    assertEquals("2", match.param("b"));
    match = match("/t/:a::integer-:b::integer", "/t/-1--2");
    assertEquals("-1", match.param("a"));
    assertEquals("-2", match.param("b"));
    assertNoMatch("/t/:a::integer-:b::integer", "/t/1-x");
  }

  @Test
  public void testIndex() {
    PathMatcher matcher = matcher("/a", "/b", "/c/:id", "/b", "/d/*");
    assertEquals(List.of(0), indexes(matcher, "/a"));
    assertEquals(List.of(2), indexes(matcher, "/c/1"));
    assertEquals(List.of(4), indexes(matcher, "/d/x"));
    assertEquals(List.of(1, 3), indexes(matcher, "/b"));
  }

  @Test
  public void testMatchesAreInOrder() {
    assertEquals(List.of(0, 1), indexes(matcher("/:p/*", "/:p/test"), "/abc/test"));
    assertEquals(List.of(0, 1, 2), indexes(matcher("/test/:p", "/test/:p", "/test/:p"), "/test/abc"));
    assertEquals(List.of(0, 1), indexes(matcher("/foo/:param1", "/foo/:param2"), "/foo/bar"));
    assertEquals(List.of(0, 1, 2), indexes(matcher("/blah", "/blah", "/blah"), "/blah"));
    assertEquals(List.of(0, 1), indexes(matcher("/users/me", "/users/:id"), "/users/me"));
    assertEquals(List.of(0, 1), indexes(matcher("/users/:id", "/users/me"), "/users/me"));
    assertEquals(List.of(1), indexes(matcher("/users/me", "/users/:id"), "/users/you"));
  }

  @Test
  public void testMatchesAreInOrderAcrossTheTrie() {
    PathMatcher matcher = matcher("/x/:p/*", "/x/:p/test", "/x/a/test", "/x/*");
    assertEquals(List.of(0, 1, 2, 3), indexes(matcher, "/x/a/test"));
    assertEquals(List.of(0, 3), indexes(matcher, "/x/a/"));
    assertEquals(List.of(0, 3), indexes(matcher, "/x/a"));
    assertEquals(List.of(3), indexes(matcher, "/x"));
    assertEquals(List.of(), indexes(matcher, "/y"));
    matcher = matcher("/*", "/a/b/c", "/a/*", "/a/:x/c", "/a/b/*", "/a/b/:y", "/a/b/c/");
    assertEquals(List.of(0, 1, 2, 3, 4, 5), indexes(matcher, "/a/b/c"));
    assertEquals(List.of(0, 1, 2, 3, 4, 5, 6), indexes(matcher, "/a/b/c/"));
    assertEquals(List.of(0, 2, 4), indexes(matcher, "/a/b"));
  }

  @Test
  public void testMatchesAreInOrderWhenPatternsAlternate() {
    PathMatcher matcher = matcher("/a/b", "/:p/b", "/a/:q", "/:p/:q", "/a/b");
    assertEquals(List.of(0, 1, 2, 3, 4), indexes(matcher, "/a/b"));
    assertEquals(List.of(2, 3), indexes(matcher, "/a/c"));
    assertEquals(List.of(1, 3), indexes(matcher, "/c/b"));
    matcher = matcher("/users/me", "/users/:id", "/users/list", "/users/*", "/users/me");
    assertEquals(List.of(0, 1, 3, 4), indexes(matcher, "/users/me"));
    assertEquals(List.of(1, 2, 3), indexes(matcher, "/users/list"));
    assertEquals(List.of(1, 3), indexes(matcher, "/users/42"));
    matcher = matcher("/a/x", "/b/x", "/a/y", "/b/y", "/a/x/", "/a/x");
    assertEquals(List.of(0, 5), indexes(matcher, "/a/x"));
    assertEquals(List.of(0, 4, 5), indexes(matcher, "/a/x/"));
    assertEquals(List.of(3), indexes(matcher, "/b/y"));
  }

  @Test
  public void testEachMatchHasItsParams() {
    List<PathMatch> matches = matches(matcher("/foo/:param1", "/foo/:param2/*", "/:a/:b"), "/foo/bar");
    assertEquals(3, matches.size());
    PathMatch first = matches.get(0);
    PathMatch second = matches.get(1);
    PathMatch third = matches.get(2);
    assertEquals("bar", first.param("param1"));
    assertNull(first.param("param2"));
    assertEquals("bar", second.param("param2"));
    assertNull(second.rest());
    assertEquals("foo", third.param("a"));
    assertEquals("bar", third.param("b"));
  }

  /**
   * A matcher of several patterns gives the same matches as each pattern alone, in the order of the patterns.
   */
  @Test
  public void testSeveralPatternsMatchLikeEachPatternAlone() {
    Random random = new Random(7);
    String[] segments = { "a", "b", ":p", ":q", "a-:r", "" };
    String[] ends = { "", "/", "/*", "*" };
    String[] inputs = { "a", "b", "a-b", "c", "" };
    int matches = 0;
    for (int i = 0; i < 2_000; i++) {
      String[] patterns = new String[1 + random.nextInt(12)];
      for (int j = 0; j < patterns.length; j++) {
        StringBuilder pattern = new StringBuilder();
        Set<String> used = new HashSet<>();
        int length = 1 + random.nextInt(3);
        for (int k = 0; k < length; k++) {
          String segment;
          do {
            segment = segments[random.nextInt(segments.length)];
          } while (segment.contains(":") && !used.add(segment));
          pattern.append('/').append(segment);
        }
        String end = ends[random.nextInt(ends.length)];
        if (pattern.charAt(pattern.length() - 1) == '/' && !end.equals("/*")) {
          end = "";
        }
        patterns[j] = pattern + end;
      }
      PathMatcher matcher = matcher(patterns);
      for (int j = 0; j < 20; j++) {
        StringBuilder path = new StringBuilder();
        int length = 1 + random.nextInt(4);
        for (int k = 0; k < length; k++) {
          path.append('/').append(inputs[random.nextInt(inputs.length)]);
        }
        Iterator<PathMatch> it = matches(matcher, path.toString()).iterator();
        for (int index = 0; index < patterns.length; index++) {
          PathMatch expected = match(patterns[index], path.toString());
          if (expected != null) {
            String msg = Arrays.toString(patterns) + " on " + path + " for " + index;
            assertTrue(it.hasNext(), msg);
            PathMatch actual = it.next();
            assertEquals(index, actual.index(), msg);
            assertEquals(expected.rest(), actual.rest(), msg);
            for (String name : new String[] { "p", "q", "r" }) {
              assertEquals(expected.param(name), actual.param(name), msg);
            }
            matches++;
          }
        }
        assertFalse(it.hasNext());
      }
    }
    assertTrue(matches > 10_000, "Only " + matches + " matches");
  }

  @Test
  public void testIterator() {
    Iterator<PathMatch> it = matcher("/a", "/:id", "/b", "/*").match("/a");
    assertTrue(it.hasNext());
    assertTrue(it.hasNext());
    assertEquals(0, it.next().index());
    assertEquals(1, it.next().index());
    assertTrue(it.hasNext());
    assertEquals(3, it.next().index());
    assertFalse(it.hasNext());
    assertFalse(it.hasNext());
    assertThrows(NoSuchElementException.class, it::next);
  }

  @Test
  public void testIteratorWithoutMatch() {
    for (Iterator<PathMatch> it : List.of(matcher("/a").match("/b"), matcher().match("/"), matcher("/a").match(""))) {
      assertFalse(it.hasNext());
      assertThrows(NoSuchElementException.class, it::next);
    }
  }

  @Test
  public void testMatchKeepsItsParamsWhenTheIteratorMoves() {
    Iterator<PathMatch> it = matcher("/:a/:b", "/:c/:d/*", "/x/:e").match("/x/y");
    PathMatch first = it.next();
    PathMatch second = it.next();
    PathMatch third = it.next();
    assertFalse(it.hasNext());
    assertEquals("x", first.param("a"));
    assertEquals("y", first.param("b"));
    assertEquals("x", second.param("c"));
    assertEquals("y", second.param("d"));
    assertEquals("y", third.param("e"));
  }

  @Test
  public void testEmptyMatcher() {
    assertEquals(List.of(), indexes(matcher(), "/"));
    assertEquals(List.of(0), indexes(matcher("/"), "/"));
  }
}
