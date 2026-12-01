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

package org.liber.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;

import java.util.Collections;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.liber.RandomData.randomId;
import static org.liber.RandomData.randomString;

/**
 * Unit tests for {@link SecurityUtils}.
 */
class SecurityUtilsTest {

    /**
     * Removes the authentication set by a test, so it doesn't leak into other tests.
     */
    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    /**
     * Tests for {@link SecurityUtils#getCurrentUserLogin()}.
     */
    @Nested
    class GetCurrentUserLogin {

        /**
         * Given an authentication whose principal is the login,
         * when the current user's login is requested,
         * then that login is returned.
         */
        @Test
        void shouldReturnLoginWhenPrincipalIsString() {
            // given
            String login = randomString();
            SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken(login, randomString()));

            // when
            Optional<String> result = SecurityUtils.getCurrentUserLogin();

            // then
            assertThat(result).contains(login);
        }

        /**
         * Given an authentication whose principal is a user details object,
         * when the current user's login is requested,
         * then the user details' username is returned.
         */
        @Test
        void shouldReturnUsernameWhenPrincipalIsUserDetails() {
            // given
            User principal = new User(randomString(), randomString(), Collections.emptyList());
            SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken(principal, randomString()));

            // when
            Optional<String> result = SecurityUtils.getCurrentUserLogin();

            // then
            assertThat(result).contains(principal.getUsername());
        }

        /**
         * Given an authentication whose principal is neither a string nor user details,
         * when the current user's login is requested,
         * then an empty result is returned.
         */
        @Test
        void shouldReturnEmptyWhenPrincipalIsOtherType() {
            // given
            SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken(randomId(), randomString()));

            // when
            Optional<String> result = SecurityUtils.getCurrentUserLogin();

            // then
            assertThat(result).isEmpty();
        }

        /**
         * Given no authentication in the security context,
         * when the current user's login is requested,
         * then an empty result is returned.
         */
        @Test
        void shouldReturnEmptyWhenNoOneIsAuthenticated() {
            // when
            Optional<String> result = SecurityUtils.getCurrentUserLogin();

            // then
            assertThat(result).isEmpty();
        }
    }

    /**
     * Tests for {@link SecurityUtils#getCurrentUserJWT()}.
     */
    @Nested
    class GetCurrentUserJWT {

        /**
         * Given an authentication whose credentials are the JWT,
         * when the current user's JWT is requested,
         * then that token is returned.
         */
        @Test
        void shouldReturnTokenWhenCredentialsAreString() {
            // given
            String token = randomString(40);
            SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken(randomString(), token));

            // when
            Optional<String> result = SecurityUtils.getCurrentUserJWT();

            // then
            assertThat(result).contains(token);
        }

        /**
         * Given an authentication whose credentials aren't a string,
         * when the current user's JWT is requested,
         * then an empty result is returned.
         */
        @Test
        void shouldReturnEmptyWhenCredentialsAreNotString() {
            // given
            SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken(randomString(), randomId()));

            // when
            Optional<String> result = SecurityUtils.getCurrentUserJWT();

            // then
            assertThat(result).isEmpty();
        }

        /**
         * Given no authentication in the security context,
         * when the current user's JWT is requested,
         * then an empty result is returned.
         */
        @Test
        void shouldReturnEmptyWhenNoOneIsAuthenticated() {
            // when
            Optional<String> result = SecurityUtils.getCurrentUserJWT();

            // then
            assertThat(result).isEmpty();
        }
    }

    /**
     * Tests for {@link SecurityUtils#isAuthenticated()}.
     */
    @Nested
    class IsAuthenticated {

        /**
         * Given an authenticated user without the anonymous role,
         * when it is checked whether a user is authenticated,
         * then {@code true} is returned.
         */
        @Test
        void shouldReturnTrueWhenUserIsAuthenticated() {
            // given
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                randomString(), randomString(), AuthorityUtils.createAuthorityList(AuthoritiesConstants.USER)));

            // when
            boolean result = SecurityUtils.isAuthenticated();

            // then
            assertThat(result).isTrue();
        }

        /**
         * Given an authentication with the anonymous role,
         * when it is checked whether a user is authenticated,
         * then {@code false} is returned.
         */
        @Test
        void shouldReturnFalseWhenUserIsAnonymous() {
            // given
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                randomString(), randomString(), AuthorityUtils.createAuthorityList(AuthoritiesConstants.ANONYMOUS)));

            // when
            boolean result = SecurityUtils.isAuthenticated();

            // then
            assertThat(result).isFalse();
        }

        /**
         * Given no authentication in the security context,
         * when it is checked whether a user is authenticated,
         * then {@code false} is returned.
         */
        @Test
        void shouldReturnFalseWhenNoOneIsAuthenticated() {
            // when
            boolean result = SecurityUtils.isAuthenticated();

            // then
            assertThat(result).isFalse();
        }
    }

    /**
     * Tests for {@link SecurityUtils#isCurrentUserInRole(String...)}.
     */
    @Nested
    class IsCurrentUserInRole {

        /**
         * Given a user with a role,
         * when it is checked whether the user has that role,
         * then {@code true} is returned.
         */
        @Test
        void shouldReturnTrueWhenUserHasRole() {
            // given
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                randomString(), randomString(), AuthorityUtils.createAuthorityList(AuthoritiesConstants.USER)));

            // when
            boolean result = SecurityUtils.isCurrentUserInRole(AuthoritiesConstants.USER);

            // then
            assertThat(result).isTrue();
        }

        /**
         * Given a user without a role,
         * when it is checked whether the user has that role,
         * then {@code false} is returned.
         */
        @Test
        void shouldReturnFalseWhenUserDoesNotHaveRole() {
            // given
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                randomString(), randomString(), AuthorityUtils.createAuthorityList(AuthoritiesConstants.USER)));

            // when
            boolean result = SecurityUtils.isCurrentUserInRole(AuthoritiesConstants.ADMIN);

            // then
            assertThat(result).isFalse();
        }

        /**
         * Given a user with one of several roles,
         * when it is checked whether the user has any of them,
         * then {@code true} is returned.
         */
        @Test
        void shouldReturnTrueWhenUserHasAnyOfRoles() {
            // given
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                randomString(), randomString(), AuthorityUtils.createAuthorityList(AuthoritiesConstants.USER)));

            // when
            boolean result = SecurityUtils.isCurrentUserInRole(AuthoritiesConstants.ADMIN, AuthoritiesConstants.USER);

            // then
            assertThat(result).isTrue();
        }

        /**
         * Given no authentication in the security context,
         * when it is checked whether the user has a role,
         * then {@code false} is returned.
         */
        @Test
        void shouldReturnFalseWhenNoOneIsAuthenticated() {
            // when
            boolean result = SecurityUtils.isCurrentUserInRole(AuthoritiesConstants.USER);

            // then
            assertThat(result).isFalse();
        }
    }
}
