/*
 * Copyright 2026 Red Hat, Inc.
 *
 *  All rights reserved. This program and the accompanying materials
 *  are made available under the terms of the Eclipse Public License v1.0
 *  and Apache License v2.0 which accompanies this distribution.
 *
 *  The Eclipse Public License is available at
 *  http://www.eclipse.org/legal/epl-v10.html
 *
 *  The Apache License v2.0 is available at
 *  http://www.opensource.org/licenses/apache2.0.php
 *
 *  You may elect to redistribute this code under either of these licenses.
 */
package io.vertx.router.tests.matcher;

import io.vertx.router.matcher.RouteMatcherBuilder;
import io.vertx.router.matcher.RegexParam;
import io.vertx.router.matcher.MatchRequest;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static io.vertx.router.tests.matcher.ExpectedMatch.route;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * What a routing gives for the routes of a router and the path of a request. It only uses the routing contracts:
 * no router, no HTTP request.
 * <p>
 * A test declares the routes of a router, then gives paths and the matches that are expected for each, see
 * {@link TestRouter} and {@link ExpectedMatch}. The values are as they are in the path, not decoded. A path is given
 * to the routing as it is: nothing is normalized.
 */
public class RouteMatcherTest {

  /**
   * Add a route with a path to the routing: it is matched by the trie, unless a subclass runs the tests with
   * something else.
   */
  protected void addPath(RouteMatcherBuilder<Integer> builder, Integer route, String path) {
    builder.addPath(route, path);
  }

  protected final TestRoute path(String path) {
    return (builder, route) -> addPath(builder, route, path);
  }

  protected static TestRoute regex(String regex, RegexParam... params) {
    return (builder, route) -> builder.addRegex(route, regex, Arrays.asList(params));
  }

  /**
   * @return a path param that the group at an index gives
   */
  protected static RegexParam group(String name, int index) {
    return RegexParam.of(name, index);
  }

  /**
   * @return a path param that the group with a name gives
   */
  protected static RegexParam named(String name, String group) {
    return RegexParam.of(name, group);
  }

  protected static TestRoute noPath() {
    return RouteMatcherBuilder::add;
  }

  protected final TestRoute[] paths(String... paths) {
    TestRoute[] routes = new TestRoute[paths.length];
    for (int i = 0; i < paths.length; i++) {
      routes[i] = path(paths[i]);
    }
    return routes;
  }

  /**
   * @return the request of a path
   */
  protected MatchRequest request(String path) {
    return new MockMatchRequest(path);
  }

  protected final TestRouter router(TestRoute... routes) {
    return new TestRouter(this::request, routes);
  }

  private void assertNotValid(TestRoute route) {
    assertThrows(IllegalArgumentException.class, () -> router(route));
  }

  // Exact paths: the whole path must match. A path without a final slash also takes one final slash, a path with
  // a final slash requires it.

  @Test
  public void testExactPath() {
    router(path("/blah"))
      .assertMatches("/blah", route(0))
      .assertNoMatch("/blahwibble", "/blah/wibble", "/blah/wibble/floob", "/bla", "/");
  }

  @Test
  public void testExactPathTakesOneFinalSlash() {
    router(path("/foo"))
      .assertMatches("/foo", route(0))
      .assertMatches("/foo/", route(0))
      .assertNoMatch("/foo/bar");
  }

  @Test
  public void testExactPathWithFinalSlash() {
    router(path("/foo/bar/"))
      .assertMatches("/foo/bar/", route(0))
      .assertNoMatch("/foo/bar", "/foo/bar/baz", "/foo/b", "/f");
  }

  @Test
  public void testRootPath() {
    router(path("/"))
      .assertMatches("/", route(0))
      .assertNoMatch("/a");
  }

  @Test
  public void testPathIsCaseSensitive() {
    router(path("/foo"))
      .assertNoMatch("/Foo", "/FOO");
  }

  // Prefix paths: a final * takes what remains, which is the rest. The prefix is compared as characters, not as
  // segments.

  @Test
  public void testPrefixPath() {
    router(path("/blah*"))
      .assertMatches("/blah", route(0).rest(""))
      .assertMatches("/blahwibble", route(0).rest("wibble"))
      .assertMatches("/blah/", route(0).rest("/"))
      .assertMatches("/blah/wibble/floob", route(0).rest("/wibble/floob"))
      .assertNoMatch("/bla", "/");
  }

  @Test
  public void testPrefixPathOnRoot() {
    router(path("/*"))
      .assertMatches("/", route(0).rest(""))
      .assertMatches("/abc", route(0).rest("abc"))
      .assertMatches("/abc/def", route(0).rest("abc/def"));
  }

  @Test
  public void testPrefixPathWithFinalSlash() {
    router(path("/some/path/*"))
      .assertMatches("/some/path/", route(0).rest(""))
      .assertMatches("/some/path/wibble", route(0).rest("wibble"))
      .assertMatches("/some/path/a/b", route(0).rest("a/b"))
      .assertNoMatch("/some/pathwibble", "/some/patha", "/some");
  }

  @Test
  public void testPrefixPathWithFinalSlashTakesMissingSlash() {
    router(path("/some/path/*"))
      .assertMatches("/some/path", route(0).missingSlash());
  }

  @Test
  public void testRestIsNotDecoded() {
    router(path("/c/*"))
      .assertMatches("/c/a%20b/c", route(0).rest("a%20b/c"));
  }

  // Path params: :name takes one or more characters other than /

  @Test
  public void testParam() {
    router(path("/:abc"))
      .assertMatches("/tim", route(0).param("abc", "tim"))
      .assertMatches("/tim/", route(0).param("abc", "tim"))
      .assertNoMatch("/tim/wibble", "/tim/wibble/blibble");
  }

  @Test
  public void testParamAfterLiteral() {
    router(path("/blah/:abc"))
      .assertMatches("/blah/tim", route(0).param("abc", "tim"))
      .assertNoMatch("/blah", "/blah/", "/blah/tim/foo");
  }

  @Test
  public void testParamBetweenLiterals() {
    router(path("/blah/:abc/foo"))
      .assertMatches("/blah/tim/foo", route(0).param("abc", "tim"))
      .assertNoMatch("/blah/tim", "/blah/tim/bar");
  }

  @Test
  public void testSeveralParams() {
    router(path("/blah/:abc/:def/:ghi"))
      .assertMatches("/blah/tim/julien/nick", route(0).param("abc", "tim").param("def", "julien").param("ghi", "nick"))
      .assertNoMatch("/blah/tim/julien");
    router(path("/blah/:abc/quux/:def/eep/:ghi"))
      .assertMatches("/blah/tim/quux/julien/eep/nick",
        route(0).param("abc", "tim").param("def", "julien").param("ghi", "nick"));
  }

  @Test
  public void testParamWithFinalSlash() {
    router(path("/foo/:id/"))
      .assertMatches("/foo/1/", route(0).param("id", "1"))
      .assertNoMatch("/foo/1");
  }

  @Test
  public void testParamNameWithUnderscore() {
    router(path("/:account_id"))
      .assertMatches("/foo", route(0).param("account_id", "foo"));
  }

  @Test
  public void testParamValueIsNotDecoded() {
    router(path("/b/:p"))
      .assertMatches("/b/a%20b", route(0).param("p", "a%20b"))
      .assertMatches("/b/a+b", route(0).param("p", "a+b"))
      .assertMatches("/b/Hello%2FWorld!", route(0).param("p", "Hello%2FWorld!"));
  }

  @Test
  public void testParamsInSegment() {
    router(path("/flights/:from-:to"))
      .assertMatches("/flights/LAX-SFO", route(0).param("from", "LAX").param("to", "SFO"));
  }

  @Test
  public void testParamNameStopsAtDash() {
    // the param is my, followed by -id
    router(path("/foo/:my-id"))
      .assertMatches("/foo/123-id", route(0).param("my", "123"))
      .assertNoMatch("/foo/123");
  }

  @Test
  public void testParamsInSegmentAreGreedy() {
    router(path("/files/:name.:ext"))
      .assertMatches("/files/a.gz", route(0).param("ext", "gz").param("name", "a"))
      .assertMatches("/files/a.tar.gz", route(0).param("ext", "gz").param("name", "a.tar"))
      .assertNoMatch("/files/a.", "/files/.b", "/files/ab");
  }

  @Test
  public void testParamWithLiteralSuffix() {
    router(path("/file/:name.json"))
      .assertMatches("/file/a.json", route(0).param("name", "a"))
      .assertMatches("/file/a.b.json", route(0).param("name", "a.b"))
      .assertNoMatch("/file/.json", "/file/ajson");
  }

  @Test
  public void testAdjacentParams() {
    router(path("/blah/:a:foo"))
      .assertMatches("/blah/xy", route(0).param("a", "x").param("foo", "y"))
      .assertMatches("/blah/xyz", route(0).param("a", "xy").param("foo", "z"))
      .assertNoMatch("/blah/x");
  }

  @Test
  public void testParamAfterLiteralInSegment() {
    router(path("/id:foo"))
      .assertMatches("/idbar", route(0).param("foo", "bar"))
      .assertNoMatch("/id");
  }

  // A path param followed by *

  @Test
  public void testParamThenRest() {
    router(path("/foo/:id/*"))
      .assertMatches("/foo/1/", route(0).param("id", "1").rest(""))
      .assertMatches("/foo/1/x/y", route(0).param("id", "1").rest("x/y"))
      .assertNoMatch("/foo", "/foo/");
  }

  @Test
  public void testParamThenRestTakesMissingSlash() {
    router(path("/foo/:id/*"))
      .assertMatches("/foo/1", route(0).param("id", "1").missingSlash());
  }

  @Test
  public void testParamThenRestInSegment() {
    router(path("/v/:version*"))
      .assertMatches("/v/12", route(0).param("version", "12").rest(""))
      .assertMatches("/v/1/files", route(0).param("version", "1").rest("/files"))
      .assertNoMatch("/v/");
  }

  // Typed path params, :name::type

  @Test
  public void testIntegerParam() {
    router(path("/blah/:id::integer"))
      .assertMatches("/blah/123", route(0).param("id", "123"))
      .assertMatches("/blah/-5", route(0).param("id", "-5"))
      .assertNoMatch("/blah/abc", "/blah/12abc", "/blah/1.5");
  }

  @Test
  public void testNumberParam() {
    router(path("/blah/:val::number"))
      .assertMatches("/blah/3.14", route(0).param("val", "3.14"))
      .assertMatches("/blah/10", route(0).param("val", "10"))
      .assertMatches("/blah/-2.5", route(0).param("val", "-2.5"))
      .assertNoMatch("/blah/3.", "/blah/abc");
  }

  @Test
  public void testBooleanParam() {
    router(path("/flag/:enabled::boolean"))
      .assertMatches("/flag/true", route(0).param("enabled", "true"))
      .assertMatches("/flag/false", route(0).param("enabled", "false"))
      .assertNoMatch("/flag/TRUE", "/flag/yes");
  }

  @Test
  public void testUuidParam() {
    router(path("/blah/:id::uuid"))
      .assertMatches("/blah/123e4567-e89b-12d3-a456-426614174000",
        route(0).param("id", "123e4567-e89b-12d3-a456-426614174000"))
      .assertMatches("/blah/123E4567-E89B-12D3-A456-426614174000",
        route(0).param("id", "123E4567-E89B-12D3-A456-426614174000"))
      .assertNoMatch("/blah/123e4567-e89b-12d3-a456", "/blah/123e4567-e89b-12d3-a456-42661417400z");
  }

  @Test
  public void testTypedAndUntypedParams() {
    router(path("/cat/:type/:id::integer"))
      .assertMatches("/cat/tools/42", route(0).param("id", "42").param("type", "tools"))
      .assertNoMatch("/cat/tools/drill");
  }

  @Test
  public void testParamNamedLikeType() {
    router(path("/blah/:integer"))
      .assertMatches("/blah/abc", route(0).param("integer", "abc"));
  }

  @Test
  public void testTypedParamsInSegment() {
    router(path("/t/:a::integer-:b::integer"))
      .assertMatches("/t/1-2", route(0).param("a", "1").param("b", "2"))
      .assertMatches("/t/-1--2", route(0).param("a", "-1").param("b", "-2"))
      .assertNoMatch("/t/1-x");
  }

  @Test
  public void testTypedParamThenRest() {
    router(path("/blah/:id::integer/*"))
      .assertMatches("/blah/42/sub/path", route(0).param("id", "42").rest("sub/path"))
      .assertNoMatch("/blah/abc/sub/path");
  }

  // Paths that are not valid

  @Test
  public void testParamNameNotValid() {
    assertNotValid(path("/blah/:!!!/"));
  }

  @Test
  public void testParamDeclaredTwice() {
    assertNotValid(path("/blah/:abc/:abc"));
    assertNotValid(path("/blah/:id::integer/:id"));
  }

  @Test
  public void testParamTypeUnknown() {
    assertNotValid(path("/blah/:id::foo"));
  }

  @Test
  public void testRegexNotValid() {
    assertNotValid(regex("/blah/("));
  }

  // Several routes match a path: each is given, in the order of the routes

  @Test
  public void testSamePathSeveralTimes() {
    router(paths("/blah", "/blah", "/blah"))
      .assertMatches("/blah", route(0), route(1), route(2));
    router(paths("/test/:p", "/test/:p", "/test/:p"))
      .assertMatches("/test/abc", route(0).param("p", "abc"), route(1).param("p", "abc"), route(2).param("p", "abc"));
  }

  @Test
  public void testSameParamPathWithOtherNames() {
    router(paths("/foo/:param1", "/foo/:param2"))
      .assertMatches("/foo/bar", route(0).param("param1", "bar"), route(1).param("param2", "bar"));
  }

  @Test
  public void testExactPathAndParamBothMatch() {
    router(paths("/users/me", "/users/:id"))
      .assertMatches("/users/me", route(0), route(1).param("id", "me"))
      .assertMatches("/users/42", route(1).param("id", "42"));
    router(paths("/users/:id", "/users/me"))
      .assertMatches("/users/me", route(0).param("id", "me"), route(1));
  }

  @Test
  public void testParamFirst() {
    router(paths("/:p/*", "/:p/test"))
      .assertMatches("/abc/test", route(0).param("p", "abc").rest("test"), route(1).param("p", "abc"));
  }

  @Test
  public void testMatchingRoutesAreGivenInOrder() {
    router(paths("/x/:p/*", "/x/:p/test", "/x/a/test", "/x/*"))
      .assertMatches("/x/a/test",
        route(0).param("p", "a").rest("test"),
        route(1).param("p", "a"),
        route(2),
        route(3).rest("a/test"))
      .assertMatches("/x/a/", route(0).param("p", "a").rest(""), route(3).rest("a/"))
      .assertMatches("/x/b/test",
        route(0).param("p", "b").rest("test"),
        route(1).param("p", "b"),
        route(3).rest("b/test"))
      .assertNoMatch("/y");
  }

  @Test
  public void testRoutesThatDoNotMatchAreSkipped() {
    router(paths("/a", "/b", "/a/*", "/c", "/a"))
      .assertMatches("/a", route(0), route(2).missingSlash(), route(4))
      .assertMatches("/b", route(1))
      .assertMatches("/c", route(3));
  }

  // Routes with a regex: the regex takes the whole path, as it is provided

  @Test
  public void testRegex() {
    router(regex("\\/([^\\/]+)\\/([^\\/]+)", group("first", 0), group("second", 1)))
      .assertMatches("/dog/cat", route(0).param("first", "dog").param("second", "cat"))
      .assertNoMatch("/dog", "/dog/cat/", "/dog/cat/bird");
  }

  @Test
  public void testRegexWithoutParam() {
    router(regex("/users/\\d+"))
      .assertMatches("/users/42", route(0))
      .assertNoMatch("/users/42/", "/users/me");
    router(regex("/users/(\\d+)"))
      .assertMatches("/users/42", route(0));
  }

  @Test
  public void testRegexParamOfSomeGroups() {
    router(regex("\\/([^\\/]+)\\/([^\\/]+)", group("second", 1)))
      .assertMatches("/dog/cat", route(0).param("second", "cat"));
  }

  @Test
  public void testRegexParamOfNamedGroup() {
    router(regex("\\/(?<name>[^\\/]+)\\/(?<surname>[^\\/]+)", named("first", "name"), named("last", "surname")))
      .assertMatches("/joe/doe", route(0).param("first", "joe").param("last", "doe"));
  }

  @Test
  public void testRegexSeveralParamsOfOneGroup() {
    router(regex("\\/(?<name>[^\\/]+)", named("name", "name"), group("param0", 0)))
      .assertMatches("/joe", route(0).param("name", "joe").param("param0", "joe"));
  }

  @Test
  public void testRegexWithGroupThatDoesNotTakePart() {
    router(regex("/x(/(\\d+))?", group("outer", 0), group("inner", 1)))
      .assertMatches("/x", route(0))
      .assertMatches("/x/1", route(0).param("inner", "1").param("outer", "/1"));
  }

  @Test
  public void testRegexParamOfGroupThatDoesNotExist() {
    assertNotValid(regex("\\/([^\\/]+)", group("first", 0), group("second", 1)));
    assertNotValid(regex("\\/(?<name>[^\\/]+)", named("first", "surname")));
  }

  // Routes without a path: they match any path

  @Test
  public void testNoPath() {
    router(noPath())
      .assertMatches("/", route(0))
      .assertMatches("/any/path", route(0));
  }

  @Test
  public void testNoRoute() {
    router()
      .assertNoMatch("/", "/any/path");
  }

  // Routes of every kind in one router

  @Test
  public void testMixedRoutes() {
    router(noPath(), path("/users/me"), path("/users/:id"), regex("/users/(\\d+)", group("n", 0)), path("/users/*"),
      path("/"), noPath())
      .assertMatches("/users/me", route(0), route(1), route(2).param("id", "me"), route(4).rest("me"), route(6))
      .assertMatches("/users/42",
        route(0),
        route(2).param("id", "42"),
        route(3).param("n", "42"),
        route(4).rest("42"),
        route(6))
      .assertMatches("/users/a/b", route(0), route(4).rest("a/b"), route(6))
      .assertMatches("/", route(0), route(5), route(6))
      .assertMatches("/other", route(0), route(6));
  }

  @Test
  public void testRegexBetweenPaths() {
    router(path("/a/:p"), regex("/a/(.*)", group("all", 0)), path("/a/*"))
      .assertMatches("/a/b", route(0).param("p", "b"), route(1).param("all", "b"), route(2).rest("b"))
      .assertMatches("/a/b/c", route(1).param("all", "b/c"), route(2).rest("b/c"));
  }
}
