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

import io.vertx.router.path.pattern.BooleanParam;
import io.vertx.router.path.pattern.IntegerParam;
import io.vertx.router.path.pattern.Literal;
import io.vertx.router.path.pattern.NumberParam;
import io.vertx.router.path.pattern.Part;
import io.vertx.router.path.pattern.PathPattern;
import io.vertx.router.path.pattern.Segment;
import io.vertx.router.path.pattern.TextParam;
import io.vertx.router.path.pattern.UuidParam;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * A DSL for building patterns in tests, e.g. {@code /users/:id} is
 * <pre>
 * pattern()
 *   .segment("users")
 *   .segment(segment -> segment.text("id"))
 *   .optionalSlash()
 * </pre>
 * Params are greedy, unless said otherwise.
 */
public final class PatternDsl {

  private PatternDsl() {
  }

  /**
   * @return a builder of pattern, ended by {@link PatternBuilder#exact()}, {@link PatternBuilder#optionalSlash()}
   *         or {@link PatternBuilder#any()}
   */
  public static PatternBuilder pattern() {
    return new PatternBuilder();
  }

  public static final class PatternBuilder {

    private final List<Segment> segments = new ArrayList<>();

    private PatternBuilder() {
    }

    public PatternBuilder segment(Consumer<SegmentBuilder> config) {
      SegmentBuilder builder = new SegmentBuilder();
      config.accept(builder);
      segments.add(new Segment(builder.parts));
      return this;
    }

    /**
     * Add a segment made of a single literal.
     */
    public PatternBuilder segment(String literal) {
      return segment(segment -> segment.literal(literal));
    }

    /**
     * Add an empty segment.
     */
    public PatternBuilder segment() {
      return segment(segment -> {
      });
    }

    /**
     * @return the pattern, the path ends where the pattern ends
     */
    public PathPattern exact() {
      return new PathPattern(segments, PathPattern.End.EXACT);
    }

    /**
     * @return the pattern, the path ends where the pattern ends or has one extra trailing slash
     */
    public PathPattern optionalSlash() {
      return new PathPattern(segments, PathPattern.End.OPTIONAL_SLASH);
    }

    /**
     * @return the pattern, everything that remains in the path matches
     */
    public PathPattern any() {
      return new PathPattern(segments, PathPattern.End.ANY);
    }
  }

  public static final class SegmentBuilder {

    private final List<Part> parts = new ArrayList<>();

    private SegmentBuilder() {
    }

    public SegmentBuilder literal(String value) {
      parts.add(new Literal(value));
      return this;
    }

    public SegmentBuilder text(String name) {
      return text(name, true);
    }

    public SegmentBuilder text(String name, boolean greedy) {
      parts.add(new TextParam(name, greedy));
      return this;
    }

    public SegmentBuilder integer(String name) {
      return integer(name, true);
    }

    public SegmentBuilder integer(String name, boolean greedy) {
      parts.add(new IntegerParam(name, greedy));
      return this;
    }

    public SegmentBuilder number(String name) {
      return number(name, true);
    }

    public SegmentBuilder number(String name, boolean greedy) {
      parts.add(new NumberParam(name, greedy));
      return this;
    }

    public SegmentBuilder bool(String name) {
      return bool(name, true);
    }

    public SegmentBuilder bool(String name, boolean greedy) {
      parts.add(new BooleanParam(name, greedy));
      return this;
    }

    public SegmentBuilder uuid(String name) {
      return uuid(name, true);
    }

    public SegmentBuilder uuid(String name, boolean greedy) {
      parts.add(new UuidParam(name, greedy));
      return this;
    }
  }
}
