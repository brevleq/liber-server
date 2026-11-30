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

import java.util.HashSet;
import java.util.Set;

import static org.liber.RandomData.randomId;
import static org.liber.RandomData.randomString;

/**
 * Test data helper for {@link JusticeProblem}.
 */
public final class JusticeProblemHelper {

    private JusticeProblemHelper() {
    }

    /**
     * Creates a builder for a {@link JusticeProblem} with a random id, a random 12-letter lowercase name and no anamneses (an anamnesis is a large aggregate that no unit test needs yet).
     *
     * @return a builder with every property set
     */
    public static JusticeProblemBuilder aJusticeProblem() {
        return new JusticeProblemBuilder();
    }

    /**
     * Builder for {@link JusticeProblem}. Create it with {@link #aJusticeProblem()}.
     */
    public static final class JusticeProblemBuilder {

        private Long id = randomId();
        private String name = randomString();
        private Set<Anamnesis> anamneses = new HashSet<>();

        private JusticeProblemBuilder() {
        }

        /**
         * Sets the id. Defaults to a random positive id.
         *
         * @param id the id
         * @return this builder
         */
        public JusticeProblemBuilder withId(Long id) {
            this.id = id;
            return this;
        }

        /**
         * Sets the name. Defaults to a random 12-letter lowercase string.
         *
         * @param name the name
         * @return this builder
         */
        public JusticeProblemBuilder withName(String name) {
            this.name = name;
            return this;
        }

        /**
         * Sets the anamneses. Defaults to an empty set.
         *
         * @param anamneses the anamneses
         * @return this builder
         */
        public JusticeProblemBuilder withAnamneses(Set<Anamnesis> anamneses) {
            this.anamneses = anamneses;
            return this;
        }

        /**
         * Builds a new {@link JusticeProblem} on every call.
         *
         * @return a new instance with the builder's values
         */
        public JusticeProblem build() {
            JusticeProblem justiceProblem = new JusticeProblem();
            justiceProblem.setId(id);
            justiceProblem.setName(name);
            justiceProblem.setAnamneses(anamneses == null ? null : new HashSet<>(anamneses));
            return justiceProblem;
        }
    }
}
