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

package org.liber.domain.entities;

import java.util.ArrayList;
import java.util.List;

import static org.liber.RandomData.randomId;
import static org.liber.RandomData.randomString;

/**
 * Test data helper for {@link Country}.
 */
public final class CountryHelper {

    private CountryHelper() {
    }

    /**
     * Creates a builder for a {@link Country} with a random id, a random 12-letter lowercase name
     * and no states (a state needs its country, so the list starts empty to avoid a cycle).
     *
     * @return a builder with every property set
     */
    public static CountryBuilder aCountry() {
        return new CountryBuilder();
    }

    /**
     * Builder for {@link Country}. Create it with {@link #aCountry()}.
     */
    public static final class CountryBuilder {

        private Long id = randomId();
        private String name = randomString();
        private List<State> states = new ArrayList<>();

        private CountryBuilder() {
        }

        /**
         * Sets the id. Defaults to a random positive id.
         *
         * @param id the id
         * @return this builder
         */
        public CountryBuilder withId(Long id) {
            this.id = id;
            return this;
        }

        /**
         * Sets the name. Defaults to a random 12-letter lowercase string.
         *
         * @param name the name
         * @return this builder
         */
        public CountryBuilder withName(String name) {
            this.name = name;
            return this;
        }

        /**
         * Sets the states. Defaults to an empty list.
         *
         * @param states the states
         * @return this builder
         */
        public CountryBuilder withStates(List<State> states) {
            this.states = states;
            return this;
        }

        /**
         * Builds a new {@link Country} on every call.
         *
         * @return a new instance with the builder's values
         */
        public Country build() {
            Country country = new Country();
            country.setId(id);
            country.setName(name);
            country.setStates(states == null ? null : new ArrayList<>(states));
            return country;
        }
    }
}
