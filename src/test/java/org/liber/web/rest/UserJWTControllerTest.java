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
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.liber.security.jwt.JWTFilter;
import org.liber.security.jwt.TokenProvider;
import org.liber.service.errors.ExceptionTranslator;
import org.liber.web.rest.vm.LoginVM;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.ObjectPostProcessor;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.zalando.problem.ProblemModule;
import org.zalando.problem.violations.ConstraintViolationProblemModule;

import static org.assertj.core.api.Assertions.assertThat;
import static org.liber.RandomData.randomString;
import static org.liber.web.rest.vm.LoginVMHelper.aLoginVM;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Unit tests for {@link UserJWTController}.
 */
@ExtendWith(MockitoExtension.class)
class UserJWTControllerTest {

    @Mock
    private TokenProvider tokenProvider;
    @Mock
    private AuthenticationProvider authenticationProvider;

    private UserJWTController sut;

    private ObjectMapper objectMapper;
    private MockMvc mockMvc;

    /**
     * Creates the controller with a real {@link AuthenticationManagerBuilder} that delegates to the mocked
     * authentication provider ({@link AuthenticationManagerBuilder#getObject()} is final and can't be mocked), and
     * builds a standalone MockMvc with the project's exception translator and problem JSON. No Spring context is
     * started.
     */
    @BeforeEach
    void setUp() throws Exception {
        AuthenticationManagerBuilder authenticationManagerBuilder = new AuthenticationManagerBuilder(
            new ObjectPostProcessor<Object>() {
                @Override
                public <O> O postProcess(O object) {
                    return object;
                }
            });
        authenticationManagerBuilder.authenticationProvider(authenticationProvider);
        authenticationManagerBuilder.build();
        sut = new UserJWTController(tokenProvider, authenticationManagerBuilder);

        objectMapper = Jackson2ObjectMapperBuilder.json()
            .modules(new ProblemModule(), new ConstraintViolationProblemModule())
            .build();
        mockMvc = MockMvcBuilders.standaloneSetup(sut)
            .setControllerAdvice(new ExceptionTranslator(new MockEnvironment()))
            .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
            .build();
    }

    /**
     * Removes the authentication stored by a test, so it doesn't leak into other tests.
     */
    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    /**
     * Tests for {@link UserJWTController#authorize(LoginVM)}.
     */
    @Nested
    class Authorize {

        /**
         * Given valid credentials,
         * when they are posted to {@code /api/authenticate},
         * then {@code 200 OK} is returned with the token in the {@code id_token} field and in the {@code Authorization} header as a bearer token.
         */
        @Test
        void shouldReturnTokenInBodyAndHeaderWhenCredentialsAreValid() throws Exception {
            // given
            LoginVM loginVM = aLoginVM().withRememberMe(false).build();
            Authentication authentication = new UsernamePasswordAuthenticationToken(loginVM.getUsername(), null,
                AuthorityUtils.createAuthorityList("ROLE_USER"));
            String jwt = randomString();
            when(authenticationProvider.supports(UsernamePasswordAuthenticationToken.class)).thenReturn(true);
            when(authenticationProvider.authenticate(argThat(token -> loginVM.getUsername().equals(token.getPrincipal())
                && loginVM.getPassword().equals(token.getCredentials())))).thenReturn(authentication);
            when(tokenProvider.createToken(authentication, false)).thenReturn(jwt);

            // when / then
            mockMvc.perform(post("/api/authenticate")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsBytes(loginVM)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id_token").value(jwt))
                .andExpect(header().string(JWTFilter.AUTHORIZATION_HEADER, "Bearer " + jwt));
        }

        /**
         * Given valid credentials,
         * when they are posted to {@code /api/authenticate},
         * then the authenticated user is stored in the security context.
         */
        @Test
        void shouldStoreAuthenticationInSecurityContextWhenCredentialsAreValid() throws Exception {
            // given
            LoginVM loginVM = aLoginVM().withRememberMe(false).build();
            Authentication authentication = new UsernamePasswordAuthenticationToken(loginVM.getUsername(), null,
                AuthorityUtils.createAuthorityList("ROLE_USER"));
            String jwt = randomString();
            when(authenticationProvider.supports(UsernamePasswordAuthenticationToken.class)).thenReturn(true);
            when(authenticationProvider.authenticate(argThat(token -> loginVM.getUsername().equals(token.getPrincipal())
                && loginVM.getPassword().equals(token.getCredentials())))).thenReturn(authentication);
            when(tokenProvider.createToken(authentication, false)).thenReturn(jwt);

            // when
            mockMvc.perform(post("/api/authenticate")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsBytes(loginVM)))
                .andExpect(status().isOk());

            // then
            assertThat(SecurityContextHolder.getContext().getAuthentication()).isSameAs(authentication);
        }

        /**
         * Given valid credentials with remember me,
         * when they are posted to {@code /api/authenticate},
         * then a long-lived (remember me) token is created.
         */
        @Test
        void shouldCreateRememberMeTokenWhenRememberMeIsTrue() throws Exception {
            // given
            LoginVM loginVM = aLoginVM().withRememberMe(true).build();
            Authentication authentication = new UsernamePasswordAuthenticationToken(loginVM.getUsername(), null,
                AuthorityUtils.createAuthorityList("ROLE_USER"));
            String jwt = randomString();
            when(authenticationProvider.supports(UsernamePasswordAuthenticationToken.class)).thenReturn(true);
            when(authenticationProvider.authenticate(argThat(token -> loginVM.getUsername().equals(token.getPrincipal())
                && loginVM.getPassword().equals(token.getCredentials())))).thenReturn(authentication);
            when(tokenProvider.createToken(authentication, true)).thenReturn(jwt);

            // when / then
            mockMvc.perform(post("/api/authenticate")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsBytes(loginVM)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id_token").value(jwt));
        }

        /**
         * Given valid credentials with remember me false or missing,
         * when they are posted to {@code /api/authenticate},
         * then a short-lived token is created.
         */
        @ParameterizedTest
        @NullSource
        @ValueSource(booleans = false)
        void shouldCreateShortTokenWhenRememberMeIsFalseOrMissing(Boolean rememberMe) throws Exception {
            // given
            LoginVM loginVM = aLoginVM().withRememberMe(rememberMe).build();
            Authentication authentication = new UsernamePasswordAuthenticationToken(loginVM.getUsername(), null,
                AuthorityUtils.createAuthorityList("ROLE_USER"));
            String jwt = randomString();
            when(authenticationProvider.supports(UsernamePasswordAuthenticationToken.class)).thenReturn(true);
            when(authenticationProvider.authenticate(argThat(token -> loginVM.getUsername().equals(token.getPrincipal())
                && loginVM.getPassword().equals(token.getCredentials())))).thenReturn(authentication);
            when(tokenProvider.createToken(authentication, false)).thenReturn(jwt);

            // when / then
            mockMvc.perform(post("/api/authenticate")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsBytes(loginVM)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id_token").value(jwt));
        }

        /**
         * Given wrong credentials,
         * when they are posted to {@code /api/authenticate},
         * then {@code 401 Unauthorized} is returned without a token and nothing is stored in the security context.
         */
        @Test
        void shouldReturnUnauthorizedWhenCredentialsAreWrong() throws Exception {
            // given
            LoginVM loginVM = aLoginVM().build();
            when(authenticationProvider.supports(UsernamePasswordAuthenticationToken.class)).thenReturn(true);
            when(authenticationProvider.authenticate(argThat(token -> loginVM.getUsername().equals(token.getPrincipal()))))
                .thenThrow(new BadCredentialsException(randomString()));

            // when
            mockMvc.perform(post("/api/authenticate")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsBytes(loginVM)))
                .andExpect(status().isUnauthorized())
                .andExpect(header().doesNotExist(JWTFilter.AUTHORIZATION_HEADER))
                .andExpect(jsonPath("$.id_token").doesNotExist());

            // then
            assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
            verifyNoInteractions(tokenProvider);
        }

        /**
         * Given credentials without username,
         * when they are posted to {@code /api/authenticate},
         * then {@code 400 Bad Request} is returned with a field error for the username and no authentication is attempted.
         */
        @Test
        void shouldReturnBadRequestWhenUsernameIsMissing() throws Exception {
            // given
            LoginVM loginVM = aLoginVM().withUsername(null).build();

            // when
            mockMvc.perform(post("/api/authenticate")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsBytes(loginVM)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("username"));

            // then
            verifyNoInteractions(authenticationProvider, tokenProvider);
        }
    }
}
