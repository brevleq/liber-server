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
 * Test data helper for {@link Scholarity}.
 */
public final class ScholarityHelper {

    private ScholarityHelper() {
    }

    /**
     * Creates a builder for a {@link Scholarity} with a random id and a random 12-letter lowercase name.
     *
     * @return a builder with every property set
     */
    public static ScholarityBuilder aScholarity() {
        return new ScholarityBuilder();
    }

    /**
     * Builder for {@link Scholarity}. Create it with {@link #aScholarity()}.
     */
    public static final class ScholarityBuilder {

        private Long id = randomId();
        private String name = randomString();

        private ScholarityBuilder() {
        }

        /**
         * Sets the id. Defaults to a random positive id.
         *
         * @param id the id
         * @return this builder
         */
        public ScholarityBuilder withId(Long id) {
            this.id = id;
            return this;
        }

        /**
         * Sets the name. Defaults to a random 12-letter lowercase string.
         *
         * @param name the name
         * @return this builder
         */
        public ScholarityBuilder withName(String name) {
            this.name = name;
            return this;
        }

        /**
         * Builds a new {@link Scholarity} on every call.
         *
         * @return a new instance with the builder's values
         */
        public Scholarity build() {
            Scholarity entity = new Scholarity();
            entity.setId(id);
            entity.setName(name);
            return entity;
        }
    }
}
