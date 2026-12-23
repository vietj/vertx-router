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

import io.vertx.router.path.PathSyntax;
import io.vertx.router.path.pattern.PathPattern;
import org.junit.jupiter.api.Test;

import static io.vertx.router.tests.path.PatternDsl.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class VertxWebSyntaxTest {

  private static void assertParse(String path, PathPattern expected) {
    assertEquals(expected, PathSyntax.VERTX_WEB.parse(path));
  }

  private static void assertInvalid(String path) {
    assertThrows(IllegalArgumentException.class, () -> PathSyntax.VERTX_WEB.parse(path));
  }

  @Test
  public void testExactPath() {
    assertParse("/foo", pattern().segment("foo").optionalSlash());
    assertParse("/foo/bar", pattern()
      .segment("foo")
      .segment("bar")
      .optionalSlash());
  }

  @Test
  public void testExactPathWithTrailingSlash() {
    assertParse("/foo/", pattern()
      .segment("foo")
      .segment()
      .exact());
    assertParse("/foo/bar/", pattern()
      .segment("foo")
      .segment("bar")
      .segment()
      .exact());
  }

  @Test
  public void testRoot() {
    assertParse("/", pattern().segment().exact());
  }

  @Test
  public void testEmptySegment() {
    assertParse("/foo//bar", pattern()
      .segment("foo")
      .segment()
      .segment("bar")
      .optionalSlash());
  }

  @Test
  public void testAny() {
    assertParse("/*", pattern().segment().any());
    assertParse("/foo/*", pattern()
      .segment("foo")
      .segment()
      .any());
    assertParse("/foo*", pattern().segment("foo").any());
    assertParse("/foo/bar/*", pattern()
      .segment("foo")
      .segment("bar")
      .segment()
      .any());
  }

  @Test
  public void testStarIsOnlyAWildcardAtTheEnd() {
    assertParse("/a/*/b", pattern()
      .segment("a")
      .segment("*")
      .segment("b")
      .optionalSlash());
    assertParse("/foo*/bar", pattern()
      .segment("foo*")
      .segment("bar")
      .optionalSlash());
    assertParse("/a/*/", pattern()
      .segment("a")
      .segment("*")
      .segment()
      .exact());
    assertParse("/a/**", pattern()
      .segment("a")
      .segment("*")
      .any());
  }

  @Test
  public void testParam() {
    assertParse("/foo/:id", pattern()
      .segment("foo")
      .segment(segment -> segment.text("id"))
      .optionalSlash());
    assertParse("/foo/:id/", pattern()
      .segment("foo")
      .segment(segment -> segment.text("id"))
      .segment()
      .exact());
    assertParse("/:a/x/:b", pattern()
      .segment(segment -> segment.text("a"))
      .segment("x")
      .segment(segment -> segment.text("b"))
      .optionalSlash());
  }

  @Test
  public void testParamName() {
    assertParse("/:aZ_09", pattern().segment(segment -> segment.text("aZ_09")).optionalSlash());
    assertParse("/:0", pattern().segment(segment -> segment.text("0")).optionalSlash());
  }

  @Test
  public void testParamWithAny() {
    assertParse("/foo/:id/*", pattern()
      .segment("foo")
      .segment(segment -> segment.text("id"))
      .segment()
      .any());
    assertParse("/v/:version*", pattern()
      .segment("v")
      .segment(segment -> segment.text("version"))
      .any());
  }

  @Test
  public void testParamsInSegment() {
    assertParse("/flights/:from-:to", pattern()
      .segment("flights")
      .segment(segment -> segment.text("from").literal("-").text("to"))
      .optionalSlash());
    assertParse("/files/:name.:ext", pattern()
      .segment("files")
      .segment(segment -> segment.text("name").literal(".").text("ext"))
      .optionalSlash());
    assertParse("/file/:name.json", pattern()
      .segment("file")
      .segment(segment -> segment.text("name").literal(".json"))
      .optionalSlash());
    assertParse("/a-:id", pattern().segment(segment -> segment.literal("a-").text("id")).optionalSlash());
  }

  @Test
  public void testAdjacentParams() {
    assertParse("/blah/:a:foo", pattern()
      .segment("blah")
      .segment(segment -> segment.text("a").text("foo"))
      .optionalSlash());
  }

  @Test
  public void testTypedParam() {
    assertParse("/:id::integer", pattern().segment(segment -> segment.integer("id")).optionalSlash());
    assertParse("/:id::number", pattern().segment(segment -> segment.number("id")).optionalSlash());
    assertParse("/:id::boolean", pattern().segment(segment -> segment.bool("id")).optionalSlash());
    assertParse("/:id::uuid", pattern().segment(segment -> segment.uuid("id")).optionalSlash());
  }

  @Test
  public void testTypedParamsInSegment() {
    assertParse("/t/:a::integer-:b::integer", pattern()
      .segment("t")
      .segment(segment -> segment.integer("a").literal("-").integer("b"))
      .optionalSlash());
    assertParse("/v/:n::integer*", pattern()
      .segment("v")
      .segment(segment -> segment.integer("n"))
      .any());
    assertParse("/:a::integer:b", pattern().segment(segment -> segment.integer("a").text("b")).optionalSlash());
  }

  @Test
  public void testPathMustStartWithSlash() {
    assertInvalid("");
    assertInvalid("foo");
    assertInvalid("*");
    assertInvalid(":id");
  }

  @Test
  public void testInvalidParamName() {
    assertInvalid("/:");
    assertInvalid("/foo/:/bar");
    assertInvalid("/:-a");
    assertInvalid("/a:");
    assertInvalid("/::integer");
    assertInvalid("/:id::");
    assertInvalid("/:id::/foo");
    assertInvalid("/:id:::integer");
  }

  @Test
  public void testUnknownParamType() {
    assertInvalid("/:id::string");
    assertInvalid("/:id::Integer");
    assertInvalid("/:id::integer2");
  }

  @Test
  public void testDuplicateParamName() {
    assertInvalid("/:id/:id");
    assertInvalid("/:id-:id");
    assertInvalid("/:id/:id::integer");
  }
}
