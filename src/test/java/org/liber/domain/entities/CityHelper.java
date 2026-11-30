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

import static org.liber.RandomData.randomId;
import static org.liber.RandomData.randomString;
import static org.liber.domain.entities.StateHelper.aState;

/**
 * Test data helper for {@link City}.
 */
public final class CityHelper {

    private CityHelper() {
    }

    /**
     * Creates a builder for a {@link City} with a random id, a random 12-letter lowercase name
     * and a random state.
     *
     * @return a builder with every property set
     */
    public static CityBuilder aCity() {
        return new CityBuilder();
    }

    /**
     * Builder for {@link City}. Create it with {@link #aCity()}.
     */
    public static final class CityBuilder {

        private Long id = randomId();
        private String name = randomString();
        private State state = aState().build();

        private CityBuilder() {
        }

        /**
         * Sets the id. Defaults to a random positive id.
         *
         * @param id the id
         * @return this builder
         */
        public CityBuilder withId(Long id) {
            this.id = id;
            return this;
        }

        /**
         * Sets the name. Defaults to a random 12-letter lowercase string.
         *
         * @param name the name
         * @return this builder
         */
        public CityBuilder withName(String name) {
            this.name = name;
            return this;
        }

        /**
         * Sets the state. Defaults to a state built with {@link StateHelper#aState()}.
         *
         * @param state the state
         * @return this builder
         */
        public CityBuilder withState(State state) {
            this.state = state;
            return this;
        }

        /**
         * Builds a new {@link City} on every call.
         *
         * @return a new instance with the builder's values
         */
        public City build() {
            City city = new City();
            city.setId(id);
            city.setName(name);
            city.setState(state);
            return city;
        }
    }
}
