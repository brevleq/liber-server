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

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

import static org.liber.RandomData.*;
import static org.liber.domain.entities.AuthorityHelper.anAuthority;

/**
 * Test data helper for {@link User}.
 */
public final class UserHelper {

    private UserHelper() {
    }

    /**
     * Creates a builder for a {@link User} with a random id, login, names, email, keys and audit values, a 60-character password hash, {@code activated = true}, language {@code pt-br}, no reset date and the {@link AuthoritiesConstants#USER} authority.
     *
     * @return a builder with every property set
     */
    public static UserBuilder aUser() {
        return new UserBuilder();
    }

    /**
     * Builder for {@link User}. Create it with {@link #aUser()}.
     */
    public static final class UserBuilder {

        private Long id = randomId();
        private String login = randomString();
        private String password = randomString(60);
        private String firstName = randomString();
        private String lastName = randomString();
        private String email = randomEmail();
        private boolean activated = true;
        private String langKey = "pt-br";
        private String imageUrl = "https://" + randomString() + ".com/" + randomString() + ".png";
        private String activationKey = randomString(20);
        private String resetKey = randomString(20);
        private Instant resetDate = null;
        private Set<Authority> authorities = userAuthority();
        private String createdBy = randomString();
        private Instant createdDate = randomPastInstant();
        private String lastModifiedBy = randomString();
        private Instant lastModifiedDate = randomPastInstant();

        private UserBuilder() {
        }

        private static Set<Authority> userAuthority() {
            Set<Authority> authorities = new HashSet<>();
            authorities.add(anAuthority().build());
            return authorities;
        }

        /**
         * Sets the id. Defaults to a random positive id.
         *
         * @param id the id
         * @return this builder
         */
        public UserBuilder withId(Long id) {
            this.id = id;
            return this;
        }

        /**
         * Sets the login. Defaults to a random 12-letter lowercase string.
         *
         * @param login the login
         * @return this builder
         */
        public UserBuilder withLogin(String login) {
            this.login = login;
            return this;
        }

        /**
         * Sets the password. Defaults to a random 60-letter string, the length of a bcrypt hash.
         *
         * @param password the password
         * @return this builder
         */
        public UserBuilder withPassword(String password) {
            this.password = password;
            return this;
        }

        /**
         * Sets the firstName. Defaults to a random 12-letter lowercase string.
         *
         * @param firstName the firstName
         * @return this builder
         */
        public UserBuilder withFirstName(String firstName) {
            this.firstName = firstName;
            return this;
        }

        /**
         * Sets the lastName. Defaults to a random 12-letter lowercase string.
         *
         * @param lastName the lastName
         * @return this builder
         */
        public UserBuilder withLastName(String lastName) {
            this.lastName = lastName;
            return this;
        }

        /**
         * Sets the email. Defaults to a random email.
         *
         * @param email the email
         * @return this builder
         */
        public UserBuilder withEmail(String email) {
            this.email = email;
            return this;
        }

        /**
         * Sets the activated. Defaults to {@code true}.
         *
         * @param activated the activated
         * @return this builder
         */
        public UserBuilder withActivated(boolean activated) {
            this.activated = activated;
            return this;
        }

        /**
         * Sets the langKey. Defaults to {@code pt-br}.
         *
         * @param langKey the langKey
         * @return this builder
         */
        public UserBuilder withLangKey(String langKey) {
            this.langKey = langKey;
            return this;
        }

        /**
         * Sets the imageUrl. Defaults to a random https URL.
         *
         * @param imageUrl the imageUrl
         * @return this builder
         */
        public UserBuilder withImageUrl(String imageUrl) {
            this.imageUrl = imageUrl;
            return this;
        }

        /**
         * Sets the activationKey. Defaults to a random 20-letter string.
         *
         * @param activationKey the activationKey
         * @return this builder
         */
        public UserBuilder withActivationKey(String activationKey) {
            this.activationKey = activationKey;
            return this;
        }

        /**
         * Sets the resetKey. Defaults to a random 20-letter string.
         *
         * @param resetKey the resetKey
         * @return this builder
         */
        public UserBuilder withResetKey(String resetKey) {
            this.resetKey = resetKey;
            return this;
        }

        /**
         * Sets the resetDate. Defaults to {@code null}, as for a user that never asked for a password reset.
         *
         * @param resetDate the resetDate
         * @return this builder
         */
        public UserBuilder withResetDate(Instant resetDate) {
            this.resetDate = resetDate;
            return this;
        }

        /**
         * Sets the authorities. Defaults to a set with the {@link AuthoritiesConstants#USER} authority.
         *
         * @param authorities the authorities
         * @return this builder
         */
        public UserBuilder withAuthorities(Set<Authority> authorities) {
            this.authorities = authorities;
            return this;
        }

        /**
         * Sets the createdBy. Defaults to a random 12-letter lowercase string.
         *
         * @param createdBy the createdBy
         * @return this builder
         */
        public UserBuilder withCreatedBy(String createdBy) {
            this.createdBy = createdBy;
            return this;
        }

        /**
         * Sets the createdDate. Defaults to a random instant in the past year.
         *
         * @param createdDate the createdDate
         * @return this builder
         */
        public UserBuilder withCreatedDate(Instant createdDate) {
            this.createdDate = createdDate;
            return this;
        }

        /**
         * Sets the lastModifiedBy. Defaults to a random 12-letter lowercase string.
         *
         * @param lastModifiedBy the lastModifiedBy
         * @return this builder
         */
        public UserBuilder withLastModifiedBy(String lastModifiedBy) {
            this.lastModifiedBy = lastModifiedBy;
            return this;
        }

        /**
         * Sets the lastModifiedDate. Defaults to a random instant in the past year.
         *
         * @param lastModifiedDate the lastModifiedDate
         * @return this builder
         */
        public UserBuilder withLastModifiedDate(Instant lastModifiedDate) {
            this.lastModifiedDate = lastModifiedDate;
            return this;
        }

        /**
         * Builds a new {@link User} on every call.
         *
         * @return a new instance with the builder's values
         */
        public User build() {
            User user = new User();
            user.setId(id);
            user.setLogin(login);
            user.setPassword(password);
            user.setFirstName(firstName);
            user.setLastName(lastName);
            user.setEmail(email);
            user.setActivated(activated);
            user.setLangKey(langKey);
            user.setImageUrl(imageUrl);
            user.setActivationKey(activationKey);
            user.setResetKey(resetKey);
            user.setResetDate(resetDate);
            user.setAuthorities(authorities == null ? null : new HashSet<>(authorities));
            user.setCreatedBy(createdBy);
            user.setCreatedDate(createdDate);
            user.setLastModifiedBy(lastModifiedBy);
            user.setLastModifiedDate(lastModifiedDate);
            return user;
        }
    }
}
