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
package io.vertx.router.tests.matcher;

import io.vertx.router.matcher.RegexParam;
import io.vertx.router.path.PathSyntax;
import io.vertx.router.path.impl.UrlPatternSyntax;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static io.vertx.router.tests.matcher.ExpectedMatch.route;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Routes with a path in the URL pattern syntax.
 * <p>
 * Each test checks the regex of its pathnames. When each pathname is a single pattern, the test also runs with
 * the pathnames added as paths to a router: a pattern must match the same way as the regex.
 */
public class UrlPatternTest {

  private static TestRoute path(String pathname) {
    return (builder, route) -> builder.addPath(route, pathname, PathSyntax.URL_PATTERN);
  }

  private static TestRoute regex(String pathname) {
    return (builder, route) -> {
      UrlPatternSyntax syntax = UrlPatternSyntax.parse(pathname);
      List<RegexParam> params = new ArrayList<>();
      for (String group : syntax.groups()) {
        params.add(RegexParam.of(group, params.size()));
      }
      builder.addRegex(route, syntax.regex(), params);
    };
  }

  private interface Assertions {
    void on(TestRouter router);
  }

  private static void test(Assertions assertions, String... pathnames) {
    TestRoute[] paths = new TestRoute[pathnames.length];
    TestRoute[] regexes = new TestRoute[pathnames.length];
    boolean patterns = true;
    for (int i = 0; i < pathnames.length; i++) {
      paths[i] = path(pathnames[i]);
      regexes[i] = regex(pathnames[i]);
      patterns &= UrlPatternSyntax.parse(pathnames[i]).patterns().size() == 1;
    }
    assertions.on(new TestRouter(MockMatchRequest::new, regexes));
    if (patterns) {
      assertions.on(new TestRouter(MockMatchRequest::new, paths));
    }
  }

  /**
   * Check how many patterns a pathname gives: it is a path when it gives one.
   */
  private static void assertPatterns(int expected, String pathname) {
    assertEquals(expected, UrlPatternSyntax.parse(pathname).patterns().size(), pathname);
    if (expected == 1) {
      PathSyntax.URL_PATTERN.parse(pathname);
    } else {
      assertThrows(IllegalArgumentException.class, () -> PathSyntax.URL_PATTERN.parse(pathname), pathname);
    }
  }

  private static void assertNotValid(String pathname) {
    assertThrows(IllegalArgumentException.class, () -> UrlPatternSyntax.parse(pathname), pathname);
    assertThrows(IllegalArgumentException.class, () -> PathSyntax.URL_PATTERN.parse(pathname), pathname);
  }

  @Test
  public void testText() {
    test(router -> router
      .assertMatches("/users/list", route(0))
      .assertNoMatch("/users/list/", "/users", "/users/lists", "/Users/list"),
      "/users/list");
    assertPatterns(1, "/users/list");
  }

  @Test
  public void testFinalSlash() {
    test(router -> router
      .assertMatches("/users/", route(0))
      .assertMatches("/", route(1))
      .assertNoMatch("/users", "/users//", ""),
      "/users/", "/");
  }

  @Test
  public void testName() {
    test(router -> router
      .assertMatches("/users/42", route(0).param("id", "42"))
      .assertMatches("/users/42/files/a.txt", route(1).param("id", "42").param("file", "a.txt"))
      .assertNoMatch("/users/", "/users", "/users/42/", "/users/42/files/"),
      "/users/:id", "/users/:id/files/:file");
    assertPatterns(1, "/users/:id/files/:file");
  }

  @Test
  public void testNameInSegment() {
    test(router -> router
      .assertMatches("/img-logo.png", route(0).param("name", "logo"))
      .assertMatches("/img-a.png.png", route(0).param("name", "a.png"))
      .assertNoMatch("/img-.png", "/img-logo.gif"),
      "/img-:name.png");
  }

  @Test
  public void testNamesInSegment() {
    // a name takes as little as it can
    test(router -> router
      .assertMatches("/a-b", route(0).param("from", "a").param("to", "b"))
      .assertMatches("/a-b-c", route(0).param("from", "a").param("to", "b-c"))
      .assertNoMatch("/a", "/a-", "/-b"),
      "/:from-:to");
    assertPatterns(1, "/:from-:to");
  }

  @Test
  public void testOptionalName() {
    test(router -> router
      .assertMatches("/users", route(0))
      .assertMatches("/users/42", route(0).param("id", "42"))
      .assertNoMatch("/users/", "/users/42/", "/users/42/43"),
      "/users/:id?");
    assertPatterns(2, "/users/:id?");
  }

  @Test
  public void testOptionalGroup() {
    test(router -> router
      .assertMatches("/docs/api", route(0))
      .assertMatches("/docs/fr/api", route(0).param("lang", "fr"))
      .assertMatches("/docs", route(1))
      .assertMatches("/docs/v2", route(1))
      .assertNoMatch("/docs/fr/en/api", "/docs/v3"),
      "/docs{/:lang}?/api", "/docs{/v2}?");
    assertPatterns(2, "/docs{/:lang}?/api");
    assertPatterns(2, "/docs{/v2}?");
  }

  @Test
  public void testOptionalGroups() {
    test(router -> router
      .assertMatches("/a", route(0))
      .assertMatches("/a/1", route(0).param("x", "1"))
      .assertMatches("/a/1/2", route(0).param("x", "1").param("y", "2"))
      .assertMatches("/b", route(1))
      .assertMatches("/b/1", route(1).param("x", "1"))
      .assertMatches("/b/1/c/2", route(1).param("x", "1").param("y", "2"))
      .assertMatches("/b/c/2", route(1).param("y", "2"))
      .assertNoMatch("/a/1/2/3", "/b/1/c"),
      "/a/:x?/:y?", "/b/:x?{/c/:y}?");
    // two of the four patterns have the same length
    assertPatterns(0, "/a/:x?/:y?");
    assertPatterns(4, "/b/:x?{/c/:y}?");
  }

  @Test
  public void testOptionalInSegment() {
    test(router -> router
      .assertMatches("/a", route(1).param("x", "a"))
      .assertMatches("/a-b", route(1).param("x", "a").param("y", "b"))
      .assertMatches("/a-", route(1).param("x", "a-"))
      .assertMatches("/file", route(0), route(1).param("x", "file"))
      .assertMatches("/file.txt", route(0), route(1).param("x", "file.txt"))
      .assertNoMatch("/a/b", "/"),
      "/file{.txt}?", "/:x{-:y}?");
    // both patterns would match /a-b
    assertPatterns(0, "/:x{-:y}?");
    assertPatterns(0, "/file{.txt}?");
  }

  @Test
  public void testRegex() {
    test(router -> router
      .assertMatches("/items/42", route(0).param("id", "42"))
      .assertMatches("/items/abc", route(1).param("0", "abc"))
      .assertMatches("/items/a1", route(2).param("0", "a").param("1", "1"))
      .assertNoMatch("/items/42/", "/items/a-1"),
      "/items/:id(\\d+)", "/items/([a-z]+)", "/items/([a-z])(\\d)");
    assertPatterns(0, "/items/:id(\\d+)");
  }

  @Test
  public void testWildcard() {
    test(router -> router
      .assertMatches("/files/", route(0).param("0", ""))
      .assertMatches("/files/a/b.txt", route(0).param("0", "a/b.txt"))
      .assertMatches("/img/a/b.png", route(1).param("0", "a/b"))
      .assertNoMatch("/files", "/img/a.gif"),
      "/files/*", "/img/*.png");
    assertPatterns(0, "/files/*");
  }

  @Test
  public void testRepetition() {
    test(router -> router
      .assertMatches("/files/a", route(0).param("path", "a"))
      .assertMatches("/files/a/b/c", route(0).param("path", "a/b/c"))
      .assertMatches("/dirs", route(1))
      .assertMatches("/dirs/a/b", route(1).param("path", "a/b"))
      .assertNoMatch("/files", "/files/", "/dirs/"),
      "/files/:path+", "/dirs/:path*");
    assertPatterns(0, "/files/:path+");
  }

  @Test
  public void testEscape() {
    test(router -> router
      .assertMatches("/a:b", route(0))
      .assertMatches("/a.b", route(1))
      .assertMatches("/{x}", route(2))
      .assertNoMatch("/axb"),
      "/a\\:b", "/a.b", "/\\{x\\}");
    assertPatterns(1, "/a\\:b");
  }

  @Test
  public void testRouteOrder() {
    test(router -> router
      .assertMatches("/users/42", route(0).param("id", "42"), route(1).param("id", "42"), route(2).param("name", "42"))
      .assertMatches("/users", route(0), route(2))
      .assertMatches("/users/bob", route(0).param("id", "bob"), route(2).param("name", "bob")),
      "/users/:id?", "/users/:id(\\d+)", "/users/:name?");
  }

  @Test
  public void testNotValid() {
    assertNotValid("/users/:");
    assertNotValid("/users/:id/:id");
    assertNotValid("/users/{:id");
    assertNotValid("/users/:id}");
    assertNotValid("/users/()");
    assertNotValid("/users/(a");
    assertNotValid("/users/(?:a)");
    assertNotValid("/users/((a))");
    assertNotValid("/users/?");
    assertNotValid("/users\\");
  }
}
