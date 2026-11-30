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

/**
 * Test data helper for {@link HousingCondition}.
 */
public final class HousingConditionHelper {

    private HousingConditionHelper() {
    }

    /**
     * Creates a builder for a {@link HousingCondition} with a random id and a random 12-letter lowercase name.
     *
     * @return a builder with every property set
     */
    public static HousingConditionBuilder aHousingCondition() {
        return new HousingConditionBuilder();
    }

    /**
     * Builder for {@link HousingCondition}. Create it with {@link #aHousingCondition()}.
     */
    public static final class HousingConditionBuilder {

        private Long id = randomId();
        private String name = randomString();

        private HousingConditionBuilder() {
        }

        /**
         * Sets the id. Defaults to a random positive id.
         *
         * @param id the id
         * @return this builder
         */
        public HousingConditionBuilder withId(Long id) {
            this.id = id;
            return this;
        }

        /**
         * Sets the name. Defaults to a random 12-letter lowercase string.
         *
         * @param name the name
         * @return this builder
         */
        public HousingConditionBuilder withName(String name) {
            this.name = name;
            return this;
        }

        /**
         * Builds a new {@link HousingCondition} on every call.
         *
         * @return a new instance with the builder's values
         */
        public HousingCondition build() {
            HousingCondition housingCondition = new HousingCondition();
            housingCondition.setId(id);
            housingCondition.setName(name);
            return housingCondition;
        }
    }
}
