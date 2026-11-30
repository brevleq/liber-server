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

import org.liber.security.AuthoritiesConstants;

/**
 * Test data helper for {@link Authority}.
 */
public final class AuthorityHelper {

    private AuthorityHelper() {
    }

    /**
     * Creates a builder for an {@link Authority} named {@link AuthoritiesConstants#USER}.
     *
     * @return a builder with every property set
     */
    public static AuthorityBuilder anAuthority() {
        return new AuthorityBuilder();
    }

    /**
     * Builder for {@link Authority}. Create it with {@link #anAuthority()}.
     */
    public static final class AuthorityBuilder {

        private String name = AuthoritiesConstants.USER;

        private AuthorityBuilder() {
        }

        /**
         * Sets the name. Defaults to {@link AuthoritiesConstants#USER}.
         *
         * @param name the name
         * @return this builder
         */
        public AuthorityBuilder withName(String name) {
            this.name = name;
            return this;
        }

        /**
         * Builds a new {@link Authority} on every call.
         *
         * @return a new instance with the builder's values
         */
        public Authority build() {
            Authority authority = new Authority();
            authority.setName(name);
            return authority;
        }
    }
}
