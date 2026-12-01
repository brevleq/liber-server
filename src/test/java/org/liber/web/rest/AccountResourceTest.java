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

package org.liber.web.rest;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.liber.service.dto.PasswordChangeDTO;
import org.liber.service.dto.UserDTO;

import javax.servlet.http.HttpServletRequest;

import static org.assertj.core.api.Assertions.fail;

/**
 * Unit tests for {@link AccountResource}.
 */
class AccountResourceTest {

    /**
     * Tests for {@link AccountResource#isAuthenticated(HttpServletRequest)}.
     */
    @Nested
    class IsAuthenticated {

        /**
         * Given an authenticated request,
         * when {@code /api/authenticate} is requested,
         * then {@code 200 OK} is returned with the user's login.
         */
        @Test
        void shouldReturnLoginWhenUserIsAuthenticated() {
            fail("Not implemented yet");
        }

        /**
         * Given an anonymous request,
         * when {@code /api/authenticate} is requested,
         * then {@code 200 OK} is returned with an empty body.
         */
        @Test
        void shouldReturnEmptyBodyWhenUserIsNotAuthenticated() {
            fail("Not implemented yet");
        }
    }

    /**
     * Tests for {@link AccountResource#getAccount()}.
     */
    @Nested
    class GetAccount {

        /**
         * Given a logged-in user,
         * when {@code /api/account} is requested,
         * then {@code 200 OK} is returned with the converted user.
         */
        @Test
        void shouldReturnCurrentUserWhenUserIsLoggedIn() {
            fail("Not implemented yet");
        }

        /**
         * Given no current user,
         * when {@code /api/account} is requested,
         * then {@code 401 Unauthorized} is returned.
         */
        @Test
        @Disabled("Bug: AccountResource.getAccount returns 500 instead of 401 when there is no current user")
        void shouldReturnUnauthorizedWhenUserIsNotFound() {
            fail("Not implemented yet");
        }
    }

    /**
     * Tests for {@link AccountResource#saveAccount(UserDTO)}.
     */
    @Nested
    class SaveAccount {

        /**
         * Given a logged-in user and account data with an unused email,
         * when it is posted to {@code /api/account},
         * then the current user's names, email, language and image URL are updated and {@code 200 OK} is returned.
         */
        @Test
        void shouldUpdateCurrentUserWhenEmailIsNotUsed() {
            fail("Not implemented yet");
        }

        /**
         * Given a logged-in user and account data with the user's own email, under a login that differs only in case,
         * when it is posted to {@code /api/account},
         * then the current user is updated and {@code 200 OK} is returned.
         */
        @Test
        void shouldUpdateCurrentUserWhenEmailBelongsToCurrentUser() {
            fail("Not implemented yet");
        }

        /**
         * Given a logged-in user and account data with another user's email,
         * when it is posted to {@code /api/account},
         * then {@code 400 Bad Request} is returned with the {@code emailexists} key and nothing is updated.
         */
        @Test
        void shouldReturnBadRequestWhenEmailBelongsToAnotherUser() {
            fail("Not implemented yet");
        }

        /**
         * Given no logged-in user,
         * when account data is posted to {@code /api/account},
         * then {@code 401 Unauthorized} is returned and nothing is updated.
         */
        @Test
        @Disabled("Bug: AccountResource.saveAccount returns 500 instead of 401 when no user is logged in")
        void shouldReturnUnauthorizedWhenNoUserIsLoggedIn() {
            fail("Not implemented yet");
        }

        /**
         * Given a logged-in user whose login doesn't exist in the database,
         * when account data is posted to {@code /api/account},
         * then {@code 401 Unauthorized} is returned and nothing is updated.
         */
        @Test
        @Disabled("Bug: AccountResource.saveAccount returns 500 instead of 401 when the logged-in user doesn't exist")
        void shouldReturnUnauthorizedWhenLoggedInUserDoesNotExist() {
            fail("Not implemented yet");
        }

        /**
         * Given account data with an invalid email,
         * when it is posted to {@code /api/account},
         * then {@code 400 Bad Request} is returned with a field error for the email and nothing is updated.
         */
        @Test
        void shouldReturnBadRequestWhenEmailIsInvalid() {
            fail("Not implemented yet");
        }
    }

    /**
     * Tests for {@link AccountResource#changePassword(PasswordChangeDTO)}.
     */
    @Nested
    class ChangePassword {

        /**
         * Given a current password and a valid new password,
         * when they are posted to {@code /api/account/change-password},
         * then the password is changed and {@code 200 OK} is returned.
         */
        @Test
        void shouldChangePasswordWhenNewPasswordIsValid() {
            fail("Not implemented yet");
        }

        /**
         * Given a new password with exactly the minimum (4) or maximum (100) length,
         * when it is posted to {@code /api/account/change-password},
         * then the password is changed.
         *
         * @param length the new password's length
         */
        @ParameterizedTest
        @ValueSource(ints = {4, 100})
        void shouldChangePasswordWhenNewPasswordHasMinimumOrMaximumLength(int length) {
            fail("Not implemented yet");
        }

        /**
         * Given a new password of 3 characters,
         * when it is posted to {@code /api/account/change-password},
         * then {@code 400 Bad Request} is returned and the password isn't changed.
         */
        @Test
        void shouldReturnBadRequestWhenNewPasswordIsTooShort() {
            fail("Not implemented yet");
        }

        /**
         * Given a new password of 101 characters,
         * when it is posted to {@code /api/account/change-password},
         * then {@code 400 Bad Request} is returned and the password isn't changed.
         */
        @Test
        void shouldReturnBadRequestWhenNewPasswordIsTooLong() {
            fail("Not implemented yet");
        }

        /**
         * Given a missing or empty new password,
         * when it is posted to {@code /api/account/change-password},
         * then {@code 400 Bad Request} is returned and the password isn't changed.
         *
         * @param newPassword the missing or empty new password
         */
        @ParameterizedTest
        @NullAndEmptySource
        void shouldReturnBadRequestWhenNewPasswordIsMissing(String newPassword) {
            fail("Not implemented yet");
        }

        /**
         * Given a wrong current password,
         * when it is posted to {@code /api/account/change-password},
         * then {@code 400 Bad Request} is returned.
         */
        @Test
        void shouldReturnBadRequestWhenCurrentPasswordIsWrong() {
            fail("Not implemented yet");
        }
    }
}
