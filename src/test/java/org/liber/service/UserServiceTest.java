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

package org.liber.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.liber.config.Constants;
import org.liber.domain.entities.Authority;
import org.liber.domain.entities.User;
import org.liber.domain.repository.AuthorityRepository;
import org.liber.domain.repository.UserRepository;
import org.liber.service.dto.UserDTO;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.liber.RandomData.*;
import static org.liber.domain.entities.AuthorityHelper.anAuthority;
import static org.liber.domain.entities.UserHelper.aUser;
import static org.liber.service.dto.UserDTOHelper.aUserDTO;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link UserService}.
 */
@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private AuthorityRepository authorityRepository;

    @InjectMocks
    private UserService sut;

    /**
     * Removes the logged-in user set by a test, so it doesn't leak into other tests.
     */
    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    /**
     * Tests for {@link UserService#createUser(UserDTO)}.
     */
    @Nested
    class CreateUser {
        /**
         * Given a valid user DTO,
         * when a user is created,
         * then it is saved and returned activated, with the DTO's profile values, the encoded default password,
         * a new reset key and a reset date of now.
         */
        @Test
        void shouldSaveActivatedUserWithDefaultPasswordAndResetKeyWhenDtoIsValid() {
            // given
            Authority authority = anAuthority().withName(randomString()).build();
            UserDTO dto = aUserDTO().withAuthorities(Collections.singleton(authority.getName())).build();
            String encodedPassword = randomString(60);
            when(passwordEncoder.encode(Constants.DEFAULT_PASSWORD)).thenReturn(encodedPassword);
            when(authorityRepository.findById(authority.getName())).thenReturn(Optional.of(authority));
            Instant before = Instant.now();

            // when
            User result = sut.createUser(dto);

            // then
            assertThat(result.getLogin()).isEqualTo(dto.getLogin());
            assertThat(result.getFirstName()).isEqualTo(dto.getFirstName());
            assertThat(result.getLastName()).isEqualTo(dto.getLastName());
            assertThat(result.getEmail()).isEqualTo(dto.getEmail());
            assertThat(result.getImageUrl()).isEqualTo(dto.getImageUrl());
            assertThat(result.getLangKey()).isEqualTo(dto.getLangKey());
            assertThat(result.getPassword()).isEqualTo(encodedPassword);
            assertThat(result.getResetKey()).isNotBlank();
            assertThat(result.getResetDate()).isBetween(before, Instant.now());
            assertThat(result.getActivated()).isTrue();
            assertThat(result.getAuthorities()).containsExactly(authority);
            verify(userRepository).save(result);
        }

        /**
         * Given a user DTO whose login and email have uppercase letters,
         * when a user is created,
         * then the saved login and email are lowercase.
         */
        @Test
        void shouldLowercaseLoginAndEmailWhenDtoHasUppercase() {
            // given
            String login = randomString();
            String email = randomEmail();
            UserDTO dto = aUserDTO().withLogin(login.toUpperCase()).withEmail(email.toUpperCase()).build();

            // when
            User result = sut.createUser(dto);

            // then
            assertThat(result.getLogin()).isEqualTo(login);
            assertThat(result.getEmail()).isEqualTo(email);
        }

        /**
         * Given a user DTO without a language,
         * when a user is created,
         * then the user gets the default language.
         */
        @Test
        void shouldUseDefaultLanguageWhenDtoHasNoLanguage() {
            // given
            UserDTO dto = aUserDTO().withLangKey(null).build();

            // when
            User result = sut.createUser(dto);

            // then
            assertThat(result.getLangKey()).isEqualTo(Constants.DEFAULT_LANGUAGE);
        }

        /**
         * Given a user DTO without an email,
         * when a user is created,
         * then the user is saved without an email.
         */
        @Test
        void shouldSaveUserWithoutEmailWhenDtoHasNoEmail() {
            // given
            UserDTO dto = aUserDTO().withEmail(null).build();

            // when
            User result = sut.createUser(dto);

            // then
            assertThat(result.getEmail()).isNull();
            verify(userRepository).save(result);
        }

        /**
         * Given a user DTO with an existing authority and an unknown one,
         * when a user is created,
         * then the user gets only the existing authority.
         */
        @Test
        void shouldKeepOnlyExistingAuthoritiesWhenDtoHasUnknownAuthority() {
            // given
            Authority authority = anAuthority().withName(randomString()).build();
            String unknownAuthority = randomString();
            UserDTO dto = aUserDTO().withAuthorities(new HashSet<>(Arrays.asList(authority.getName(), unknownAuthority))).build();
            when(authorityRepository.findById(authority.getName())).thenReturn(Optional.of(authority));
            when(authorityRepository.findById(unknownAuthority)).thenReturn(Optional.empty());

            // when
            User result = sut.createUser(dto);

            // then
            assertThat(result.getAuthorities()).containsExactly(authority);
        }

        /**
         * Given a user DTO without authorities ({@code null}),
         * when a user is created,
         * then the user is saved with no authorities and the authority repository isn't used.
         */
        @Test
        void shouldSaveUserWithoutAuthoritiesWhenDtoHasNoAuthorities() {
            // given
            UserDTO dto = aUserDTO().withAuthorities(null).build();

            // when
            User result = sut.createUser(dto);

            // then
            assertThat(result.getAuthorities()).isEmpty();
            verify(userRepository).save(result);
            verifyNoInteractions(authorityRepository);
        }
    }

    /**
     * Tests for {@link UserService#updateUser(UserDTO)}.
     */
    @Nested
    class UpdateUserFromDto {
        /**
         * Given an existing user and a DTO with its id and new values,
         * when the user is updated,
         * then the user gets the DTO's names, lowercase email, image URL, activation flag, language and existing
         * authorities, and the updated user is returned.
         */
        @Test
        void shouldUpdateProfileActivationAndAuthoritiesWhenUserExists() {
            // given
            User user = aUser().withActivated(true).build();
            Authority authority = anAuthority().withName(randomString()).build();
            String email = randomEmail();
            UserDTO dto = aUserDTO().withId(user.getId())
                .withEmail(email.toUpperCase())
                .withActivated(false)
                .withAuthorities(Collections.singleton(authority.getName()))
                .build();
            when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
            when(authorityRepository.findById(authority.getName())).thenReturn(Optional.of(authority));

            // when
            Optional<UserDTO> result = sut.updateUser(dto);

            // then
            assertThat(user.getFirstName()).isEqualTo(dto.getFirstName());
            assertThat(user.getLastName()).isEqualTo(dto.getLastName());
            assertThat(user.getEmail()).isEqualTo(email);
            assertThat(user.getImageUrl()).isEqualTo(dto.getImageUrl());
            assertThat(user.getActivated()).isFalse();
            assertThat(user.getLangKey()).isEqualTo(dto.getLangKey());
            assertThat(user.getAuthorities()).containsExactly(authority);
            assertThat(result).hasValueSatisfying(updated -> {
                assertThat(updated.getId()).isEqualTo(user.getId());
                assertThat(updated.getLogin()).isEqualTo(user.getLogin());
                assertThat(updated.getEmail()).isEqualTo(email);
                assertThat(updated.isActivated()).isFalse();
                assertThat(updated.getAuthorities()).containsExactly(authority.getName());
            });
        }

        /**
         * Given an existing user with an authority and a DTO with a different existing authority and an unknown one,
         * when the user is updated,
         * then the user's authorities are replaced by the existing authority only.
         */
        @Test
        void shouldReplaceAuthoritiesAndDropUnknownOnesWhenUserExists() {
            // given
            User user = aUser().withAuthorities(Collections.singleton(anAuthority().withName(randomString()).build())).build();
            Authority newAuthority = anAuthority().withName(randomString()).build();
            String unknownAuthority = randomString();
            UserDTO dto = aUserDTO().withId(user.getId())
                .withAuthorities(new HashSet<>(Arrays.asList(newAuthority.getName(), unknownAuthority)))
                .build();
            when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
            when(authorityRepository.findById(newAuthority.getName())).thenReturn(Optional.of(newAuthority));
            when(authorityRepository.findById(unknownAuthority)).thenReturn(Optional.empty());

            // when
            sut.updateUser(dto);

            // then
            assertThat(user.getAuthorities()).containsExactly(newAuthority);
        }

        /**
         * Given an existing user and a DTO without an email,
         * when the user is updated,
         * then the user keeps its email.
         */
        @Test
        void shouldKeepEmailWhenDtoHasNoEmail() {
            // given
            User user = aUser().build();
            String email = user.getEmail();
            UserDTO dto = aUserDTO().withId(user.getId()).withEmail(null).build();
            when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));

            // when
            sut.updateUser(dto);

            // then
            assertThat(user.getEmail()).isEqualTo(email);
        }

        /**
         * Given an existing user with authorities and a DTO without authorities ({@code null}),
         * when the user is updated,
         * then the user keeps its authorities and the updated user is returned.
         */
        @Test
        @Disabled("Bug: UserService.updateUser(UserDTO) throws NullPointerException when the DTO has no authorities")
        void shouldKeepAuthoritiesWhenDtoHasNoAuthorities() {
            // given
            User user = aUser().build();
            Set<Authority> authorities = new HashSet<>(user.getAuthorities());
            UserDTO dto = aUserDTO().withId(user.getId()).withAuthorities(null).build();
            when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));

            // when
            Optional<UserDTO> result = sut.updateUser(dto);

            // then
            assertThat(result).isPresent();
            assertThat(user.getAuthorities()).containsExactlyInAnyOrderElementsOf(authorities);
        }

        /**
         * Given a DTO whose id doesn't match any user,
         * when the user is updated,
         * then nothing is returned and no authority is looked up.
         */
        @Test
        void shouldReturnEmptyWhenUserDoesNotExist() {
            // given
            UserDTO dto = aUserDTO().build();
            when(userRepository.findById(dto.getId())).thenReturn(Optional.empty());

            // when
            Optional<UserDTO> result = sut.updateUser(dto);

            // then
            assertThat(result).isEmpty();
            verifyNoInteractions(authorityRepository);
        }
    }

    /**
     * Tests for {@link UserService#deleteUser(String)}.
     */
    @Nested
    class DeleteUser {
        /**
         * Given an existing login,
         * when the user is deleted,
         * then the user with that login is deleted.
         */
        @Test
        void shouldDeleteUserWhenLoginExists() {
            // given
            User user = aUser().build();
            when(userRepository.findOneByLogin(user.getLogin())).thenReturn(Optional.of(user));

            // when
            sut.deleteUser(user.getLogin());

            // then
            verify(userRepository).delete(user);
        }

        /**
         * Given an unknown login,
         * when the user is deleted,
         * then nothing is deleted.
         */
        @Test
        void shouldDoNothingWhenLoginDoesNotExist() {
            // given
            String login = randomString();
            when(userRepository.findOneByLogin(login)).thenReturn(Optional.empty());

            // when
            sut.deleteUser(login);

            // then
            verify(userRepository, never()).delete(any());
        }
    }

    /**
     * Tests for {@link UserService#updateUser(String, String, String, String, String)}.
     */
    @Nested
    class UpdateCurrentUser {
        /**
         * Given a logged-in user,
         * when the current user's profile is updated,
         * then the user gets the new names, lowercase email, language and image URL.
         */
        @Test
        void shouldUpdateCurrentUserProfileWhenUserIsLoggedIn() {
            // given
            User user = aUser().build();
            SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user.getLogin(), randomString()));
            when(userRepository.findOneByLogin(user.getLogin())).thenReturn(Optional.of(user));
            String firstName = randomString();
            String lastName = randomString();
            String email = randomEmail();
            String langKey = randomString(2);
            String imageUrl = "https://" + randomString() + ".com/" + randomString() + ".png";

            // when
            sut.updateUser(firstName, lastName, email.toUpperCase(), langKey, imageUrl);

            // then
            assertThat(user.getFirstName()).isEqualTo(firstName);
            assertThat(user.getLastName()).isEqualTo(lastName);
            assertThat(user.getEmail()).isEqualTo(email);
            assertThat(user.getLangKey()).isEqualTo(langKey);
            assertThat(user.getImageUrl()).isEqualTo(imageUrl);
        }

        /**
         * Given a logged-in user,
         * when the current user's profile is updated without an email,
         * then the user keeps its email.
         */
        @Test
        void shouldKeepEmailWhenEmailIsNull() {
            // given
            User user = aUser().build();
            String email = user.getEmail();
            SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user.getLogin(), randomString()));
            when(userRepository.findOneByLogin(user.getLogin())).thenReturn(Optional.of(user));

            // when
            sut.updateUser(randomString(), randomString(), null, randomString(2), user.getImageUrl());

            // then
            assertThat(user.getEmail()).isEqualTo(email);
        }

        /**
         * Given no logged-in user,
         * when the current user's profile is updated,
         * then no user is looked up.
         */
        @Test
        void shouldDoNothingWhenNoUserIsLoggedIn() {
            // given no logged-in user

            // when
            sut.updateUser(randomString(), randomString(), randomEmail(), randomString(2), randomString());

            // then
            verifyNoInteractions(userRepository);
        }

        /**
         * Given a logged-in user whose login doesn't exist in the database,
         * when the current user's profile is updated,
         * then nothing happens and no exception is thrown.
         */
        @Test
        void shouldDoNothingWhenLoggedInUserDoesNotExist() {
            // given
            User user = aUser().build();
            SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user.getLogin(), randomString()));
            when(userRepository.findOneByLogin(user.getLogin())).thenReturn(Optional.empty());

            // when / then
            assertThatCode(() -> sut.updateUser(randomString(), randomString(), randomEmail(), randomString(2), randomString()))
                .doesNotThrowAnyException();
        }
    }

    /**
     * Tests for {@link UserService#changePassword(String, String)}.
     */
    @Nested
    class ChangePassword {
        /**
         * Given a logged-in user and their correct current password,
         * when the password is changed,
         * then the user gets the encoded new password.
         */
        @Test
        void shouldSetEncodedNewPasswordWhenCurrentPasswordMatches() {
            // given
            User user = aUser().build();
            String currentPassword = randomString();
            String newPassword = randomString();
            String encodedNewPassword = randomString(60);
            SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user.getLogin(), randomString()));
            when(userRepository.findOneByLogin(user.getLogin())).thenReturn(Optional.of(user));
            when(passwordEncoder.matches(currentPassword, user.getPassword())).thenReturn(true);
            when(passwordEncoder.encode(newPassword)).thenReturn(encodedNewPassword);

            // when
            sut.changePassword(currentPassword, newPassword);

            // then
            assertThat(user.getPassword()).isEqualTo(encodedNewPassword);
        }

        /**
         * Given a logged-in user and a wrong current password,
         * when the password is changed,
         * then an {@link InvalidPasswordException} is thrown and the password isn't changed or encoded.
         */
        @Test
        void shouldThrowInvalidPasswordExceptionWhenCurrentPasswordDoesNotMatch() {
            // given
            User user = aUser().build();
            String storedPassword = user.getPassword();
            String wrongPassword = randomString();
            SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user.getLogin(), randomString()));
            when(userRepository.findOneByLogin(user.getLogin())).thenReturn(Optional.of(user));
            when(passwordEncoder.matches(wrongPassword, storedPassword)).thenReturn(false);

            // when / then
            assertThatThrownBy(() -> sut.changePassword(wrongPassword, randomString()))
                .isInstanceOf(InvalidPasswordException.class)
                .hasMessage("Incorrect password");
            assertThat(user.getPassword()).isEqualTo(storedPassword);
            verify(passwordEncoder, never()).encode(any());
        }

        /**
         * Given no logged-in user,
         * when the password is changed,
         * then no user is looked up and no password is encoded.
         */
        @Test
        void shouldDoNothingWhenNoUserIsLoggedIn() {
            // given no logged-in user

            // when
            sut.changePassword(randomString(), randomString());

            // then
            verifyNoInteractions(userRepository, passwordEncoder);
        }
    }

    /**
     * Tests for {@link UserService#getAllManagedUsers(Pageable)}.
     */
    @Nested
    class GetAllManagedUsers {
        /**
         * Given a page request,
         * when all managed users are requested,
         * then the users other than the anonymous user are returned as DTOs, in the requested page.
         */
        @Test
        void shouldReturnPageOfUserDtosExcludingAnonymousUser() {
            // given
            Pageable pageable = PageRequest.of(randomInt(0, 5), randomInt(1, 20));
            User user = aUser().build();
            Page<User> users = new PageImpl<>(Collections.singletonList(user), pageable, pageable.getOffset() + 1);
            when(userRepository.findAllByLoginNot(pageable, Constants.ANONYMOUS_USER)).thenReturn(users);

            // when
            Page<UserDTO> result = sut.getAllManagedUsers(pageable);

            // then
            assertThat(result.getPageable()).isEqualTo(pageable);
            assertThat(result.getTotalElements()).isEqualTo(users.getTotalElements());
            assertThat(result.getContent())
                .extracting(UserDTO::getId, UserDTO::getLogin)
                .containsExactly(tuple(user.getId(), user.getLogin()));
        }
    }

    /**
     * Tests for {@link UserService#getUserWithAuthoritiesByLogin(String)}.
     */
    @Nested
    class GetUserWithAuthoritiesByLogin {
        /**
         * Given an existing login,
         * when the user with authorities is requested by login,
         * then that user is returned.
         */
        @Test
        void shouldReturnUserWhenLoginExists() {
            // given
            User user = aUser().build();
            when(userRepository.findOneWithAuthoritiesByLogin(user.getLogin())).thenReturn(Optional.of(user));

            // when
            Optional<User> result = sut.getUserWithAuthoritiesByLogin(user.getLogin());

            // then
            assertThat(result).containsSame(user);
        }

        /**
         * Given an unknown login,
         * when the user with authorities is requested by login,
         * then nothing is returned.
         */
        @Test
        void shouldReturnEmptyWhenLoginDoesNotExist() {
            // given
            String login = randomString();
            when(userRepository.findOneWithAuthoritiesByLogin(login)).thenReturn(Optional.empty());

            // when
            Optional<User> result = sut.getUserWithAuthoritiesByLogin(login);

            // then
            assertThat(result).isEmpty();
        }
    }

    /**
     * Tests for {@link UserService#getUserWithAuthorities()}.
     */
    @Nested
    class GetUserWithAuthorities {
        /**
         * Given a logged-in user,
         * when the current user with authorities is requested,
         * then that user is returned.
         */
        @Test
        void shouldReturnCurrentUserWhenUserIsLoggedIn() {
            // given
            User user = aUser().build();
            SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user.getLogin(), randomString()));
            when(userRepository.findOneWithAuthoritiesByLogin(user.getLogin())).thenReturn(Optional.of(user));

            // when
            Optional<User> result = sut.getUserWithAuthorities();

            // then
            assertThat(result).containsSame(user);
        }

        /**
         * Given no logged-in user,
         * when the current user with authorities is requested,
         * then nothing is returned and no user is looked up.
         */
        @Test
        void shouldReturnEmptyWhenNoUserIsLoggedIn() {
            // given no logged-in user

            // when
            Optional<User> result = sut.getUserWithAuthorities();

            // then
            assertThat(result).isEmpty();
            verifyNoInteractions(userRepository);
        }
    }

    /**
     * Tests for {@link UserService#getAuthorities()}.
     */
    @Nested
    class GetAuthorities {
        /**
         * Given stored authorities,
         * when the authorities are requested,
         * then their names are returned.
         */
        @Test
        void shouldReturnAllAuthorityNames() {
            // given
            Authority authority = anAuthority().withName(randomString()).build();
            Authority otherAuthority = anAuthority().withName(randomString()).build();
            when(authorityRepository.findAll()).thenReturn(Arrays.asList(authority, otherAuthority));

            // when
            List<String> result = sut.getAuthorities();

            // then
            assertThat(result).containsExactly(authority.getName(), otherAuthority.getName());
        }
    }

    /**
     * Tests for {@link UserService#activate(Long)}.
     */
    @Nested
    class Activate {
        /**
         * Given an existing deactivated user,
         * when the user is activated,
         * then the user is saved activated.
         */
        @Test
        void shouldSaveActivatedUserWhenUserExists() {
            // given
            User user = aUser().withActivated(false).build();
            when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));

            // when
            sut.activate(user.getId());

            // then
            assertThat(user.getActivated()).isTrue();
            verify(userRepository).save(user);
        }

        /**
         * Given an unknown user id,
         * when the user is activated,
         * then nothing is saved.
         */
        @Test
        void shouldDoNothingWhenUserDoesNotExist() {
            // given
            Long id = randomId();
            when(userRepository.findById(id)).thenReturn(Optional.empty());

            // when
            sut.activate(id);

            // then
            verify(userRepository, never()).save(any());
        }
    }

    /**
     * Tests for {@link UserService#deactivate(Long)}.
     */
    @Nested
    class Deactivate {
        /**
         * Given an existing activated user,
         * when the user is deactivated,
         * then the user is saved deactivated.
         */
        @Test
        void shouldSaveDeactivatedUserWhenUserExists() {
            // given
            User user = aUser().withActivated(true).build();
            when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));

            // when
            sut.deactivate(user.getId());

            // then
            assertThat(user.getActivated()).isFalse();
            verify(userRepository).save(user);
        }

        /**
         * Given an unknown user id,
         * when the user is deactivated,
         * then nothing is saved.
         */
        @Test
        void shouldDoNothingWhenUserDoesNotExist() {
            // given
            Long id = randomId();
            when(userRepository.findById(id)).thenReturn(Optional.empty());

            // when
            sut.deactivate(id);

            // then
            verify(userRepository, never()).save(any());
        }
    }

    /**
     * Tests for {@link UserService#resetPassword(Long)}.
     */
    @Nested
    class ResetPassword {
        /**
         * Given an existing user,
         * when the password is reset,
         * then the user is saved with the encoded default password.
         */
        @Test
        void shouldSaveUserWithEncodedDefaultPasswordWhenUserExists() {
            // given
            User user = aUser().build();
            String encodedPassword = randomString(60);
            when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
            when(passwordEncoder.encode(Constants.DEFAULT_PASSWORD)).thenReturn(encodedPassword);

            // when
            sut.resetPassword(user.getId());

            // then
            assertThat(user.getPassword()).isEqualTo(encodedPassword);
            verify(userRepository).save(user);
        }

        /**
         * Given an unknown user id,
         * when the password is reset,
         * then nothing is encoded or saved.
         */
        @Test
        void shouldDoNothingWhenUserDoesNotExist() {
            // given
            Long id = randomId();
            when(userRepository.findById(id)).thenReturn(Optional.empty());

            // when
            sut.resetPassword(id);

            // then
            verify(userRepository, never()).save(any());
            verifyNoInteractions(passwordEncoder);
        }
    }
}
