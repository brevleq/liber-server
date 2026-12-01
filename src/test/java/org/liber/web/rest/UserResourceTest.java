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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.liber.domain.entities.Authority;
import org.liber.domain.entities.User;
import org.liber.domain.repository.UserRepository;
import org.liber.service.MailService;
import org.liber.service.UserService;
import org.liber.service.dto.UserDTO;
import org.liber.service.errors.ExceptionTranslator;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.zalando.problem.ProblemModule;
import org.zalando.problem.violations.ConstraintViolationProblemModule;

import java.util.Arrays;
import java.util.Collections;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.liber.RandomData.*;
import static org.liber.domain.entities.AuthorityHelper.anAuthority;
import static org.liber.domain.entities.UserHelper.aUser;
import static org.liber.service.dto.UserDTOHelper.aUserDTO;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Unit tests for {@link UserResource}.
 */
@ExtendWith(MockitoExtension.class)
class UserResourceTest {

    @Mock
    private UserService userService;
    @Mock
    private UserRepository userRepository;
    @Mock
    private MailService mailService;

    @InjectMocks
    private UserResource sut;

    private String applicationName;
    private ObjectMapper objectMapper;
    private MockMvc mockMvc;

    /**
     * Builds a standalone MockMvc for the resource, with the project's exception translator, pageable
     * arguments and JSON that supports {@code java.time} types and problem responses, and gives the resource a random
     * application name for its alert headers. No Spring context is started.
     */
    @BeforeEach
    void setUpMockMvc() {
        applicationName = randomString();
        ReflectionTestUtils.setField(sut, "applicationName", applicationName);
        objectMapper = Jackson2ObjectMapperBuilder.json()
            .modules(new JavaTimeModule(), new ProblemModule(), new ConstraintViolationProblemModule())
            .build();
        mockMvc = MockMvcBuilders.standaloneSetup(sut)
            .setControllerAdvice(new ExceptionTranslator(new MockEnvironment()))
            .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
            .setConversionService(TestUtil.createFormattingConversionService())
            .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
            .build();
    }

    /**
     * Tests for {@link UserResource#createUser(UserDTO)}.
     */
    @Nested
    class CreateUser {

        /**
         * Given a valid new user whose login and email aren't used,
         * when it is posted to {@code /api/users},
         * then {@code 201 Created} is returned with the user's location, an alert header and the created user, and a creation email is sent.
         */
        @Test
        void shouldReturnCreatedUserAndSendCreationEmailWhenUserIsValid() throws Exception {
            // given
            UserDTO dto = aUserDTO().withId(null).build();
            User created = aUser().withLogin(dto.getLogin()).withEmail(dto.getEmail()).build();
            when(userService.createUser(dto)).thenReturn(created);

            // when / then
            mockMvc.perform(post("/api/users")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/users/" + created.getLogin()))
                .andExpect(header().string("X-" + applicationName + "-alert", "A user is created with identifier " + created.getLogin()))
                .andExpect(jsonPath("$.id").value(created.getId()))
                .andExpect(jsonPath("$.login").value(created.getLogin()))
                .andExpect(jsonPath("$.email").value(created.getEmail()));
            verify(mailService).sendCreationEmail(created);
        }

        /**
         * Given a valid new user,
         * when it is posted to {@code /api/users},
         * then the response body has no password hash, activation key or reset key.
         */
        @Test
        void shouldNotExposePasswordOrKeysWhenUserIsCreated() throws Exception {
            // given
            UserDTO dto = aUserDTO().withId(null).build();
            User created = aUser().withLogin(dto.getLogin()).build();
            when(userService.createUser(dto)).thenReturn(created);

            // when
            String body = mockMvc.perform(post("/api/users")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

            // then
            assertThat(body).doesNotContain(created.getPassword(), created.getActivationKey(), created.getResetKey());
        }

        /**
         * Given a new user that already has an id,
         * when it is posted to {@code /api/users},
         * then {@code 400 Bad Request} is returned with the {@code idexists} key, and no user is created and no email is sent.
         */
        @Test
        void shouldReturnBadRequestWhenUserHasId() throws Exception {
            // given
            UserDTO dto = aUserDTO().build();

            // when / then
            mockMvc.perform(post("/api/users")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("error.idexists"));
            verify(userService, never()).createUser(any());
            verifyNoInteractions(mailService);
        }

        /**
         * Given a new user whose login, ignoring case, belongs to another user,
         * when it is posted to {@code /api/users},
         * then {@code 400 Bad Request} is returned with the {@code userexists} key, and no user is created and no email is sent.
         */
        @Test
        void shouldReturnBadRequestWhenLoginIsAlreadyUsed() throws Exception {
            // given
            String login = randomString();
            UserDTO dto = aUserDTO().withId(null).withLogin(login.toUpperCase()).build();
            when(userRepository.findOneByLogin(login)).thenReturn(Optional.of(aUser().withLogin(login).build()));

            // when / then
            mockMvc.perform(post("/api/users")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("error.userexists"));
            verify(userService, never()).createUser(any());
            verifyNoInteractions(mailService);
        }

        /**
         * Given a new user whose email belongs to another user,
         * when it is posted to {@code /api/users},
         * then {@code 400 Bad Request} is returned with the {@code emailexists} key, and no user is created and no email is sent.
         */
        @Test
        void shouldReturnBadRequestWhenEmailIsAlreadyUsed() throws Exception {
            // given
            UserDTO dto = aUserDTO().withId(null).build();
            when(userRepository.findOneByLogin(dto.getLogin())).thenReturn(Optional.empty());
            when(userRepository.findOneByEmailIgnoreCase(dto.getEmail()))
                .thenReturn(Optional.of(aUser().withEmail(dto.getEmail()).build()));

            // when / then
            mockMvc.perform(post("/api/users")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("error.emailexists"));
            verify(userService, never()).createUser(any());
            verifyNoInteractions(mailService);
        }

        /**
         * Given a new user without a login,
         * when it is posted to {@code /api/users},
         * then {@code 400 Bad Request} is returned with a field error for the login, and no user is created.
         */
        @Test
        void shouldReturnBadRequestWhenLoginIsMissing() throws Exception {
            // given
            UserDTO dto = aUserDTO().withId(null).withLogin(null).build();

            // when / then
            mockMvc.perform(post("/api/users")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("error.validation"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("login"));
            verify(userService, never()).createUser(any());
            verifyNoInteractions(mailService);
        }
    }

    /**
     * Tests for {@link UserResource#updateUser(UserDTO)}.
     */
    @Nested
    class UpdateUser {

        /**
         * Given an existing user whose new login and email aren't used by anyone else,
         * when it is put to {@code /api/users},
         * then {@code 200 OK} is returned with an alert header and the updated user.
         */
        @Test
        void shouldReturnUpdatedUserWhenUserIsValid() throws Exception {
            // given
            UserDTO dto = aUserDTO().build();
            UserDTO updated = aUserDTO().withId(dto.getId()).withLogin(dto.getLogin()).withEmail(dto.getEmail()).build();
            when(userRepository.findOneByEmailIgnoreCase(dto.getEmail())).thenReturn(Optional.empty());
            when(userRepository.findOneByLogin(dto.getLogin())).thenReturn(Optional.empty());
            when(userService.updateUser(dto)).thenReturn(Optional.of(updated));

            // when
            String body = mockMvc.perform(put("/api/users")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isOk())
                .andExpect(header().string("X-" + applicationName + "-alert", "A user is updated with identifier " + dto.getLogin()))
                .andReturn().getResponse().getContentAsString();

            // then
            assertThat(objectMapper.readValue(body, UserDTO.class)).isEqualTo(updated);
        }

        /**
         * Given an existing user that keeps its own login and email,
         * when it is put to {@code /api/users},
         * then {@code 200 OK} is returned with the updated user.
         */
        @Test
        void shouldReturnUpdatedUserWhenEmailAndLoginBelongToSameUser() throws Exception {
            // given
            UserDTO dto = aUserDTO().build();
            User existing = aUser().withId(dto.getId()).withLogin(dto.getLogin()).withEmail(dto.getEmail()).build();
            when(userRepository.findOneByEmailIgnoreCase(dto.getEmail())).thenReturn(Optional.of(existing));
            when(userRepository.findOneByLogin(dto.getLogin())).thenReturn(Optional.of(existing));
            when(userService.updateUser(dto)).thenReturn(Optional.of(dto));

            // when
            String body = mockMvc.perform(put("/api/users")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

            // then
            assertThat(objectMapper.readValue(body, UserDTO.class)).isEqualTo(dto);
        }

        /**
         * Given a user whose new email belongs to another user,
         * when it is put to {@code /api/users},
         * then {@code 400 Bad Request} is returned with the {@code emailexists} key and nothing is updated.
         */
        @Test
        void shouldReturnBadRequestWhenEmailBelongsToAnotherUser() throws Exception {
            // given
            UserDTO dto = aUserDTO().build();
            when(userRepository.findOneByEmailIgnoreCase(dto.getEmail()))
                .thenReturn(Optional.of(aUser().withId(dto.getId() + 1).withEmail(dto.getEmail()).build()));

            // when / then
            mockMvc.perform(put("/api/users")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("error.emailexists"));
            verify(userService, never()).updateUser(any(UserDTO.class));
        }

        /**
         * Given a user whose new login, ignoring case, belongs to another user,
         * when it is put to {@code /api/users},
         * then {@code 400 Bad Request} is returned with the {@code userexists} key and nothing is updated.
         */
        @Test
        void shouldReturnBadRequestWhenLoginBelongsToAnotherUser() throws Exception {
            // given
            String login = randomString();
            UserDTO dto = aUserDTO().withLogin(login.toUpperCase()).build();
            when(userRepository.findOneByEmailIgnoreCase(dto.getEmail())).thenReturn(Optional.empty());
            when(userRepository.findOneByLogin(login))
                .thenReturn(Optional.of(aUser().withId(dto.getId() + 1).withLogin(login).build()));

            // when / then
            mockMvc.perform(put("/api/users")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("error.userexists"));
            verify(userService, never()).updateUser(any(UserDTO.class));
        }

        /**
         * Given a user whose id doesn't exist,
         * when it is put to {@code /api/users},
         * then {@code 404 Not Found} is returned.
         */
        @Test
        void shouldReturnNotFoundWhenUserDoesNotExist() throws Exception {
            // given
            UserDTO dto = aUserDTO().build();
            when(userRepository.findOneByEmailIgnoreCase(dto.getEmail())).thenReturn(Optional.empty());
            when(userRepository.findOneByLogin(dto.getLogin())).thenReturn(Optional.empty());
            when(userService.updateUser(dto)).thenReturn(Optional.empty());

            // when / then
            mockMvc.perform(put("/api/users")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isNotFound());
        }
    }

    /**
     * Tests for {@link UserResource#getAllUsers(Pageable)}.
     */
    @Nested
    class GetAllUsers {

        /**
         * Given a page of users,
         * when {@code /api/users} is requested with a page and size,
         * then {@code 200 OK} is returned with the users and the total count and link headers.
         */
        @Test
        void shouldReturnPageOfUsersWithPaginationHeaders() throws Exception {
            // given
            int page = randomInt(0, 5);
            int size = randomInt(1, 20);
            long total = (long) page * size + 1;
            UserDTO user = aUserDTO().build();
            when(userService.getAllManagedUsers(PageRequest.of(page, size)))
                .thenReturn(new PageImpl<>(Collections.singletonList(user), PageRequest.of(page, size), total));

            // when
            String body = mockMvc.perform(get("/api/users")
                    .param("page", String.valueOf(page))
                    .param("size", String.valueOf(size)))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Total-Count", String.valueOf(total)))
                .andExpect(header().exists("Link"))
                .andReturn().getResponse().getContentAsString();

            // then
            assertThat(objectMapper.readValue(body, UserDTO[].class)).containsExactly(user);
        }

        /**
         * Given a sort by an allowed property,
         * when {@code /api/users} is requested,
         * then the users are requested with that sort.
         */
        @Test
        void shouldPassSortWhenSortPropertyIsAllowed() throws Exception {
            // given
            int page = randomInt(0, 5);
            int size = randomInt(1, 20);
            Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "login"));
            when(userService.getAllManagedUsers(pageable)).thenReturn(new PageImpl<>(Collections.emptyList(), pageable, 0));

            // when / then
            mockMvc.perform(get("/api/users")
                    .param("page", String.valueOf(page))
                    .param("size", String.valueOf(size))
                    .param("sort", "login,desc"))
                .andExpect(status().isOk());
            verify(userService).getAllManagedUsers(pageable);
        }

        /**
         * Given a sort by a property that isn't allowed, e.g. the password,
         * when {@code /api/users} is requested,
         * then {@code 400 Bad Request} is returned and no users are requested.
         */
        @Test
        void shouldReturnBadRequestWhenSortPropertyIsNotAllowed() throws Exception {
            // given a sort by the password hash

            // when / then
            mockMvc.perform(get("/api/users").param("sort", "password,asc"))
                .andExpect(status().isBadRequest());
            verifyNoInteractions(userService);
        }
    }

    /**
     * Tests for {@link UserResource#getAuthorities()}.
     */
    @Nested
    class GetAuthorities {

        /**
         * Given stored authorities,
         * when {@code /api/users/authorities} is requested,
         * then {@code 200 OK} is returned with their names.
         */
        @Test
        void shouldReturnAuthorityNames() throws Exception {
            // given
            String authority = randomString();
            String otherAuthority = randomString();
            when(userService.getAuthorities()).thenReturn(Arrays.asList(authority, otherAuthority));

            // when
            String body = mockMvc.perform(get("/api/users/authorities"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

            // then
            assertThat(objectMapper.readValue(body, String[].class)).containsExactly(authority, otherAuthority);
        }
    }

    /**
     * Tests for {@link UserResource#getUser(String)}.
     */
    @Nested
    class GetUser {

        /**
         * Given an existing login,
         * when {@code /api/users/{login}} is requested,
         * then {@code 200 OK} is returned with the user and its authority names.
         */
        @Test
        void shouldReturnUserWhenLoginExists() throws Exception {
            // given
            Authority authority = anAuthority().withName(randomString()).build();
            User user = aUser().withAuthorities(Collections.singleton(authority)).build();
            when(userService.getUserWithAuthoritiesByLogin(user.getLogin())).thenReturn(Optional.of(user));

            // when
            String body = mockMvc.perform(get("/api/users/{login}", user.getLogin()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

            // then
            UserDTO result = objectMapper.readValue(body, UserDTO.class);
            assertThat(result.getId()).isEqualTo(user.getId());
            assertThat(result.getLogin()).isEqualTo(user.getLogin());
            assertThat(result.getEmail()).isEqualTo(user.getEmail());
            assertThat(result.getAuthorities()).containsExactly(authority.getName());
        }

        /**
         * Given an unknown login,
         * when {@code /api/users/{login}} is requested,
         * then {@code 404 Not Found} is returned.
         */
        @Test
        void shouldReturnNotFoundWhenLoginDoesNotExist() throws Exception {
            // given
            String login = randomString();
            when(userService.getUserWithAuthoritiesByLogin(login)).thenReturn(Optional.empty());

            // when / then
            mockMvc.perform(get("/api/users/{login}", login))
                .andExpect(status().isNotFound());
        }
    }

    /**
     * Tests for {@link UserResource#deleteUser(String)}.
     */
    @Nested
    class DeleteUser {

        /**
         * Given a login,
         * when {@code /api/users/{login}} is deleted,
         * then the user is deleted and {@code 204 No Content} is returned with an alert header.
         */
        @Test
        void shouldDeleteUserAndReturnNoContent() throws Exception {
            // given
            String login = randomString();

            // when / then
            mockMvc.perform(delete("/api/users/{login}", login))
                .andExpect(status().isNoContent())
                .andExpect(header().string("X-" + applicationName + "-alert", "A user is deleted with identifier " + login));
            verify(userService).deleteUser(login);
        }
    }

    /**
     * Tests for {@link UserResource#activateUser(Long)}.
     */
    @Nested
    class ActivateUser {

        /**
         * Given a user id,
         * when {@code /api/users/activate/{id}} is put,
         * then the user is activated and {@code 200 OK} is returned.
         */
        @Test
        void shouldActivateUserAndReturnOk() throws Exception {
            // given
            Long id = randomId();

            // when / then
            mockMvc.perform(put("/api/users/activate/{id}", id))
                .andExpect(status().isOk());
            verify(userService).activate(id);
        }
    }

    /**
     * Tests for {@link UserResource#deactivateUser(Long)}.
     */
    @Nested
    class DeactivateUser {

        /**
         * Given a user id,
         * when {@code /api/users/deactivate/{id}} is put,
         * then the user is deactivated and {@code 200 OK} is returned.
         */
        @Test
        void shouldDeactivateUserAndReturnOk() throws Exception {
            // given
            Long id = randomId();

            // when / then
            mockMvc.perform(put("/api/users/deactivate/{id}", id))
                .andExpect(status().isOk());
            verify(userService).deactivate(id);
        }
    }

    /**
     * Tests for {@link UserResource#resetPassword(Long)}.
     */
    @Nested
    class ResetPassword {

        /**
         * Given a user id,
         * when {@code /api/users/reset-password/{id}} is put,
         * then the user's password is reset and {@code 200 OK} is returned.
         */
        @Test
        void shouldResetPasswordAndReturnOk() throws Exception {
            // given
            Long id = randomId();

            // when / then
            mockMvc.perform(put("/api/users/reset-password/{id}", id))
                .andExpect(status().isOk());
            verify(userService).resetPassword(id);
        }
    }
}
