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

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.liber.domain.entities.Authority;
import org.liber.domain.entities.User;
import org.liber.domain.repository.UserRepository;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.liber.RandomData.randomEmail;
import static org.liber.RandomData.randomString;
import static org.liber.domain.entities.AuthorityHelper.anAuthority;
import static org.liber.domain.entities.UserHelper.aUser;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link DomainUserDetailsService}.
 */
@ExtendWith(MockitoExtension.class)
class DomainUserDetailsServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private DomainUserDetailsService sut;

    /**
     * Tests for {@link DomainUserDetailsService#loadUserByUsername(String)}.
     */
    @Nested
    class LoadUserByUsername {

        /**
         * Given an activated user with authorities,
         * when it is loaded by its login,
         * then user details with the user's login, password hash and authorities are returned.
         */
        @Test
        void shouldReturnUserDetailsWithLoginPasswordAndAuthoritiesWhenLoginExists() {
            // given
            Authority first = anAuthority().withName("ROLE_" + randomString().toUpperCase(Locale.ENGLISH)).build();
            Authority second = anAuthority().withName("ROLE_" + randomString().toUpperCase(Locale.ENGLISH)).build();
            User user = aUser()
                .withLogin(randomString())
                .withActivated(true)
                .withAuthorities(new HashSet<>(Arrays.asList(first, second)))
                .build();
            when(userRepository.findOneWithAuthoritiesByLogin(user.getLogin())).thenReturn(Optional.of(user));

            // when
            UserDetails result = sut.loadUserByUsername(user.getLogin());

            // then
            assertThat(result.getUsername()).isEqualTo(user.getLogin());
            assertThat(result.getPassword()).isEqualTo(user.getPassword());
            assertThat(result.getAuthorities()).extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder(first.getName(), second.getName());
        }

        /**
         * Given an activated user,
         * when it is loaded by its login written in uppercase,
         * then the user is found by the lowercase login.
         */
        @Test
        void shouldFindUserByLowercaseLoginWhenLoginHasUppercaseLetters() {
            // given
            User user = aUser().withLogin(randomString()).withActivated(true).build();
            when(userRepository.findOneWithAuthoritiesByLogin(user.getLogin())).thenReturn(Optional.of(user));

            // when
            UserDetails result = sut.loadUserByUsername(user.getLogin().toUpperCase(Locale.ENGLISH));

            // then
            assertThat(result.getUsername()).isEqualTo(user.getLogin());
        }

        /**
         * Given an activated user,
         * when it is loaded by its email,
         * then the user is found by email (ignoring case) and the user details have the user's login, not the email.
         */
        @Test
        void shouldReturnUserDetailsWithLoginWhenEmailExists() {
            // given
            User user = aUser().withLogin(randomString()).withEmail(randomEmail()).withActivated(true).build();
            String email = user.getEmail().toUpperCase(Locale.ENGLISH);
            when(userRepository.findOneWithAuthoritiesByEmailIgnoreCase(email)).thenReturn(Optional.of(user));

            // when
            UserDetails result = sut.loadUserByUsername(email);

            // then
            assertThat(result.getUsername()).isEqualTo(user.getLogin());
            assertThat(result.getPassword()).isEqualTo(user.getPassword());
        }

        /**
         * Given an unknown login,
         * when it is loaded,
         * then a {@link UsernameNotFoundException} is thrown.
         */
        @Test
        void shouldThrowUsernameNotFoundExceptionWhenLoginDoesNotExist() {
            // given
            String login = randomString();
            when(userRepository.findOneWithAuthoritiesByLogin(login)).thenReturn(Optional.empty());

            // when / then
            assertThatThrownBy(() -> sut.loadUserByUsername(login))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessageContaining(login);
        }

        /**
         * Given an unknown email,
         * when it is loaded,
         * then a {@link UsernameNotFoundException} is thrown.
         */
        @Test
        void shouldThrowUsernameNotFoundExceptionWhenEmailDoesNotExist() {
            // given
            String email = randomEmail();
            when(userRepository.findOneWithAuthoritiesByEmailIgnoreCase(email)).thenReturn(Optional.empty());

            // when / then
            assertThatThrownBy(() -> sut.loadUserByUsername(email))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessageContaining(email);
        }

        /**
         * Given a user that isn't activated,
         * when it is loaded by its login,
         * then a {@link UserNotActivatedException} is thrown.
         */
        @Test
        void shouldThrowUserNotActivatedExceptionWhenUserIsNotActivated() {
            // given
            User user = aUser().withLogin(randomString()).withActivated(false).build();
            when(userRepository.findOneWithAuthoritiesByLogin(user.getLogin())).thenReturn(Optional.of(user));

            // when / then
            assertThatThrownBy(() -> sut.loadUserByUsername(user.getLogin()))
                .isInstanceOf(UserNotActivatedException.class)
                .hasMessageContaining(user.getLogin());
        }
    }
}
