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

package org.liber.web.rest.vm;

import static org.liber.RandomData.randomString;

/**
 * Test data helper for {@link LoginVM}.
 */
public final class LoginVMHelper {

    private LoginVMHelper() {
    }

    /**
     * Creates a builder for a valid {@link LoginVM} with a random username and password, and remember me off.
     *
     * @return a builder with every property set
     */
    public static LoginVMBuilder aLoginVM() {
        return new LoginVMBuilder();
    }

    /**
     * Builder for {@link LoginVM}. Create it with {@link #aLoginVM()}.
     */
    public static final class LoginVMBuilder {

        private String username = randomString();
        private String password = randomString();
        private Boolean rememberMe = false;

        private LoginVMBuilder() {
        }

        /**
         * Sets the username. Defaults to a random lowercase string.
         *
         * @param username the username
         * @return this builder
         */
        public LoginVMBuilder withUsername(String username) {
            this.username = username;
            return this;
        }

        /**
         * Sets the password. Defaults to a random lowercase string of 12 letters.
         *
         * @param password the password
         * @return this builder
         */
        public LoginVMBuilder withPassword(String password) {
            this.password = password;
            return this;
        }

        /**
         * Sets whether the user wants to be remembered. Defaults to {@code false}.
         *
         * @param rememberMe the remember me flag, or {@code null} when it isn't sent
         * @return this builder
         */
        public LoginVMBuilder withRememberMe(Boolean rememberMe) {
            this.rememberMe = rememberMe;
            return this;
        }

        /**
         * Builds the view model.
         *
         * @return a new {@link LoginVM} with this builder's values
         */
        public LoginVM build() {
            LoginVM loginVM = new LoginVM();
            loginVM.setUsername(username);
            loginVM.setPassword(password);
            loginVM.setRememberMe(rememberMe);
            return loginVM;
        }
    }
}
