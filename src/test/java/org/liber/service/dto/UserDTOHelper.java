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

package org.liber.service.dto;

import org.liber.security.AuthoritiesConstants;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

import static org.liber.RandomData.*;

/**
 * Test data helper for {@link UserDTO}.
 */
public final class UserDTOHelper {

    private UserDTOHelper() {
    }

    /**
     * Creates a builder for an activated {@link UserDTO} with a random id, login, names, email, image URL and audit
     * values, language {@code pt-br} and the {@link AuthoritiesConstants#USER} authority.
     *
     * @return a builder with every property set
     */
    public static UserDTOBuilder aUserDTO() {
        return new UserDTOBuilder();
    }

    /**
     * Builder for {@link UserDTO}. Create it with {@link #aUserDTO()}.
     */
    public static final class UserDTOBuilder {

        private Long id = randomId();
        private String login = randomString();
        private String firstName = randomString();
        private String lastName = randomString();
        private String email = randomEmail();
        private String imageUrl = "https://" + randomString() + ".com/" + randomString() + ".png";
        private boolean activated = true;
        private String langKey = "pt-br";
        private String createdBy = randomString();
        private Instant createdDate = randomPastInstant();
        private String lastModifiedBy = randomString();
        private Instant lastModifiedDate = randomPastInstant();
        private Set<String> authorities = userAuthority();
        private Boolean shouldChangePassword = false;

        private UserDTOBuilder() {
        }

        private static Set<String> userAuthority() {
            Set<String> authorities = new HashSet<>();
            authorities.add(AuthoritiesConstants.USER);
            return authorities;
        }

        /**
         * Sets the id. Defaults to a random positive id.
         *
         * @param id the id
         * @return this builder
         */
        public UserDTOBuilder withId(Long id) {
            this.id = id;
            return this;
        }

        /**
         * Sets the login. Defaults to a random lowercase string.
         *
         * @param login the login
         * @return this builder
         */
        public UserDTOBuilder withLogin(String login) {
            this.login = login;
            return this;
        }

        /**
         * Sets the first name. Defaults to a random string.
         *
         * @param firstName the first name
         * @return this builder
         */
        public UserDTOBuilder withFirstName(String firstName) {
            this.firstName = firstName;
            return this;
        }

        /**
         * Sets the last name. Defaults to a random string.
         *
         * @param lastName the last name
         * @return this builder
         */
        public UserDTOBuilder withLastName(String lastName) {
            this.lastName = lastName;
            return this;
        }

        /**
         * Sets the email. Defaults to a random lowercase email.
         *
         * @param email the email
         * @return this builder
         */
        public UserDTOBuilder withEmail(String email) {
            this.email = email;
            return this;
        }

        /**
         * Sets the image URL. Defaults to a random URL.
         *
         * @param imageUrl the image URL
         * @return this builder
         */
        public UserDTOBuilder withImageUrl(String imageUrl) {
            this.imageUrl = imageUrl;
            return this;
        }

        /**
         * Sets whether the user is activated. Defaults to {@code true}.
         *
         * @param activated the activation flag
         * @return this builder
         */
        public UserDTOBuilder withActivated(boolean activated) {
            this.activated = activated;
            return this;
        }

        /**
         * Sets the language. Defaults to {@code pt-br}.
         *
         * @param langKey the language key
         * @return this builder
         */
        public UserDTOBuilder withLangKey(String langKey) {
            this.langKey = langKey;
            return this;
        }

        /**
         * Sets who created the user. Defaults to a random string.
         *
         * @param createdBy the creator's login
         * @return this builder
         */
        public UserDTOBuilder withCreatedBy(String createdBy) {
            this.createdBy = createdBy;
            return this;
        }

        /**
         * Sets when the user was created. Defaults to a random past instant.
         *
         * @param createdDate the creation instant
         * @return this builder
         */
        public UserDTOBuilder withCreatedDate(Instant createdDate) {
            this.createdDate = createdDate;
            return this;
        }

        /**
         * Sets who last modified the user. Defaults to a random string.
         *
         * @param lastModifiedBy the last modifier's login
         * @return this builder
         */
        public UserDTOBuilder withLastModifiedBy(String lastModifiedBy) {
            this.lastModifiedBy = lastModifiedBy;
            return this;
        }

        /**
         * Sets when the user was last modified. Defaults to a random past instant.
         *
         * @param lastModifiedDate the last modification instant
         * @return this builder
         */
        public UserDTOBuilder withLastModifiedDate(Instant lastModifiedDate) {
            this.lastModifiedDate = lastModifiedDate;
            return this;
        }

        /**
         * Sets the authority names. Defaults to {@link AuthoritiesConstants#USER} only.
         *
         * @param authorities the authority names, or {@code null}
         * @return this builder
         */
        public UserDTOBuilder withAuthorities(Set<String> authorities) {
            this.authorities = authorities;
            return this;
        }

        /**
         * Sets whether the user must change the password. Defaults to {@code false}.
         *
         * @param shouldChangePassword the flag
         * @return this builder
         */
        public UserDTOBuilder withShouldChangePassword(Boolean shouldChangePassword) {
            this.shouldChangePassword = shouldChangePassword;
            return this;
        }

        /**
         * Builds the DTO.
         *
         * @return a new {@link UserDTO} with this builder's values
         */
        public UserDTO build() {
            UserDTO dto = new UserDTO();
            dto.setId(id);
            dto.setLogin(login);
            dto.setFirstName(firstName);
            dto.setLastName(lastName);
            dto.setEmail(email);
            dto.setImageUrl(imageUrl);
            dto.setActivated(activated);
            dto.setLangKey(langKey);
            dto.setCreatedBy(createdBy);
            dto.setCreatedDate(createdDate);
            dto.setLastModifiedBy(lastModifiedBy);
            dto.setLastModifiedDate(lastModifiedDate);
            dto.setAuthorities(authorities == null ? null : new HashSet<>(authorities));
            dto.setShouldChangePassword(shouldChangePassword);
            return dto;
        }
    }
}
