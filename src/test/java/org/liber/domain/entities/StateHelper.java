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
import static org.liber.domain.entities.CountryHelper.aCountry;

/**
 * Test data helper for {@link State}.
 */
public final class StateHelper {

    private StateHelper() {
    }

    /**
     * Creates a builder for a {@link State} with a random id, a random 12-letter lowercase name,
     * a random 2-letter abbreviation, a random country and no cities (a city needs its state,
     * so the list starts empty to avoid a cycle).
     *
     * @return a builder with every property set
     */
    public static StateBuilder aState() {
        return new StateBuilder();
    }

    /**
     * Builder for {@link State}. Create it with {@link #aState()}.
     */
    public static final class StateBuilder {

        private Long id = randomId();
        private String name = randomString();
        private String abbreviation = randomString(2);
        private Country country = aCountry().build();
        private List<City> cities = new ArrayList<>();

        private StateBuilder() {
        }

        /**
         * Sets the id. Defaults to a random positive id.
         *
         * @param id the id
         * @return this builder
         */
        public StateBuilder withId(Long id) {
            this.id = id;
            return this;
        }

        /**
         * Sets the name. Defaults to a random 12-letter lowercase string.
         *
         * @param name the name
         * @return this builder
         */
        public StateBuilder withName(String name) {
            this.name = name;
            return this;
        }

        /**
         * Sets the abbreviation. Defaults to a random 2-letter lowercase string.
         *
         * @param abbreviation the abbreviation
         * @return this builder
         */
        public StateBuilder withAbbreviation(String abbreviation) {
            this.abbreviation = abbreviation;
            return this;
        }

        /**
         * Sets the country. Defaults to a country built with {@link CountryHelper#aCountry()}.
         *
         * @param country the country
         * @return this builder
         */
        public StateBuilder withCountry(Country country) {
            this.country = country;
            return this;
        }

        /**
         * Sets the cities. Defaults to an empty list.
         *
         * @param cities the cities
         * @return this builder
         */
        public StateBuilder withCities(List<City> cities) {
            this.cities = cities;
            return this;
        }

        /**
         * Builds a new {@link State} on every call.
         *
         * @return a new instance with the builder's values
         */
        public State build() {
            State state = new State();
            state.setId(id);
            state.setName(name);
            state.setAbbreviation(abbreviation);
            state.setCountry(country);
            state.setCities(cities == null ? null : new ArrayList<>(cities));
            return state;
        }
    }
}
