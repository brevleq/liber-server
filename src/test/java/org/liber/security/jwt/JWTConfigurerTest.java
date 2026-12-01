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

package org.liber.security.jwt;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.config.annotation.ObjectPostProcessor;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.DefaultSecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import javax.servlet.Filter;
import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.liber.RandomData.randomString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link JWTConfigurer}.
 */
@ExtendWith(MockitoExtension.class)
class JWTConfigurerTest {

    @Mock
    private TokenProvider tokenProvider;

    @InjectMocks
    private JWTConfigurer sut;

    private HttpSecurity http;

    /**
     * Creates a real {@link HttpSecurity} ({@code HttpSecurity} is final and can't be mocked) with a pass-through
     * object post processor and no shared objects.
     */
    @BeforeEach
    void setUpHttpSecurity() {
        ObjectPostProcessor<Object> objectPostProcessor = new ObjectPostProcessor<Object>() {
            @Override
            public <O> O postProcess(O object) {
                return object;
            }
        };
        http = new HttpSecurity(objectPostProcessor, new AuthenticationManagerBuilder(objectPostProcessor),
            Collections.emptyMap());
    }

    /**
     * Tests for {@link JWTConfigurer#configure(HttpSecurity)}.
     */
    @Nested
    class Configure {

        /**
         * Given an HTTP security configuration with a username and password filter,
         * when the JWT configurer is applied,
         * then a {@link JWTFilter} is added to the filter chain before the username and password filter.
         */
        @Test
        void shouldAddJwtFilterBeforeUsernamePasswordFilter() throws Exception {
            // given
            http.addFilter(new UsernamePasswordAuthenticationFilter());

            // when
            sut.configure(http);

            // then
            DefaultSecurityFilterChain chain = http.build();
            assertThat(chain.getFilters()).extracting(Object::getClass)
                .containsExactly(JWTFilter.class, UsernamePasswordAuthenticationFilter.class);
        }

        /**
         * Given an HTTP security configuration,
         * when the JWT configurer is applied and the added filter handles a request with a bearer token,
         * then the token is validated by the configurer's token provider.
         */
        @Test
        void shouldCreateJwtFilterWithTokenProvider() throws Exception {
            // given
            String jwt = randomString(40);
            MockHttpServletRequest request = new MockHttpServletRequest();
            request.addHeader(JWTFilter.AUTHORIZATION_HEADER, "Bearer " + jwt);
            when(tokenProvider.validateToken(jwt)).thenReturn(false);

            // when
            sut.configure(http);

            // then
            Filter jwtFilter = http.build().getFilters().get(0);
            jwtFilter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());
            verify(tokenProvider).validateToken(jwt);
        }
    }
}
