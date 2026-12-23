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

import io.vertx.router.path.pattern.Literal;
import io.vertx.router.path.pattern.Part;
import io.vertx.router.path.pattern.PathPattern;
import io.vertx.router.path.pattern.Segment;
import io.vertx.router.path.pattern.TextParam;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The pathname syntax of the <a href="https://urlpattern.spec.whatwg.org/">URL Pattern standard</a>, e.g.
 * {@code /users/:id}, {@code /users/:id?}, {@code /items/:id(\d+)} or {@code /files/*}.
 * <p>
 * A pathname is parsed to a regex, as the standard defines, and to patterns when they express it: a pathname
 * made of text and names. An optional group gives a pattern with it and a pattern without it.
 * <p>
 * The pathname is taken as it is written: it is not normalized nor percent-encoded.
 */
public final class UrlPatternSyntax {

  // What a name matches
  private static final String SEGMENT_WILDCARD = "[^/]+?";
  // What * matches
  private static final String FULL_WILDCARD = ".*";
  // An optional group doubles the patterns
  private static final int MAX_PATTERNS = 16;

  private final String regex;
  private final List<String> groups;
  private final List<PathPattern> patterns;

  private UrlPatternSyntax(String regex, List<String> groups, List<PathPattern> patterns) {
    this.regex = regex;
    this.groups = groups;
    this.patterns = patterns;
  }

  /**
   * Parse the pathname of a URL pattern.
   *
   * @throws IllegalArgumentException when the pathname is not valid
   */
  public static UrlPatternSyntax parse(String pathname) {
    List<Group> parsed = new Parser(pathname).parse();
    StringBuilder regex = new StringBuilder();
    List<String> groups = new ArrayList<>();
    for (Group group : parsed) {
      group.appendTo(regex);
      if (group.name != null) {
        groups.add(group.name);
      }
    }
    return new UrlPatternSyntax(regex.toString(), List.copyOf(groups), List.copyOf(patterns(parsed)));
  }

  /**
   * @return the regex that matches the pathname
   */
  public String regex() {
    return regex;
  }

  /**
   * @return the name of each group of the regex, in order: a group without a name is named after its position
   *         among them, from {@code 0}
   */
  public List<String> groups() {
    return groups;
  }

  /**
   * @return the patterns that match the pathname: a path matches one of them at most. None when patterns do not
   *         express the pathname
   */
  public List<PathPattern> patterns() {
    return patterns;
  }

  private enum Type {
    TEXT, REGEX, SEGMENT_WILDCARD, FULL_WILDCARD
  }

  /**
   * A part of a pathname: a text, or what a group matches between a prefix and a suffix.
   */
  private static final class Group {

    final Type type;
    // The text or the regex
    final String value;
    // Nothing, ?, + or *
    final char modifier;
    // The name of what the group matches, null for a text
    final String name;
    final String prefix;
    final String suffix;

    Group(Type type, String value, char modifier, String name, String prefix, String suffix) {
      this.type = type;
      this.value = value;
      this.modifier = modifier;
      this.name = name;
      this.prefix = prefix;
      this.suffix = suffix;
    }

    boolean repeats() {
      return modifier == '+' || modifier == '*';
    }

    void appendTo(StringBuilder regex) {
      if (type == Type.TEXT) {
        if (modifier == 0) {
          appendText(regex, value);
        } else {
          appendText(regex.append("(?:"), value);
          regex.append(')').append(modifier);
        }
        return;
      }
      String matched = type == Type.SEGMENT_WILDCARD ? SEGMENT_WILDCARD : type == Type.FULL_WILDCARD ? FULL_WILDCARD : value;
      if (prefix.isEmpty() && suffix.isEmpty()) {
        if (repeats()) {
          regex.append("((?:").append(matched).append(')').append(modifier).append(')');
        } else {
          regex.append('(').append(matched).append(')');
          if (modifier != 0) {
            regex.append(modifier);
          }
        }
        return;
      }
      appendText(regex.append("(?:"), prefix);
      if (repeats()) {
        // the group takes all the repetitions, with what separates them
        regex.append("((?:").append(matched).append(")(?:");
        appendText(regex, suffix);
        appendText(regex, prefix);
        regex.append("(?:").append(matched).append("))*)");
        appendText(regex, suffix);
        regex.append(')');
        if (modifier == '*') {
          regex.append('?');
        }
      } else {
        regex.append('(').append(matched).append(')');
        appendText(regex, suffix);
        regex.append(')');
        if (modifier != 0) {
          regex.append(modifier);
        }
      }
    }

    private static void appendText(StringBuilder regex, String text) {
      for (int i = 0; i < text.length(); i++) {
        char c = text.charAt(i);
        if (".+*?^${}()[]|\\".indexOf(c) != -1) {
          regex.append('\\');
        }
        regex.append(c);
      }
    }
  }

  /**
   * The patterns of the groups, none when patterns do not express them: a group with a regex, a wildcard or
   * a repetition, a name that follows a name, a pathname without its first slash, or optional groups that give
   * two patterns a same path can match.
   */
  private static List<PathPattern> patterns(List<Group> groups) {
    List<Integer> optionals = new ArrayList<>();
    for (int i = 0; i < groups.size(); i++) {
      Group group = groups.get(i);
      if (group.type == Type.REGEX || group.type == Type.FULL_WILDCARD || group.repeats()) {
        return List.of();
      }
      if (group.modifier == '?') {
        optionals.add(i);
      }
    }
    if (1 << optionals.size() > MAX_PATTERNS) {
      return List.of();
    }
    List<PathPattern> patterns = new ArrayList<>();
    // paths of different lengths cannot match a same path
    Set<Integer> lengths = new HashSet<>();
    for (int choice = 0; choice < 1 << optionals.size(); choice++) {
      List<Group> chosen = new ArrayList<>(groups);
      for (int i = optionals.size() - 1; i >= 0; i--) {
        if ((choice & 1 << i) == 0) {
          chosen.remove((int) optionals.get(i));
        }
      }
      PathPattern pattern = pattern(chosen);
      if (pattern == null || !lengths.add(pattern.segments().size())) {
        return List.of();
      }
      patterns.add(pattern);
    }
    return patterns;
  }

  private static PathPattern pattern(List<Group> groups) {
    SegmentsBuilder builder = new SegmentsBuilder();
    for (Group group : groups) {
      boolean valid;
      if (group.type == Type.TEXT) {
        valid = builder.text(group.value);
      } else {
        valid = builder.text(group.prefix) && builder.param(group.name) && builder.text(group.suffix);
      }
      if (!valid) {
        return null;
      }
    }
    return builder.build();
  }

  private static final class SegmentsBuilder {

    private final List<Segment> segments = new ArrayList<>();
    // The parts of the current segment, null before the first slash
    private List<Part> parts;
    private final StringBuilder literal = new StringBuilder();
    private boolean afterParam;

    boolean text(String text) {
      for (int i = 0; i < text.length(); i++) {
        char c = text.charAt(i);
        if (c == '/') {
          endSegment();
          parts = new ArrayList<>();
        } else if (parts == null) {
          return false;
        } else {
          literal.append(c);
          afterParam = false;
        }
      }
      return true;
    }

    boolean param(String name) {
      if (parts == null || afterParam) {
        return false;
      }
      endLiteral();
      parts.add(new TextParam(name, false));
      afterParam = true;
      return true;
    }

    PathPattern build() {
      if (parts == null) {
        return null;
      }
      endSegment();
      return new PathPattern(segments, PathPattern.End.EXACT);
    }

    private void endSegment() {
      if (parts != null) {
        endLiteral();
        segments.add(new Segment(parts));
        afterParam = false;
      }
    }

    private void endLiteral() {
      if (literal.length() > 0) {
        parts.add(new Literal(literal.toString()));
        literal.setLength(0);
      }
    }
  }

  /**
   * Parses a pathname as the standard does: a name or a regex takes the slash before it as its prefix, and
   * braces say the prefix and the suffix otherwise.
   */
  private static final class Parser {

    private final String pathname;
    private int pos;
    private final List<Group> groups = new ArrayList<>();
    private final Set<String> names = new HashSet<>();
    private final StringBuilder pendingText = new StringBuilder();
    private int nextNumericName;

    Parser(String pathname) {
      this.pathname = pathname;
    }

    List<Group> parse() {
      while (pos < pathname.length()) {
        char c = pathname.charAt(pos);
        if (c == '{') {
          pos++;
          String prefix = text();
          String name = name();
          String regex = name != null ? regex() : isMatcher() ? matcher() : null;
          String suffix = text();
          if (pos == pathname.length() || pathname.charAt(pos) != '}') {
            throw invalid("Missing }");
          }
          pos++;
          add(prefix, name, regex, suffix, modifier());
        } else if (c == ':' || c == '(' || c == '*') {
          String name = name();
          String regex = name != null ? regex() : matcher();
          add("", name, regex, "", modifier());
        } else if (c == '}' || c == '+' || c == '?') {
          throw invalid("Unexpected " + c);
        } else if (c == '/') {
          pos++;
          if (isNameOrMatcher()) {
            String name = name();
            String regex = name != null ? regex() : matcher();
            add("/", name, regex, "", modifier());
          } else {
            pendingText.append('/');
          }
        } else {
          pendingText.append(character());
        }
      }
      endPendingText();
      return groups;
    }

    private IllegalArgumentException invalid(String message) {
      return new IllegalArgumentException(message + " at " + pos + " in " + pathname);
    }

    private boolean isMatcher() {
      return pos < pathname.length() && (pathname.charAt(pos) == '(' || pathname.charAt(pos) == '*');
    }

    private boolean isNameOrMatcher() {
      return isMatcher() || pos < pathname.length() && pathname.charAt(pos) == ':';
    }

    // A character of text, that a backslash can escape
    private String character() {
      if (pathname.charAt(pos) == '\\') {
        pos++;
        if (pos == pathname.length()) {
          throw invalid("Nothing to escape");
        }
      }
      int codePoint = pathname.codePointAt(pos);
      pos += Character.charCount(codePoint);
      return new String(Character.toChars(codePoint));
    }

    private String text() {
      StringBuilder text = new StringBuilder();
      while (pos < pathname.length() && "{}:(*+?".indexOf(pathname.charAt(pos)) == -1) {
        text.append(character());
      }
      return text.toString();
    }

    // The name at the position, null when there is none
    private String name() {
      if (pos == pathname.length() || pathname.charAt(pos) != ':') {
        return null;
      }
      int from = ++pos;
      while (pos < pathname.length()) {
        int codePoint = pathname.codePointAt(pos);
        boolean valid = codePoint == '$' || codePoint == '_'
          || (pos == from ? Character.isUnicodeIdentifierStart(codePoint) : Character.isUnicodeIdentifierPart(codePoint) && !Character.isIdentifierIgnorable(codePoint));
        if (!valid) {
          break;
        }
        pos += Character.charCount(codePoint);
      }
      if (pos == from) {
        throw invalid("Missing name");
      }
      return pathname.substring(from, pos);
    }

    // The regex or the * at the position
    private String matcher() {
      if (pathname.charAt(pos) == '*') {
        pos++;
        return FULL_WILDCARD;
      }
      return regex();
    }

    // The regex at the position, null when there is none
    private String regex() {
      if (pos == pathname.length() || pathname.charAt(pos) != '(') {
        return null;
      }
      int from = ++pos;
      int depth = 1;
      while (depth > 0) {
        if (pos == pathname.length()) {
          throw invalid("Missing )");
        }
        char c = pathname.charAt(pos);
        if (c > 127) {
          throw invalid("A regex has ASCII characters only");
        }
        if (c == '?' && pos == from) {
          throw invalid("A regex cannot start with ?");
        }
        if (c == '\\') {
          pos++;
          if (pos == pathname.length() || pathname.charAt(pos) > 127) {
            throw invalid("Nothing to escape");
          }
        } else if (c == ')') {
          depth--;
        } else if (c == '(') {
          depth++;
          if (pos + 1 == pathname.length() || pathname.charAt(pos + 1) != '?') {
            throw invalid("A regex cannot have a capturing group");
          }
        }
        pos++;
      }
      if (pos - 1 == from) {
        throw invalid("Missing regex");
      }
      return pathname.substring(from, pos - 1);
    }

    private char modifier() {
      if (pos < pathname.length() && "?+*".indexOf(pathname.charAt(pos)) != -1) {
        return pathname.charAt(pos++);
      }
      return 0;
    }

    private void add(String prefix, String name, String regex, String suffix, char modifier) {
      if (name == null && regex == null) {
        if (modifier == 0) {
          // braces around a text
          pendingText.append(prefix);
          return;
        }
        endPendingText();
        if (!prefix.isEmpty()) {
          groups.add(new Group(Type.TEXT, prefix, modifier, null, "", ""));
        }
        return;
      }
      endPendingText();
      Type type;
      if (regex == null || regex.equals(SEGMENT_WILDCARD)) {
        type = Type.SEGMENT_WILDCARD;
      } else if (regex.equals(FULL_WILDCARD)) {
        type = Type.FULL_WILDCARD;
      } else {
        type = Type.REGEX;
      }
      if (name == null) {
        name = Integer.toString(nextNumericName++);
      }
      if (!names.add(name)) {
        throw invalid("Cannot use the name " + name + " more than once");
      }
      groups.add(new Group(type, regex, modifier, name, prefix, suffix));
    }

    private void endPendingText() {
      if (pendingText.length() > 0) {
        groups.add(new Group(Type.TEXT, pendingText.toString(), (char) 0, null, "", ""));
        pendingText.setLength(0);
      }
    }
  }
}
