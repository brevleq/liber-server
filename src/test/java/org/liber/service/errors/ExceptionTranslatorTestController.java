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

import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.*;

import javax.validation.ConstraintViolationException;
import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.util.Collections;

@RestController
@RequestMapping("/api/exception-translator-test")
public class ExceptionTranslatorTestController {

    @GetMapping("/concurrency-failure")
    public void concurrencyFailure() {
        throw new ConcurrencyFailureException("test concurrency failure");
    }

    @PostMapping("/method-argument")
    public void methodArgument(@Valid @RequestBody TestDTO testDTO) {
    }

    @GetMapping("/email-already-used")
    public void emailAlreadyUsed() {
        throw new org.liber.service.EmailAlreadyUsedException();
    }

    @GetMapping("/username-already-used")
    public void usernameAlreadyUsed() {
        throw new org.liber.service.UsernameAlreadyUsedException();
    }

    @GetMapping("/invalid-password")
    public void invalidPassword() {
        throw new org.liber.service.InvalidPasswordException();
    }

    @GetMapping("/bad-request-alert")
    public void badRequestAlert(@RequestParam String entityName, @RequestParam String errorKey) {
        throw new BadRequestAlertException("test bad request alert", entityName, errorKey);
    }

    @GetMapping("/not-found-alert")
    public void notFoundAlert(@RequestParam String entityName, @RequestParam String errorKey) {
        throw new NotFoundAlertException("test not found alert", entityName, errorKey);
    }

    @GetMapping("/constraint-violation")
    public void constraintViolation() {
        throw new ConstraintViolationException("test constraint violation", Collections.emptySet());
    }

    @GetMapping("/data-access")
    public void dataAccess() {
        throw new DataAccessResourceFailureException("test data access failure");
    }

    @GetMapping("/runtime-with-message")
    public void runtimeWithMessage(@RequestParam String message) {
        throw new RuntimeException(message);
    }

    @GetMapping("/missing-servlet-request-part")
    public void missingServletRequestPartException(@RequestPart String part) {
    }

    @GetMapping("/missing-servlet-request-parameter")
    public void missingServletRequestParameterException(@RequestParam String param) {
    }

    @GetMapping("/access-denied")
    public void accessdenied() {
        throw new AccessDeniedException("test access denied!");
    }

    @GetMapping("/unauthorized")
    public void unauthorized() {
        throw new BadCredentialsException("test authentication failed!");
    }

    @GetMapping("/response-status")
    public void exceptionWithResponseStatus() {
        throw new TestResponseStatusException();
    }

    @GetMapping("/internal-server-error")
    public void internalServerError() {
        throw new RuntimeException();
    }

    public static class TestDTO {

        @NotNull
        private String test;

        public String getTest() {
            return test;
        }

        public void setTest(String test) {
            this.test = test;
        }
    }

    @ResponseStatus(value = HttpStatus.BAD_REQUEST, reason = "test response status")
    @SuppressWarnings("serial")
    public static class TestResponseStatusException extends RuntimeException {
    }

}
