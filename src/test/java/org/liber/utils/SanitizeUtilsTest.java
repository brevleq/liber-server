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
import static org.liber.RandomData.randomInt;
import static org.liber.RandomData.randomString;

/**
 * Unit tests for {@link SanitizeUtils}.
 */
class SanitizeUtilsTest {

    /**
     * Tests for {@link SanitizeUtils#sanitizeContent(String)}.
     */
    @Nested
    class SanitizeContent {

        /**
         * Given content with bold and italic text, paragraphs, headings, an https link and a table,
         * when it is sanitized,
         * then all of it is kept.
         */
        @Test
        void shouldKeepFormattingBlocksLinksAndTablesWhenContentIsSafe() {
            // given
            String bold = randomString();
            String italic = randomString();
            String heading = randomString();
            String linkUrl = "https://" + randomString() + ".com/" + randomString();
            String cell = randomString();
            String content = "<h1>" + heading + "</h1><p><b>" + bold + "</b> <i>" + italic + "</i></p>"
                + "<a href=\"" + linkUrl + "\">" + randomString() + "</a>"
                + "<table><tr><td>" + cell + "</td></tr></table>";

            // when
            String result = SanitizeUtils.sanitizeContent(content);

            // then
            assertThat(result)
                .contains("<h1>" + heading + "</h1>")
                .contains("<b>" + bold + "</b>")
                .contains("<i>" + italic + "</i>")
                .contains("<p>")
                .contains("href=\"" + linkUrl + "\"")
                .contains("<table")
                .contains("<td>" + cell + "</td>");
        }

        /**
         * Given content with a {@code <script>} element,
         * when it is sanitized,
         * then the script and its code are removed and the rest is kept.
         */
        @Test
        void shouldRemoveScriptWhenContentHasScript() {
            // given
            String text = randomString();
            String code = randomString();

            // when
            String result = SanitizeUtils.sanitizeContent("<p>" + text + "</p><script>alert('" + code + "')</script>");

            // then
            assertThat(result)
                .contains("<p>" + text + "</p>")
                .doesNotContain("<script", code);
        }

        /**
         * Given an element with an {@code onclick} attribute,
         * when it is sanitized,
         * then the attribute is removed and the element is kept.
         */
        @Test
        void shouldRemoveEventHandlerWhenElementHasOnclick() {
            // given
            String text = randomString();
            String code = randomString();

            // when
            String result = SanitizeUtils.sanitizeContent("<p onclick=\"" + code + "()\">" + text + "</p>");

            // then
            assertThat(result)
                .isEqualTo("<p>" + text + "</p>")
                .doesNotContain("onclick", code);
        }

        /**
         * Given a link whose {@code href} uses the {@code javascript:} protocol,
         * when it is sanitized,
         * then the {@code href} is removed.
         */
        @Test
        void shouldRemoveJavascriptLinkWhenHrefUsesJavascriptProtocol() {
            // given
            String text = randomString();

            // when
            String result = SanitizeUtils.sanitizeContent("<a href=\"javascript:alert(1)\">" + text + "</a>");

            // then
            assertThat(result)
                .contains(text)
                .doesNotContain("javascript", "href");
        }

        /**
         * Given an image with an https source and an alt text,
         * when it is sanitized,
         * then the image, its source and its alt text are kept.
         */
        @Test
        void shouldKeepImageWhenSourceIsHttps() {
            // given
            String source = "https://" + randomString() + ".com/" + randomString() + ".png";
            String alt = randomString();

            // when
            String result = SanitizeUtils.sanitizeContent("<img src=\"" + source + "\" alt=\"" + alt + "\">");

            // then
            assertThat(result)
                .startsWith("<img")
                .contains("src=\"" + source + "\"")
                .contains("alt=\"" + alt + "\"");
        }

        /**
         * Given an image with a base64 {@code data:} source,
         * when it is sanitized,
         * then the image and its source are kept.
         */
        @Test
        void shouldKeepImageWhenSourceIsBase64Data() {
            // given
            String source = "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAAB" + randomString();

            // when
            String result = SanitizeUtils.sanitizeContent("<img src=\"" + source + "\">");

            // then
            assertThat(result)
                .startsWith("<img")
                .contains("src=\"" + source + "\"");
        }

        /**
         * Given an image whose source uses the {@code javascript:} protocol,
         * when it is sanitized,
         * then the source is removed.
         */
        @Test
        void shouldRemoveImageSourceWhenSourceUsesJavascriptProtocol() {
            // when
            String result = SanitizeUtils.sanitizeContent("<img src=\"javascript:alert(1)\" alt=\"" + randomString() + "\">");

            // then
            assertThat(result).doesNotContain("javascript", "src=");
        }

        /**
         * Given an image with integer width, height and border,
         * when it is sanitized,
         * then the three attributes are kept.
         */
        @Test
        void shouldKeepIntegerSizeWhenImageHasIntegerWidthHeightAndBorder() {
            // given
            int width = randomInt(1, 2000);
            int height = randomInt(1, 2000);
            int border = randomInt(0, 10);
            String content = "<img src=\"https://" + randomString() + ".com/a.png\" width=\"" + width
                + "\" height=\"" + height + "\" border=\"" + border + "\">";

            // when
            String result = SanitizeUtils.sanitizeContent(content);

            // then
            assertThat(result)
                .contains("width=\"" + width + "\"")
                .contains("height=\"" + height + "\"")
                .contains("border=\"" + border + "\"");
        }

        /**
         * Given an image whose width has decimals,
         * when it is sanitized,
         * then the width is truncated to its integer part.
         */
        @Test
        void shouldTruncateSizeToIntegerWhenImageWidthHasDecimals() {
            // given
            int integerPart = randomInt(1, 2000);
            int decimals = randomInt(1, 99);
            String content = "<img src=\"https://" + randomString() + ".com/a.png\" width=\"" + integerPart + "."
                + decimals + "\">";

            // when
            String result = SanitizeUtils.sanitizeContent(content);

            // then
            assertThat(result)
                .contains("width=\"" + integerPart + "\"")
                .doesNotContain(integerPart + "." + decimals);
        }

        /**
         * Given an image whose width has a unit or letters, like {@code 100px},
         * when it is sanitized,
         * then the width is removed.
         */
        @Test
        void shouldRemoveSizeWhenImageWidthIsNotANumber() {
            // given
            String content = "<img src=\"https://" + randomString() + ".com/a.png\" width=\"" + randomInt(1, 2000)
                + "px\">";

            // when
            String result = SanitizeUtils.sanitizeContent(content);

            // then
            assertThat(result)
                .startsWith("<img")
                .doesNotContain("width");
        }

        /**
         * Given an image whose width starts with a decimal point, like {@code .5},
         * when it is sanitized,
         * then the width is removed.
         */
        @Test
        void shouldRemoveSizeWhenImageWidthStartsWithDecimalPoint() {
            // given
            String content = "<img src=\"https://" + randomString() + ".com/a.png\" width=\"." + randomInt(1, 99)
                + "\">";

            // when
            String result = SanitizeUtils.sanitizeContent(content);

            // then
            assertThat(result)
                .startsWith("<img")
                .doesNotContain("width");
        }

        /**
         * Given an image with an empty width,
         * when it is sanitized,
         * then the width is removed.
         */
        @Test
        void shouldRemoveSizeWhenImageWidthIsEmpty() {
            // given
            String content = "<img src=\"https://" + randomString() + ".com/a.png\" width=\"\">";

            // when
            String result = SanitizeUtils.sanitizeContent(content);

            // then
            assertThat(result)
                .startsWith("<img")
                .doesNotContain("width");
        }
    }
}
