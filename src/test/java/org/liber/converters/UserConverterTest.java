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

package org.liber.converters;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.liber.config.Constants;
import org.liber.domain.entities.Authority;
import org.liber.domain.entities.User;
import org.liber.security.AuthoritiesConstants;
import org.liber.service.dto.UserDTO;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.liber.domain.entities.AuthorityHelper.anAuthority;
import static org.liber.domain.entities.UserHelper.aUser;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link UserConverter}.
 */
@ExtendWith(MockitoExtension.class)
class UserConverterTest {

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserConverter sut;

    /**
     * Tests for {@link UserConverter#convert(User)}.
     */
    @Nested
    class Convert {

        /**
         * Given a user with every value and several authorities,
         * when it is converted,
         * then the DTO has the user's values, audit data and the names of its authorities.
         */
        @Test
        void shouldCopyValuesAndAuthorityNamesWhenUserIsComplete() {
            // given
            Set<Authority> authorities = new HashSet<>(Arrays.asList(
                anAuthority().withName(AuthoritiesConstants.USER).build(),
                anAuthority().withName(AuthoritiesConstants.SOCIAL_ASSISTANT).build()));
            User user = aUser().withAuthorities(authorities).build();
            when(passwordEncoder.matches(Constants.DEFAULT_PASSWORD, user.getPassword())).thenReturn(false);

            // when
            UserDTO result = sut.convert(user);

            // then
            assertThat(result)
                .extracting(UserDTO::getId, UserDTO::getLogin, UserDTO::getFirstName, UserDTO::getLastName,
                    UserDTO::getEmail, UserDTO::isActivated, UserDTO::getImageUrl, UserDTO::getLangKey,
                    UserDTO::getCreatedBy, UserDTO::getCreatedDate, UserDTO::getLastModifiedBy,
                    UserDTO::getLastModifiedDate)
                .containsExactly(user.getId(), user.getLogin(), user.getFirstName(), user.getLastName(),
                    user.getEmail(), user.getActivated(), user.getImageUrl(), user.getLangKey(),
                    user.getCreatedBy(), user.getCreatedDate(), user.getLastModifiedBy(),
                    user.getLastModifiedDate());
            assertThat(result.getAuthorities())
                .containsExactlyInAnyOrder(AuthoritiesConstants.USER, AuthoritiesConstants.SOCIAL_ASSISTANT);
        }

        /**
         * Given a user whose password is the default password,
         * when it is converted,
         * then the DTO says the password should be changed.
         */
        @Test
        void shouldAskToChangePasswordWhenPasswordIsTheDefault() {
            // given
            User user = aUser().build();
            when(passwordEncoder.matches(Constants.DEFAULT_PASSWORD, user.getPassword())).thenReturn(true);

            // when
            UserDTO result = sut.convert(user);

            // then
            assertThat(result.getShouldChangePassword()).isTrue();
        }

        /**
         * Given a user whose password isn't the default password,
         * when it is converted,
         * then the DTO says the password doesn't need to be changed.
         */
        @Test
        void shouldNotAskToChangePasswordWhenPasswordIsNotTheDefault() {
            // given
            User user = aUser().build();
            when(passwordEncoder.matches(Constants.DEFAULT_PASSWORD, user.getPassword())).thenReturn(false);

            // when
            UserDTO result = sut.convert(user);

            // then
            assertThat(result.getShouldChangePassword()).isFalse();
        }

        /**
         * Given a user without authorities,
         * when it is converted,
         * then the DTO's authorities are an empty set.
         */
        @Test
        void shouldReturnEmptyAuthoritiesWhenUserHasNoAuthorities() {
            // given
            User user = aUser().withAuthorities(new HashSet<>()).build();

            // when
            UserDTO result = sut.convert(user);

            // then
            assertThat(result.getAuthorities()).isEmpty();
        }
    }
}
