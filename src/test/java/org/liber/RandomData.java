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

package org.liber;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Random values for test data. Test helpers use it to fill builders with values
 * that don't matter to a scenario.
 */
public final class RandomData {

    private static final String LETTERS = "abcdefghijklmnopqrstuvwxyz";

    private RandomData() {
    }

    /**
     * Returns a random positive id.
     *
     * @return a random value between 1 and {@link Long#MAX_VALUE}
     */
    public static long randomId() {
        return random().nextLong(1, Long.MAX_VALUE);
    }

    /**
     * Returns a random int in a range.
     *
     * @param min the smallest possible value, inclusive
     * @param max the largest possible value, inclusive
     * @return a random value between {@code min} and {@code max}
     */
    public static int randomInt(int min, int max) {
        return random().nextInt(min, max + 1);
    }

    /**
     * Returns a random 12-letter lowercase string.
     *
     * @return a random string
     */
    public static String randomString() {
        return randomString(12);
    }

    /**
     * Returns a random lowercase string.
     *
     * @param length the number of letters
     * @return a random string of the given length
     */
    public static String randomString(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(LETTERS.charAt(random().nextInt(LETTERS.length())));
        }
        return sb.toString();
    }

    /**
     * Returns a random string of digits, e.g. for zip codes or document numbers.
     *
     * @param length the number of digits
     * @return a random digit string of the given length
     */
    public static String randomDigits(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(random().nextInt(10));
        }
        return sb.toString();
    }

    /**
     * Returns a random, syntactically valid email address.
     *
     * @return a random lowercase email in the {@code .com} domain
     */
    public static String randomEmail() {
        return randomString(10) + "@" + randomString(8) + ".com";
    }

    /**
     * Returns a random date between 100 years ago and yesterday.
     *
     * @return a random past date
     */
    public static LocalDate randomPastDate() {
        return LocalDate.now().minusDays(random().nextLong(1, 365L * 100));
    }

    /**
     * Returns a random instant between one year ago and one second ago.
     *
     * @return a random past instant, truncated to milliseconds
     */
    public static Instant randomPastInstant() {
        return Instant.now().truncatedTo(ChronoUnit.MILLIS).minusSeconds(random().nextLong(1, 365L * 24 * 60 * 60));
    }

    private static ThreadLocalRandom random() {
        return ThreadLocalRandom.current();
    }
}
