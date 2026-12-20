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

import io.vertx.router.matcher.PathParam;
import io.vertx.router.matcher.MatchResponse;

/**
 * A routing response that keeps what a match gives, as an {@link ExpectedMatch}.
 */
final class MockMatchResponse implements MatchResponse {

  private final ExpectedMatch match;

  /**
   * @param index the position of the route that matches
   */
  MockMatchResponse(int index) {
    this.match = ExpectedMatch.route(index);
  }

  @Override
  public void rest(String path, int restIndex, boolean missingSlash) {
    if (restIndex != -1) {
      if (missingSlash) {
        match.missingSlash();
      } else {
        match.rest(path.substring(restIndex));
      }
    }
  }

  @Override
  public void param(PathParam param, String value) {
    match.param(param.name(), value);
  }

  /**
   * @return what the match gave
   */
  ExpectedMatch match() {
    return match;
  }
}
