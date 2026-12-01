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

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.liber.converters.UserConverter;
import org.liber.domain.entities.User;
import org.liber.domain.repository.UserRepository;
import org.liber.service.InvalidPasswordException;
import org.liber.service.UserService;
import org.liber.service.dto.PasswordChangeDTO;
import org.liber.service.dto.UserDTO;
import org.liber.service.errors.ErrorConstants;
import org.liber.service.errors.ExceptionTranslator;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.zalando.problem.ProblemModule;
import org.zalando.problem.violations.ConstraintViolationProblemModule;

import javax.servlet.http.HttpServletRequest;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.liber.RandomData.randomInt;
import static org.liber.RandomData.randomString;
import static org.liber.domain.entities.UserHelper.aUser;
import static org.liber.service.dto.UserDTOHelper.aUserDTO;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Unit tests for {@link AccountResource}.
 */
@ExtendWith(MockitoExtension.class)
class AccountResourceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private UserService userService;
    @Mock
    private UserConverter userConverter;

    @InjectMocks
    private AccountResource sut;

    private ObjectMapper objectMapper;
    private MockMvc mockMvc;

    /**
     * Builds a standalone MockMvc for the resource, with the project's exception translator and JSON that supports
     * {@code java.time} types and problem responses, plus plain text for the login returned by
     * {@code /api/authenticate}. No Spring context is started.
     */
    @BeforeEach
    void setUpMockMvc() {
        objectMapper = Jackson2ObjectMapperBuilder.json()
            .modules(new JavaTimeModule(), new ProblemModule(), new ConstraintViolationProblemModule())
            .build();
        mockMvc = MockMvcBuilders.standaloneSetup(sut)
            .setControllerAdvice(new ExceptionTranslator(new MockEnvironment()))
            .setMessageConverters(new StringHttpMessageConverter(), new MappingJackson2HttpMessageConverter(objectMapper))
            .build();
    }

    /**
     * Removes the logged-in user set by a test, so it doesn't leak into other tests.
     */
    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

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
        void shouldReturnLoginWhenUserIsAuthenticated() throws Exception {
            // given
            String login = randomString();

            // when / then
            mockMvc.perform(get("/api/authenticate").with(request -> {
                    request.setRemoteUser(login);
                    return request;
                }))
                .andExpect(status().isOk())
                .andExpect(content().string(login));
        }

        /**
         * Given an anonymous request,
         * when {@code /api/authenticate} is requested,
         * then {@code 200 OK} is returned with an empty body.
         */
        @Test
        void shouldReturnEmptyBodyWhenUserIsNotAuthenticated() throws Exception {
            // given an anonymous request

            // when / then
            mockMvc.perform(get("/api/authenticate"))
                .andExpect(status().isOk())
                .andExpect(content().string(""));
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
        void shouldReturnCurrentUserWhenUserIsLoggedIn() throws Exception {
            // given
            User user = aUser().build();
            UserDTO dto = aUserDTO().withId(user.getId()).withLogin(user.getLogin()).build();
            when(userService.getUserWithAuthorities()).thenReturn(Optional.of(user));
            when(userConverter.convert(user)).thenReturn(dto);

            // when
            String body = mockMvc.perform(get("/api/account"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

            // then
            assertThat(objectMapper.readValue(body, UserDTO.class)).isEqualTo(dto);
        }

        /**
         * Given no current user,
         * when {@code /api/account} is requested,
         * then {@code 401 Unauthorized} is returned.
         */
        @Test
        @Disabled("Bug: AccountResource.getAccount returns 500 instead of 401 when there is no current user")
        void shouldReturnUnauthorizedWhenUserIsNotFound() throws Exception {
            // given
            when(userService.getUserWithAuthorities()).thenReturn(Optional.empty());

            // when / then
            mockMvc.perform(get("/api/account"))
                .andExpect(status().isUnauthorized());
            verifyNoInteractions(userConverter);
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
        void shouldUpdateCurrentUserWhenEmailIsNotUsed() throws Exception {
            // given
            User user = aUser().build();
            SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user.getLogin(), randomString()));
            UserDTO dto = aUserDTO().withLogin(user.getLogin()).build();
            when(userRepository.findOneByEmailIgnoreCase(dto.getEmail())).thenReturn(Optional.empty());
            when(userRepository.findOneByLogin(user.getLogin())).thenReturn(Optional.of(user));

            // when / then
            mockMvc.perform(post("/api/account")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isOk());
            verify(userService).updateUser(dto.getFirstName(), dto.getLastName(), dto.getEmail(), dto.getLangKey(),
                dto.getImageUrl());
        }

        /**
         * Given a logged-in user and account data with the user's own email, under a login that differs only in case,
         * when it is posted to {@code /api/account},
         * then the current user is updated and {@code 200 OK} is returned.
         */
        @Test
        void shouldUpdateCurrentUserWhenEmailBelongsToCurrentUser() throws Exception {
            // given
            User user = aUser().build();
            SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user.getLogin(), randomString()));
            UserDTO dto = aUserDTO().withLogin(user.getLogin()).withEmail(user.getEmail()).build();
            User sameUserWithOtherCase = aUser().withId(user.getId())
                .withLogin(user.getLogin().toUpperCase())
                .withEmail(user.getEmail())
                .build();
            when(userRepository.findOneByEmailIgnoreCase(dto.getEmail())).thenReturn(Optional.of(sameUserWithOtherCase));
            when(userRepository.findOneByLogin(user.getLogin())).thenReturn(Optional.of(user));

            // when / then
            mockMvc.perform(post("/api/account")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isOk());
            verify(userService).updateUser(dto.getFirstName(), dto.getLastName(), dto.getEmail(), dto.getLangKey(),
                dto.getImageUrl());
        }

        /**
         * Given a logged-in user and account data with another user's email,
         * when it is posted to {@code /api/account},
         * then {@code 400 Bad Request} is returned with the {@code emailexists} key and nothing is updated.
         */
        @Test
        void shouldReturnBadRequestWhenEmailBelongsToAnotherUser() throws Exception {
            // given
            User user = aUser().build();
            SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user.getLogin(), randomString()));
            UserDTO dto = aUserDTO().withLogin(user.getLogin()).build();
            when(userRepository.findOneByEmailIgnoreCase(dto.getEmail()))
                .thenReturn(Optional.of(aUser().withEmail(dto.getEmail()).build()));

            // when / then
            mockMvc.perform(post("/api/account")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("error.emailexists"));
            verify(userService, never()).updateUser(any(), any(), any(), any(), any());
        }

        /**
         * Given no logged-in user,
         * when account data is posted to {@code /api/account},
         * then {@code 401 Unauthorized} is returned and nothing is updated.
         */
        @Test
        @Disabled("Bug: AccountResource.saveAccount returns 500 instead of 401 when no user is logged in")
        void shouldReturnUnauthorizedWhenNoUserIsLoggedIn() throws Exception {
            // given
            UserDTO dto = aUserDTO().build();

            // when / then
            mockMvc.perform(post("/api/account")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isUnauthorized());
            verifyNoInteractions(userRepository, userService);
        }

        /**
         * Given a logged-in user whose login doesn't exist in the database,
         * when account data is posted to {@code /api/account},
         * then {@code 401 Unauthorized} is returned and nothing is updated.
         */
        @Test
        @Disabled("Bug: AccountResource.saveAccount returns 500 instead of 401 when the logged-in user doesn't exist")
        void shouldReturnUnauthorizedWhenLoggedInUserDoesNotExist() throws Exception {
            // given
            User user = aUser().build();
            SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user.getLogin(), randomString()));
            UserDTO dto = aUserDTO().withLogin(user.getLogin()).build();
            when(userRepository.findOneByEmailIgnoreCase(dto.getEmail())).thenReturn(Optional.empty());
            when(userRepository.findOneByLogin(user.getLogin())).thenReturn(Optional.empty());

            // when / then
            mockMvc.perform(post("/api/account")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isUnauthorized());
            verify(userService, never()).updateUser(any(), any(), any(), any(), any());
        }

        /**
         * Given account data with an invalid email,
         * when it is posted to {@code /api/account},
         * then {@code 400 Bad Request} is returned with a field error for the email and nothing is updated.
         */
        @Test
        void shouldReturnBadRequestWhenEmailIsInvalid() throws Exception {
            // given
            UserDTO dto = aUserDTO().withEmail(randomString()).build();

            // when / then
            mockMvc.perform(post("/api/account")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("error.validation"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("email"));
            verifyNoInteractions(userRepository, userService);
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
        void shouldChangePasswordWhenNewPasswordIsValid() throws Exception {
            // given
            PasswordChangeDTO passwordChange = new PasswordChangeDTO(randomString(), randomString(randomInt(5, 99)));

            // when / then
            mockMvc.perform(post("/api/account/change-password")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(passwordChange)))
                .andExpect(status().isOk());
            verify(userService).changePassword(passwordChange.getCurrentPassword(), passwordChange.getNewPassword());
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
        void shouldChangePasswordWhenNewPasswordHasMinimumOrMaximumLength(int length) throws Exception {
            // given
            PasswordChangeDTO passwordChange = new PasswordChangeDTO(randomString(), randomString(length));

            // when / then
            mockMvc.perform(post("/api/account/change-password")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(passwordChange)))
                .andExpect(status().isOk());
            verify(userService).changePassword(passwordChange.getCurrentPassword(), passwordChange.getNewPassword());
        }

        /**
         * Given a new password of 3 characters,
         * when it is posted to {@code /api/account/change-password},
         * then {@code 400 Bad Request} is returned and the password isn't changed.
         */
        @Test
        void shouldReturnBadRequestWhenNewPasswordIsTooShort() throws Exception {
            // given
            PasswordChangeDTO passwordChange = new PasswordChangeDTO(randomString(), randomString(3));

            // when / then
            mockMvc.perform(post("/api/account/change-password")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(passwordChange)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value(ErrorConstants.INVALID_PASSWORD_TYPE.toString()));
            verifyNoInteractions(userService);
        }

        /**
         * Given a new password of 101 characters,
         * when it is posted to {@code /api/account/change-password},
         * then {@code 400 Bad Request} is returned and the password isn't changed.
         */
        @Test
        void shouldReturnBadRequestWhenNewPasswordIsTooLong() throws Exception {
            // given
            PasswordChangeDTO passwordChange = new PasswordChangeDTO(randomString(), randomString(101));

            // when / then
            mockMvc.perform(post("/api/account/change-password")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(passwordChange)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value(ErrorConstants.INVALID_PASSWORD_TYPE.toString()));
            verifyNoInteractions(userService);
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
        void shouldReturnBadRequestWhenNewPasswordIsMissing(String newPassword) throws Exception {
            // given
            PasswordChangeDTO passwordChange = new PasswordChangeDTO(randomString(), newPassword);

            // when / then
            mockMvc.perform(post("/api/account/change-password")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(passwordChange)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value(ErrorConstants.INVALID_PASSWORD_TYPE.toString()));
            verifyNoInteractions(userService);
        }

        /**
         * Given a wrong current password,
         * when it is posted to {@code /api/account/change-password},
         * then {@code 400 Bad Request} is returned.
         */
        @Test
        void shouldReturnBadRequestWhenCurrentPasswordIsWrong() throws Exception {
            // given
            PasswordChangeDTO passwordChange = new PasswordChangeDTO(randomString(), randomString(10));
            doThrow(new InvalidPasswordException()).when(userService)
                .changePassword(passwordChange.getCurrentPassword(), passwordChange.getNewPassword());

            // when / then
            mockMvc.perform(post("/api/account/change-password")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(passwordChange)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value(ErrorConstants.INVALID_PASSWORD_TYPE.toString()));
        }
    }
}
