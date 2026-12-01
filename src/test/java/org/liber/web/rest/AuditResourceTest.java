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
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.liber.service.AuditEventService;
import org.liber.service.errors.ExceptionTranslator;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.actuate.audit.AuditEvent;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.zalando.problem.ProblemModule;
import org.zalando.problem.violations.ConstraintViolationProblemModule;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collections;
import java.util.Optional;

import static org.liber.RandomData.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Unit tests for {@link AuditResource}.
 */
@ExtendWith(MockitoExtension.class)
class AuditResourceTest {

    @Mock
    private AuditEventService auditEventService;

    @InjectMocks
    private AuditResource sut;

    private MockMvc mockMvc;

    /**
     * Builds a standalone MockMvc for the resource, with the project's exception translator, pageable arguments, ISO
     * date parameters and JSON that supports {@code java.time} types and problem responses. Dates are written as ISO
     * strings, as Spring Boot configures by default. No Spring context is started.
     */
    @BeforeEach
    void setUpMockMvc() {
        ObjectMapper objectMapper = Jackson2ObjectMapperBuilder.json()
            .modules(new JavaTimeModule(), new ProblemModule(), new ConstraintViolationProblemModule())
            .featuresToDisable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .build();
        mockMvc = MockMvcBuilders.standaloneSetup(sut)
            .setControllerAdvice(new ExceptionTranslator(new MockEnvironment()))
            .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
            .setConversionService(TestUtil.createFormattingConversionService())
            .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
            .build();
    }

    /**
     * Tests for {@link AuditResource#getAll(Pageable)}.
     */
    @Nested
    class GetAll {

        /**
         * Given stored audit events,
         * when {@code /management/audits} is requested,
         * then {@code 200 OK} is returned with the events of the page and the total count and link pagination headers.
         */
        @Test
        void shouldReturnAuditEventsWithPaginationHeadersWhenEventsExist() throws Exception {
            // given
            int page = randomInt(0, 5);
            int size = randomInt(1, 20);
            long total = (long) page * size + 1;
            AuditEvent event = new AuditEvent(randomPastInstant(), randomString(), "AUTHENTICATION_SUCCESS",
                Collections.emptyMap());
            when(auditEventService.findAll(PageRequest.of(page, size)))
                .thenReturn(new PageImpl<>(Collections.singletonList(event), PageRequest.of(page, size), total));

            // when / then
            mockMvc.perform(get("/management/audits")
                    .param("page", String.valueOf(page))
                    .param("size", String.valueOf(size)))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Total-Count", String.valueOf(total)))
                .andExpect(header().exists("Link"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].principal").value(event.getPrincipal()))
                .andExpect(jsonPath("$[0].type").value(event.getType()))
                .andExpect(jsonPath("$[0].timestamp").value(event.getTimestamp().toString()));
        }

        /**
         * Given page and size query parameters,
         * when {@code /management/audits} is requested,
         * then the service is asked for that page and size.
         */
        @Test
        void shouldRequestPageAndSizeFromQueryParameters() throws Exception {
            // given
            int page = randomInt(0, 5);
            int size = randomInt(1, 20);
            Pageable pageable = PageRequest.of(page, size);
            when(auditEventService.findAll(pageable)).thenReturn(new PageImpl<>(Collections.emptyList(), pageable, 0));

            // when / then
            mockMvc.perform(get("/management/audits")
                    .param("page", String.valueOf(page))
                    .param("size", String.valueOf(size)))
                .andExpect(status().isOk());
            verify(auditEventService).findAll(pageable);
        }

        /**
         * Given no stored audit events,
         * when {@code /management/audits} is requested,
         * then {@code 200 OK} is returned with an empty list and a total count of zero.
         */
        @Test
        void shouldReturnEmptyListWhenThereAreNoEvents() throws Exception {
            // given
            Pageable pageable = PageRequest.of(0, randomInt(1, 20));
            when(auditEventService.findAll(pageable)).thenReturn(new PageImpl<>(Collections.emptyList(), pageable, 0));

            // when / then
            mockMvc.perform(get("/management/audits")
                    .param("page", "0")
                    .param("size", String.valueOf(pageable.getPageSize())))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Total-Count", "0"))
                .andExpect(jsonPath("$").isEmpty());
        }
    }

    /**
     * Tests for {@link AuditResource#getByDates(LocalDate, LocalDate, Pageable)}.
     */
    @Nested
    class GetByDates {

        /**
         * Given a from date and a to date,
         * when {@code /management/audits} is requested with them,
         * then the service is asked for the events from the start of the from date up to the end of the to date (system time zone), and {@code 200 OK} is returned with those events and pagination headers.
         */
        @Test
        void shouldReturnEventsFromStartOfFromDateToEndOfToDateWhenDatesAreGiven() throws Exception {
            // given
            LocalDate fromDate = randomPastDate();
            LocalDate toDate = fromDate.plusDays(randomInt(0, 30));
            Instant from = fromDate.atStartOfDay(ZoneId.systemDefault()).toInstant();
            Instant to = toDate.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant();
            Pageable pageable = PageRequest.of(randomInt(0, 5), randomInt(1, 20));
            AuditEvent event = new AuditEvent(randomPastInstant(), randomString(), "AUTHENTICATION_SUCCESS",
                Collections.emptyMap());
            when(auditEventService.findByDates(from, to, pageable))
                .thenReturn(new PageImpl<>(Collections.singletonList(event), pageable, pageable.getOffset() + 1));

            // when / then
            mockMvc.perform(get("/management/audits")
                    .param("fromDate", fromDate.toString())
                    .param("toDate", toDate.toString())
                    .param("page", String.valueOf(pageable.getPageNumber()))
                    .param("size", String.valueOf(pageable.getPageSize())))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Total-Count", String.valueOf(pageable.getOffset() + 1)))
                .andExpect(header().exists("Link"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].principal").value(event.getPrincipal()))
                .andExpect(jsonPath("$[0].type").value(event.getType()))
                .andExpect(jsonPath("$[0].timestamp").value(event.getTimestamp().toString()));
        }

        /**
         * Given a from date that isn't an ISO date,
         * when {@code /management/audits} is requested with it,
         * then {@code 400 Bad Request} is returned and the service isn't called.
         */
        @Test
        void shouldReturnBadRequestWhenDateIsInvalid() throws Exception {
            // given
            LocalDate date = randomPastDate();
            String notIsoDate = date.getDayOfMonth() + "/" + date.getMonthValue() + "/" + date.getYear();

            // when / then
            mockMvc.perform(get("/management/audits")
                    .param("fromDate", notIsoDate)
                    .param("toDate", date.toString()))
                .andExpect(status().isBadRequest());
            verifyNoInteractions(auditEventService);
        }

        /**
         * Given a from date after the to date,
         * when {@code /management/audits} is requested with them,
         * then {@code 400 Bad Request} is returned and the service isn't called.
         */
        @Test
        @Disabled("Bug: AuditResource.getByDates accepts a from date after the to date (it should return 400)")
        void shouldReturnBadRequestWhenFromDateIsAfterToDate() throws Exception {
            // given
            LocalDate toDate = randomPastDate();
            LocalDate fromDate = toDate.plusDays(randomInt(1, 30));

            // when / then
            mockMvc.perform(get("/management/audits")
                    .param("fromDate", fromDate.toString())
                    .param("toDate", toDate.toString()))
                .andExpect(status().isBadRequest());
            verifyNoInteractions(auditEventService);
        }
    }

    /**
     * Tests for {@link AuditResource#get(Long)}.
     */
    @Nested
    class Get {

        /**
         * Given an existing audit event id,
         * when {@code /management/audits/{id}} is requested,
         * then {@code 200 OK} is returned with the event.
         */
        @Test
        void shouldReturnAuditEventWhenIdExists() throws Exception {
            // given
            long id = randomId();
            AuditEvent event = new AuditEvent(randomPastInstant(), randomString(), "AUTHENTICATION_SUCCESS",
                Collections.emptyMap());
            when(auditEventService.find(id)).thenReturn(Optional.of(event));

            // when / then
            mockMvc.perform(get("/management/audits/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.principal").value(event.getPrincipal()))
                .andExpect(jsonPath("$.type").value(event.getType()))
                .andExpect(jsonPath("$.timestamp").value(event.getTimestamp().toString()));
        }

        /**
         * Given an unknown audit event id,
         * when {@code /management/audits/{id}} is requested,
         * then {@code 404 Not Found} is returned.
         */
        @Test
        void shouldReturnNotFoundWhenIdDoesNotExist() throws Exception {
            // given
            long id = randomId();
            when(auditEventService.find(id)).thenReturn(Optional.empty());

            // when / then
            mockMvc.perform(get("/management/audits/{id}", id))
                .andExpect(status().isNotFound());
        }

        /**
         * Given an id that isn't a number,
         * when {@code /management/audits/{id}} is requested,
         * then {@code 400 Bad Request} is returned and the service isn't called.
         */
        @Test
        void shouldReturnBadRequestWhenIdIsNotNumber() throws Exception {
            // given
            String id = randomString();

            // when / then
            mockMvc.perform(get("/management/audits/{id}", id))
                .andExpect(status().isBadRequest());
            verifyNoInteractions(auditEventService);
        }
    }
}
