/*
 * Copyright 2025 Red Hat, Inc.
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
package io.vertx.router.matcher.impl;

import io.vertx.router.matcher.PathMatcher;
import io.vertx.router.matcher.PathMatch;
import io.vertx.router.matcher.RegexParam;
import io.vertx.router.matcher.MatchRequest;


import java.util.List;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Matches the regex of a route, as provided: the regex takes the whole path, and its groups give the path params
 * of the route.
 */
public final class RegexPathMatcher implements PathMatcher {

  private final Pattern pattern;
  private final RegexParam[] params;

  /**
   * @param params the path params that the groups of the regex give
   * @throws IllegalArgumentException when the regex is not valid, or when it does not have the group of a param
   */
  public RegexPathMatcher(String regex, List<RegexParam> list) {
    Pattern pattern = Pattern.compile(regex);
    RegexParam[] params = list.toArray(new RegexParam[0]);
    int groupCount = pattern.matcher("").groupCount();
    Predicate<String> hasGroup = hasGroup(regex);
    for (RegexParam param : params) {
      if (param.group() != null ? !hasGroup.test(param.group()) : param.index() < 0 || param.index() >= groupCount) {
        throw new IllegalArgumentException("No group " + (param.group() != null ? param.group() : param.index()) + " in " + regex);
      }
    }
    this.pattern = pattern;
    this.params = params;
  }

  /**
   * Gives what tells whether a regex has a group with a given name.
   * <p>
   * A matcher only tells its groups after a match, and throws an {@code IllegalArgumentException} for a name that
   * is not a group. The regex is wrapped as {@code (?:regex\n)|} so that it matches the empty string with the same
   * groups; the line break ends a comment the regex can end with.
   */
  private static Predicate<String> hasGroup(String regex) {
    Matcher m = Pattern.compile("(?:" + regex + "\n)|").matcher("");
    m.matches();
    return name -> {
      try {
        m.group(name);
        return true;
      } catch (IllegalArgumentException e) {
        return false;
      }
    };
  }

  @Override
  public PathMatch match(MatchRequest request) {
    String path = request.path();
    if (path == null) {
      return null;
    }
    Matcher m = pattern.matcher(path);
    if (!m.matches()) {
      return null;
    }
    return response -> {
      // a regex has no rest
      response.rest(path, -1, false);
      for (RegexParam param : params) {
        String value = param.group() != null ? m.group(param.group()) : m.group(param.index() + 1);
        if (value != null) {
          response.param(param, value);
        }
      }
    };
  }
}
