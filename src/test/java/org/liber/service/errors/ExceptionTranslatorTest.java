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

package org.liber.service.errors;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.github.jhipster.config.JHipsterConstants;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.context.request.NativeWebRequest;
import org.zalando.problem.ProblemModule;
import org.zalando.problem.StatusType;
import org.zalando.problem.violations.ConstraintViolationProblemModule;

import java.net.URI;

import static org.liber.RandomData.randomString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Unit tests for {@link ExceptionTranslator}, through a standalone MockMvc on {@link ExceptionTranslatorTestController}.
 */
class ExceptionTranslatorTest {

    private static final String BASE_URL = "/api/exception-translator-test";

    private String applicationName;
    private MockMvc mockMvc;
    private MockMvc productionMockMvc;

    /**
     * Builds two standalone MockMvc instances on the test controller, both with the translator as controller advice
     * and a random application name: one without active profiles and one with the {@code prod} profile.
     * No Spring context is started.
     */
    @BeforeEach
    void setUpMockMvc() {
        applicationName = randomString();
        ObjectMapper objectMapper = Jackson2ObjectMapperBuilder.json()
            .modules(new JavaTimeModule(), new ProblemModule(), new ConstraintViolationProblemModule())
            .build();

        ExceptionTranslator translator = new ExceptionTranslator(new MockEnvironment());
        ReflectionTestUtils.setField(translator, "applicationName", applicationName);
        mockMvc = MockMvcBuilders.standaloneSetup(new ExceptionTranslatorTestController())
            .setControllerAdvice(translator)
            .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
            .build();

        MockEnvironment productionEnvironment = new MockEnvironment();
        productionEnvironment.setActiveProfiles(JHipsterConstants.SPRING_PROFILE_PRODUCTION);
        ExceptionTranslator productionTranslator = new ExceptionTranslator(productionEnvironment);
        ReflectionTestUtils.setField(productionTranslator, "applicationName", applicationName);
        productionMockMvc = MockMvcBuilders.standaloneSetup(new ExceptionTranslatorTestController())
            .setControllerAdvice(productionTranslator)
            .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
            .build();
    }

    /**
     * Tests for {@link ExceptionTranslator#process(ResponseEntity, NativeWebRequest)}.
     */
    @Nested
    class Process {

        /**
         * Given an endpoint that throws an unexpected runtime exception,
         * when it is called,
         * then the response is {@code 500 Internal Server Error} with message {@code error.http.500}, the request path
         * and the default problem type.
         */
        @Test
        void shouldAddHttpStatusMessageAndPathWhenProblemHasNoMessage() throws Exception {
            // when / then
            mockMvc.perform(get(BASE_URL + "/internal-server-error"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.message").value("error.http.500"))
                .andExpect(jsonPath("$.title").value("Internal Server Error"))
                .andExpect(jsonPath("$.path").value(BASE_URL + "/internal-server-error"))
                .andExpect(jsonPath("$.type").value(ErrorConstants.DEFAULT_TYPE.toString()));
        }

        /**
         * Given an endpoint that throws {@link org.springframework.security.access.AccessDeniedException},
         * when it is called,
         * then the response is {@code 403 Forbidden} with message {@code error.http.403}.
         */
        @Test
        void shouldReturnForbiddenWithHttpStatusMessageWhenAccessIsDenied() throws Exception {
            // when / then
            mockMvc.perform(get(BASE_URL + "/access-denied"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("error.http.403"))
                .andExpect(jsonPath("$.detail").value("test access denied!"));
        }

        /**
         * Given an endpoint that throws {@link org.springframework.security.authentication.BadCredentialsException},
         * when it is called,
         * then the response is {@code 401 Unauthorized} with message {@code error.http.401}.
         */
        @Test
        void shouldReturnUnauthorizedWithHttpStatusMessageWhenCredentialsAreBad() throws Exception {
            // when / then
            mockMvc.perform(get(BASE_URL + "/unauthorized"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("error.http.401"))
                .andExpect(jsonPath("$.detail").value("test authentication failed!"));
        }

        /**
         * Given an endpoint with a required request parameter,
         * when it is called without the parameter,
         * then the response is {@code 400 Bad Request} with message {@code error.http.400}.
         */
        @Test
        void shouldReturnBadRequestWhenRequiredParameterIsMissing() throws Exception {
            // when / then
            mockMvc.perform(get(BASE_URL + "/missing-servlet-request-parameter"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("error.http.400"));
        }

        /**
         * Given an endpoint with a required request part,
         * when it is called without the part,
         * then the response is {@code 400 Bad Request} with message {@code error.http.400}.
         */
        @Test
        void shouldReturnBadRequestWhenRequiredPartIsMissing() throws Exception {
            // when / then
            mockMvc.perform(get(BASE_URL + "/missing-servlet-request-part"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("error.http.400"));
        }

        /**
         * Given a {@code GET} endpoint,
         * when it is called with {@code POST},
         * then the response is {@code 405 Method Not Allowed} with message {@code error.http.405}.
         */
        @Test
        void shouldReturnMethodNotAllowedWhenHttpMethodIsNotSupported() throws Exception {
            // when / then
            mockMvc.perform(post(BASE_URL + "/access-denied"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.message").value("error.http.405"))
                .andExpect(jsonPath("$.detail").value("Request method 'POST' not supported"));
        }

        /**
         * Given an endpoint that throws an exception annotated with {@code @ResponseStatus(BAD_REQUEST, reason)},
         * when it is called,
         * then the response is {@code 400 Bad Request} with the reason as title and message {@code error.http.400}.
         */
        @Test
        void shouldUseResponseStatusAndReasonWhenExceptionHasResponseStatus() throws Exception {
            // when / then
            mockMvc.perform(get(BASE_URL + "/response-status"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("error.http.400"))
                .andExpect(jsonPath("$.title").value("test response status"));
        }

        /**
         * Given an endpoint that throws a {@link javax.validation.ConstraintViolationException},
         * when it is called,
         * then the response is {@code 400 Bad Request} with message {@code error.validation}, the path and the violations.
         */
        @Test
        void shouldReturnViolationsWhenConstraintViolationExceptionIsThrown() throws Exception {
            // when / then
            mockMvc.perform(get(BASE_URL + "/constraint-violation"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(ErrorConstants.ERR_VALIDATION))
                .andExpect(jsonPath("$.path").value(BASE_URL + "/constraint-violation"))
                .andExpect(jsonPath("$.violations").isArray());
        }

        /**
         * Given an endpoint that throws a {@link NotFoundAlertException},
         * when it is called,
         * then the response is {@code 404 Not Found} with the alert's message key ({@code error.<errorKey>}) and
         * entity name as {@code params}, untouched by the post-processing.
         */
        @Test
        void shouldKeepAlertParametersWhenProblemIsAnAlertException() throws Exception {
            // given
            String entityName = randomString();
            String errorKey = randomString();

            // when / then
            mockMvc.perform(get(BASE_URL + "/not-found-alert").param("entityName", entityName).param("errorKey", errorKey))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("error." + errorKey))
                .andExpect(jsonPath("$.params").value(entityName))
                .andExpect(jsonPath("$.path").doesNotExist());
        }
    }

    /**
     * Tests for {@link ExceptionTranslator#handleMethodArgumentNotValid(MethodArgumentNotValidException, NativeWebRequest)}.
     */
    @Nested
    class HandleMethodArgumentNotValid {

        /**
         * Given a request body that breaks a {@code @NotNull} rule,
         * when it is posted,
         * then the response is {@code 400 Bad Request} with message {@code error.validation}, the constraint
         * violation type and a field error with the object name without its {@code DTO} suffix, the field and the
         * constraint code.
         */
        @Test
        void shouldReturnFieldErrorsWithoutDtoSuffixWhenBodyIsInvalid() throws Exception {
            // when / then
            mockMvc.perform(post(BASE_URL + "/method-argument").content("{}").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(ErrorConstants.ERR_VALIDATION))
                .andExpect(jsonPath("$.type").value(ErrorConstants.CONSTRAINT_VIOLATION_TYPE.toString()))
                .andExpect(jsonPath("$.fieldErrors[0].objectName").value("test"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("test"))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("NotNull"));
        }
    }

    /**
     * Tests for {@link ExceptionTranslator#handleEmailAlreadyUsedException(org.liber.service.EmailAlreadyUsedException, NativeWebRequest)}.
     */
    @Nested
    class HandleEmailAlreadyUsedException {

        /**
         * Given an endpoint that throws the service's email-already-used exception,
         * when it is called,
         * then the response is {@code 400 Bad Request} with message {@code error.emailexists} and the failure
         * alert headers.
         */
        @Test
        void shouldReturnBadRequestWithEmailExistsKeyAndAlertHeaders() throws Exception {
            // when / then
            mockMvc.perform(get(BASE_URL + "/email-already-used"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("error.emailexists"))
                .andExpect(jsonPath("$.type").value(ErrorConstants.EMAIL_ALREADY_USED_TYPE.toString()))
                .andExpect(header().string("X-" + applicationName + "-error", "Email is already in use!"))
                .andExpect(header().string("X-" + applicationName + "-params", "userManagement"));
        }
    }

    /**
     * Tests for {@link ExceptionTranslator#handleUsernameAlreadyUsedException(org.liber.service.UsernameAlreadyUsedException, NativeWebRequest)}.
     */
    @Nested
    class HandleUsernameAlreadyUsedException {

        /**
         * Given an endpoint that throws the service's username-already-used exception,
         * when it is called,
         * then the response is {@code 400 Bad Request} with message {@code error.userexists} and the failure
         * alert headers.
         */
        @Test
        void shouldReturnBadRequestWithUserExistsKeyAndAlertHeaders() throws Exception {
            // when / then
            mockMvc.perform(get(BASE_URL + "/username-already-used"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("error.userexists"))
                .andExpect(jsonPath("$.type").value(ErrorConstants.LOGIN_ALREADY_USED_TYPE.toString()))
                .andExpect(header().string("X-" + applicationName + "-error", "Login name already used!"))
                .andExpect(header().string("X-" + applicationName + "-params", "userManagement"));
        }
    }

    /**
     * Tests for {@link ExceptionTranslator#handleInvalidPasswordException(org.liber.service.InvalidPasswordException, NativeWebRequest)}.
     */
    @Nested
    class HandleInvalidPasswordException {

        /**
         * Given an endpoint that throws the service's invalid-password exception,
         * when it is called,
         * then the response is {@code 400 Bad Request} with the invalid-password problem type and title
         * {@code Incorrect password}.
         */
        @Test
        void shouldReturnBadRequestWithInvalidPasswordType() throws Exception {
            // when / then
            mockMvc.perform(get(BASE_URL + "/invalid-password"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value(ErrorConstants.INVALID_PASSWORD_TYPE.toString()))
                .andExpect(jsonPath("$.title").value("Incorrect password"));
        }
    }

    /**
     * Tests for {@link ExceptionTranslator#handleBadRequestAlertException(BadRequestAlertException, NativeWebRequest)}.
     */
    @Nested
    class HandleBadRequestAlertException {

        /**
         * Given an endpoint that throws a {@link BadRequestAlertException},
         * when it is called,
         * then the response is {@code 400 Bad Request} with message {@code error.<errorKey>}, the entity name as
         * {@code params} and the failure alert headers.
         */
        @Test
        void shouldReturnBadRequestWithErrorKeyAndAlertHeaders() throws Exception {
            // given
            String entityName = randomString();
            String errorKey = randomString();

            // when / then
            mockMvc.perform(get(BASE_URL + "/bad-request-alert").param("entityName", entityName).param("errorKey", errorKey))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("error." + errorKey))
                .andExpect(jsonPath("$.params").value(entityName))
                .andExpect(header().string("X-" + applicationName + "-error", "test bad request alert"))
                .andExpect(header().string("X-" + applicationName + "-params", entityName));
        }
    }

    /**
     * Tests for {@link ExceptionTranslator#handleConcurrencyFailure(ConcurrencyFailureException, NativeWebRequest)}.
     */
    @Nested
    class HandleConcurrencyFailure {

        /**
         * Given an endpoint that throws a {@link ConcurrencyFailureException},
         * when it is called,
         * then the response is {@code 409 Conflict} with message {@code error.concurrencyFailure}.
         */
        @Test
        void shouldReturnConflictWithConcurrencyFailureMessage() throws Exception {
            // when / then
            mockMvc.perform(get(BASE_URL + "/concurrency-failure"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(ErrorConstants.ERR_CONCURRENCY_FAILURE));
        }
    }

    /**
     * Tests for {@link ExceptionTranslator#prepare(Throwable, StatusType, URI)}.
     */
    @Nested
    class Prepare {

        /**
         * Given the application is not running with the {@code prod} profile and an exception whose message
         * mentions a Java package,
         * when it is translated,
         * then the detail is the exception's message.
         */
        @Test
        void shouldUseExceptionMessageAsDetailWhenProfileIsNotProduction() throws Exception {
            // given
            String message = "failure in org." + randomString();

            // when / then
            mockMvc.perform(get(BASE_URL + "/runtime-with-message").param("message", message))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.detail").value(message));
        }

        /**
         * Given the {@code prod} profile and a request body that isn't valid JSON,
         * when it is translated,
         * then the detail is {@code Unable to convert http message}.
         */
        @Test
        void shouldHideConversionErrorDetailWhenProfileIsProduction() throws Exception {
            // when / then
            productionMockMvc.perform(post(BASE_URL + "/method-argument")
                    .content("{" + randomString())
                    .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Unable to convert http message"));
        }

        /**
         * Given the {@code prod} profile and an endpoint that throws a {@link org.springframework.dao.DataAccessException},
         * when it is translated,
         * then the detail is {@code Failure during data access}.
         */
        @Test
        void shouldHideDataAccessErrorDetailWhenProfileIsProduction() throws Exception {
            // when / then
            productionMockMvc.perform(get(BASE_URL + "/data-access"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.detail").value("Failure during data access"));
        }

        /**
         * Given the {@code prod} profile and an exception whose message mentions a Java package,
         * when it is translated,
         * then the detail is {@code Unexpected runtime exception}.
         */
        @Test
        void shouldHideMessageWithPackageNameWhenProfileIsProduction() throws Exception {
            // given
            String message = "failure in org." + randomString();

            // when / then
            productionMockMvc.perform(get(BASE_URL + "/runtime-with-message").param("message", message))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.detail").value("Unexpected runtime exception"));
        }

        /**
         * Given the {@code prod} profile and an exception whose message mentions no Java package,
         * when it is translated,
         * then the detail is the exception's message.
         */
        @Test
        void shouldKeepMessageWithoutPackageNameWhenProfileIsProduction() throws Exception {
            // given
            String message = "failure " + randomString();

            // when / then
            productionMockMvc.perform(get(BASE_URL + "/runtime-with-message").param("message", message))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.detail").value(message));
        }
    }
}
