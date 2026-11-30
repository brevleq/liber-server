/*
 * Copyright (c) 2020 - 2026 Hudson Orsine Assumpção.
 *
 * This file is part of Liber Server.
 *
 * Liber Server is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or any later
 * version.
 *
 * Liber Server is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with Liber Server.  If not, see <https://www.gnu.org/licenses/>
 */

package org.liber.utils;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.liber.RandomData.randomString;

/**
 * Unit tests for {@link QueryUtils}.
 */
class QueryUtilsTest {

    /**
     * Tests for {@link QueryUtils#prepareLikeParameter(String)}.
     */
    @Nested
    class PrepareLikeParameter {

        /**
         * Given a text,
         * when it is prepared for a like query,
         * then it is returned between {@code %} signs.
         */
        @Test
        void shouldWrapTextInPercentSignsWhenTextIsGiven() {
            // given
            String text = randomString();

            // when
            String result = QueryUtils.prepareLikeParameter(text);

            // then
            assertThat(result).isEqualTo("%" + text + "%");
        }

        /**
         * Given {@code null},
         * when it is prepared for a like query,
         * then {@code %} is returned, matching everything.
         */
        @Test
        void shouldReturnPercentSignWhenParameterIsNull() {
            // when
            String result = QueryUtils.prepareLikeParameter(null);

            // then
            assertThat(result).isEqualTo("%");
        }

        /**
         * Given an empty text,
         * when it is prepared for a like query,
         * then {@code %} is returned, matching everything.
         */
        @Test
        void shouldReturnPercentSignWhenParameterIsEmpty() {
            // when
            String result = QueryUtils.prepareLikeParameter("");

            // then
            assertThat(result).isEqualTo("%");
        }

        /**
         * Given the text {@code %},
         * when it is prepared for a like query,
         * then {@code %} is returned unchanged, not {@code %%%}.
         */
        @Test
        void shouldReturnPercentSignWhenParameterIsPercentSign() {
            // when
            String result = QueryUtils.prepareLikeParameter("%");

            // then
            assertThat(result).isEqualTo("%");
        }
    }
}
