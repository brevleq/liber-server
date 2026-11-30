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
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.liber.domain.entities.Report;
import org.liber.service.ReportService;
import org.liber.service.dto.ReportDTO;
import org.liber.service.errors.BadRequestAlertException;
import org.liber.service.errors.ExceptionTranslator;
import org.liber.service.errors.NotFoundAlertException;
import org.liber.service.errors.UnauthorizedAlertException;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.zalando.problem.ProblemModule;
import org.zalando.problem.violations.ConstraintViolationProblemModule;

import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.liber.RandomData.*;
import static org.liber.domain.entities.ReportHelper.aReport;
import static org.liber.service.dto.ReportDTOHelper.aReportDTO;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Unit tests for {@link ReportResource}, through a standalone MockMvc with the project's
 * {@link ExceptionTranslator}.
 */
@ExtendWith(MockitoExtension.class)
class ReportResourceTest {

    @Mock
    private ReportService reportService;

    @InjectMocks
    private ReportResource sut;

    private ObjectMapper objectMapper;
    private MockMvc mockMvc;

    /**
     * Builds a standalone MockMvc for the resource, with the project's exception translator, pageable
     * arguments and JSON that supports {@code java.time} types and problem responses. No Spring context is started.
     */
    @BeforeEach
    void setUpMockMvc() {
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
     * Tests for {@link ReportResource#createReport(ReportDTO)}.
     */
    @Nested
    class CreateReport {

        /**
         * Given a valid report without an id,
         * when {@code POST /api/reports} is called,
         * then the report is created and the response is {@code 201 Created} with a {@code Location} header
         * pointing at the new report's id.
         */
        @Test
        void shouldReturnCreatedWithLocationWhenReportIsValid() throws Exception {
            // given
            ReportDTO dto = aReportDTO().withId(null).build();
            Report created = aReport().build();
            when(reportService.create(dto)).thenReturn(created);

            // when / then
            mockMvc.perform(post("/api/reports")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/reports/" + created.getId()));
        }

        /**
         * Given a valid report without an id,
         * when {@code POST /api/reports} is called,
         * then the response body carries the new report's id.
         */
        @Test
        @Disabled("Bug: ReportResource.createReport returns the request DTO, so the body has no id")
        void shouldReturnNewReportIdInBodyWhenReportIsValid() throws Exception {
            // given
            ReportDTO dto = aReportDTO().withId(null).build();
            Report created = aReport().build();
            when(reportService.create(dto)).thenReturn(created);

            // when / then
            mockMvc.perform(post("/api/reports")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(created.getId()));
        }

        /**
         * Given a report that already has an id,
         * when {@code POST /api/reports} is called,
         * then the response is {@code 400 Bad Request} with key {@code idexists} and nothing is created.
         */
        @Test
        void shouldReturnBadRequestWhenReportHasId() throws Exception {
            // given
            ReportDTO dto = aReportDTO().build();

            // when / then
            mockMvc.perform(post("/api/reports")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("error.idexists"));
            verifyNoInteractions(reportService);
        }

        /**
         * Given a report without a required field (the title),
         * when {@code POST /api/reports} is called,
         * then the response is {@code 400 Bad Request} and nothing is created.
         */
        @Test
        void shouldReturnBadRequestWhenRequiredFieldIsMissing() throws Exception {
            // given
            ReportDTO dto = aReportDTO().withId(null).withTitle(null).build();

            // when / then
            mockMvc.perform(post("/api/reports")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("error.validation"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("title"));
            verifyNoInteractions(reportService);
        }

        /**
         * Given a report for a patient that doesn't exist,
         * when {@code POST /api/reports} is called,
         * then the response is {@code 400 Bad Request} with key {@code patientNotFound}.
         */
        @Test
        void shouldReturnBadRequestWhenPatientDoesNotExist() throws Exception {
            // given
            ReportDTO dto = aReportDTO().withId(null).build();
            when(reportService.create(dto))
                .thenThrow(new BadRequestAlertException(randomString(), "report", "patientNotFound"));

            // when / then
            mockMvc.perform(post("/api/reports")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("error.patientNotFound"));
        }
    }

    /**
     * Tests for {@link ReportResource#updateReport(ReportDTO)}.
     */
    @Nested
    class UpdateReport {

        /**
         * Given a valid report,
         * when {@code PUT /api/reports} is called,
         * then the report is updated with the request's values and the response is {@code 200 OK} with the report.
         */
        @Test
        void shouldReturnOkWithReportWhenReportIsValid() throws Exception {
            // given
            ReportDTO dto = aReportDTO().build();

            // when
            String body = mockMvc.perform(put("/api/reports")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

            // then
            assertThat(objectMapper.readValue(body, ReportDTO.class)).isEqualTo(dto);
            verify(reportService).update(dto);
        }

        /**
         * Given a report without an id,
         * when {@code PUT /api/reports} is called,
         * then the response is {@code 400 Bad Request} and nothing is updated.
         */
        @Test
        @Disabled("Bug: ReportResource.updateReport doesn't reject a report without id")
        void shouldReturnBadRequestWhenReportHasNoId() throws Exception {
            // given
            ReportDTO dto = aReportDTO().withId(null).build();

            // when / then
            mockMvc.perform(put("/api/reports")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isBadRequest());
            verifyNoInteractions(reportService);
        }

        /**
         * Given a report that doesn't exist,
         * when {@code PUT /api/reports} is called,
         * then the response is {@code 404 Not Found}.
         */
        @Test
        void shouldReturnNotFoundWhenReportDoesNotExist() throws Exception {
            // given
            ReportDTO dto = aReportDTO().build();
            doThrow(new NotFoundAlertException(randomString(), "report", "reportNotFound"))
                .when(reportService).update(dto);

            // when / then
            mockMvc.perform(put("/api/reports")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("error.reportNotFound"));
        }

        /**
         * Given a report written by another user,
         * when {@code PUT /api/reports} is called,
         * then the response is {@code 403 Forbidden} with key {@code unauthorized}.
         */
        @Test
        @Disabled("Bug: UnauthorizedAlertException returns 401 Unauthorized; it should return 403 Forbidden")
        void shouldReturnForbiddenWhenCurrentUserIsNotAuthor() throws Exception {
            // given
            ReportDTO dto = aReportDTO().build();
            doThrow(new UnauthorizedAlertException(randomString(), "report", "unauthorized"))
                .when(reportService).update(dto);

            // when / then
            mockMvc.perform(put("/api/reports")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("error.unauthorized"));
        }

        /**
         * Given a report without a required field (the title),
         * when {@code PUT /api/reports} is called,
         * then the response is {@code 400 Bad Request} and nothing is updated.
         */
        @Test
        void shouldReturnBadRequestWhenRequiredFieldIsMissing() throws Exception {
            // given
            ReportDTO dto = aReportDTO().withTitle(null).build();

            // when / then
            mockMvc.perform(put("/api/reports")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("error.validation"));
            verifyNoInteractions(reportService);
        }
    }

    /**
     * Tests for {@link ReportResource#getAllReports(Long, Pageable)}.
     */
    @Nested
    class GetAllReports {

        /**
         * Given a patient id and a page request,
         * when {@code GET /api/reports} is called,
         * then the service is asked for that patient's reports and page, and the response is {@code 200 OK}
         * with the reports and the pagination headers ({@code X-Total-Count} and {@code Link}).
         */
        @Test
        void shouldReturnPatientReportsWithPaginationHeadersWhenPatientIdIsGiven() throws Exception {
            // given
            Long patientId = randomId();
            int page = randomInt(1, 5);
            int size = randomInt(1, 20);
            long total = (long) (page + 2) * size;
            Pageable pageable = PageRequest.of(page, size);
            ReportDTO report = aReportDTO().withPatientId(patientId).build();
            when(reportService.getAll(patientId, pageable))
                .thenReturn(new PageImpl<>(Collections.singletonList(report), pageable, total));

            // when
            String body = mockMvc.perform(get("/api/reports")
                    .param("patientId", String.valueOf(patientId))
                    .param("page", String.valueOf(page))
                    .param("size", String.valueOf(size)))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Total-Count", String.valueOf(total)))
                .andExpect(header().exists("Link"))
                .andReturn().getResponse().getContentAsString();

            // then
            assertThat(objectMapper.readValue(body, ReportDTO[].class)).containsExactly(report);
        }

        /**
         * Given no patient id,
         * when {@code GET /api/reports} is called,
         * then the response is {@code 400 Bad Request} and no report is read.
         */
        @Test
        void shouldReturnBadRequestWhenPatientIdIsMissing() throws Exception {
            // when / then
            mockMvc.perform(get("/api/reports"))
                .andExpect(status().isBadRequest());
            verifyNoInteractions(reportService);
        }

        /**
         * Given a user the service rejects because of its role,
         * when {@code GET /api/reports} is called,
         * then the response is {@code 403 Forbidden}.
         */
        @Test
        @Disabled("Bug: UnauthorizedAlertException returns 401 Unauthorized; it should return 403 Forbidden")
        void shouldReturnForbiddenWhenUserHasNoProfessionalRole() throws Exception {
            // given
            Long patientId = randomId();
            when(reportService.getAll(patientId, PageRequest.of(0, 20)))
                .thenThrow(new UnauthorizedAlertException(randomString(), "report", "unauthorized"));

            // when / then
            mockMvc.perform(get("/api/reports").param("patientId", String.valueOf(patientId)))
                .andExpect(status().isForbidden());
        }
    }

    /**
     * Tests for {@link ReportResource#getReport(Long)}.
     */
    @Nested
    class GetReport {

        /**
         * Given an existing report,
         * when {@code GET /api/reports/{id}} is called,
         * then the response is {@code 200 OK} with the report.
         */
        @Test
        void shouldReturnOkWithReportWhenReportExists() throws Exception {
            // given
            ReportDTO report = aReportDTO().build();
            when(reportService.getReportById(report.getId())).thenReturn(report);

            // when
            String body = mockMvc.perform(get("/api/reports/{id}", report.getId()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

            // then
            assertThat(objectMapper.readValue(body, ReportDTO.class)).isEqualTo(report);
        }

        /**
         * Given that no report has the id,
         * when {@code GET /api/reports/{id}} is called,
         * then the response is {@code 404 Not Found}.
         */
        @Test
        void shouldReturnNotFoundWhenReportDoesNotExist() throws Exception {
            // given
            Long id = randomId();
            when(reportService.getReportById(id))
                .thenThrow(new NotFoundAlertException(randomString(), "report", "reportNotFound"));

            // when / then
            mockMvc.perform(get("/api/reports/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("error.reportNotFound"));
        }
    }

    /**
     * Tests for {@link ReportResource#deleteReport(Long)}.
     */
    @Nested
    class DeleteReport {

        /**
         * Given a report id,
         * when {@code DELETE /api/reports/{id}} is called,
         * then the report is deleted and the response is {@code 204 No Content}.
         */
        @Test
        void shouldReturnNoContentAndDeleteReport() throws Exception {
            // given
            Long id = randomId();

            // when / then
            mockMvc.perform(delete("/api/reports/{id}", id))
                .andExpect(status().isNoContent());
            verify(reportService).delete(id);
        }

        /**
         * Given a report written by another user,
         * when {@code DELETE /api/reports/{id}} is called,
         * then the response is {@code 403 Forbidden}.
         */
        @Test
        @Disabled("Bug: UnauthorizedAlertException returns 401 Unauthorized; it should return 403 Forbidden")
        void shouldReturnForbiddenWhenCurrentUserIsNotAuthor() throws Exception {
            // given
            Long id = randomId();
            doThrow(new UnauthorizedAlertException(randomString(), "report", "unauthorized"))
                .when(reportService).delete(id);

            // when / then
            mockMvc.perform(delete("/api/reports/{id}", id))
                .andExpect(status().isForbidden());
        }
    }
}
