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
import org.liber.service.HospitalizationService;
import org.liber.service.dto.HospitalizationDTO;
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

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.liber.RandomData.*;
import static org.liber.service.dto.HospitalizationDTOHelper.aHospitalizationDTO;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Unit tests for {@link HospitalizationResource}, through a standalone MockMvc with the project's
 * {@link ExceptionTranslator}.
 */
@ExtendWith(MockitoExtension.class)
class HospitalizationResourceTest {

    @Mock
    private HospitalizationService hospitalizationService;

    @InjectMocks
    private HospitalizationResource sut;

    private ObjectMapper objectMapper;
    private MockMvc mockMvc;

    /**
     * Builds a standalone MockMvc for the resource, with the project's exception translator, pageable
     * arguments, ISO date parameters and JSON that supports {@code java.time} types and problem responses.
     * No Spring context is started.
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
     * Tests for {@link HospitalizationResource#createHospitalization(HospitalizationDTO)}.
     */
    @Nested
    class CreateHospitalization {

        /**
         * Given a valid hospitalization,
         * when {@code POST /api/hospitalizations} is called,
         * then the hospitalization is created with the request's values and the response is {@code 201 Created}
         * with the hospitalization.
         */
        @Test
        void shouldReturnCreatedWithHospitalizationWhenHospitalizationIsValid() throws Exception {
            // given
            HospitalizationDTO dto = aHospitalizationDTO().withEndDate(null).withReleaseReasonId(null)
                .withReleaseReasonName(null).build();

            // when
            String body = mockMvc.perform(post("/api/hospitalizations")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

            // then
            assertThat(objectMapper.readValue(body, HospitalizationDTO.class)).isEqualTo(dto);
            verify(hospitalizationService).create(dto);
        }

        /**
         * Given a valid hospitalization,
         * when {@code POST /api/hospitalizations} is called,
         * then the {@code Location} header points at the patient's current hospitalization.
         */
        @Test
        @Disabled("Bug: HospitalizationResource.createHospitalization returns Location /api/hospitalizations/ without the patient")
        void shouldReturnLocationOfCurrentHospitalizationWhenHospitalizationIsValid() throws Exception {
            // given
            HospitalizationDTO dto = aHospitalizationDTO().withEndDate(null).withReleaseReasonId(null)
                .withReleaseReasonName(null).build();

            // when / then
            mockMvc.perform(post("/api/hospitalizations")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/hospitalizations/" + dto.getPatientId() + "/current"));
        }

        /**
         * Given a hospitalization without a required field (the start date),
         * when {@code POST /api/hospitalizations} is called,
         * then the response is {@code 400 Bad Request} and nothing is created.
         */
        @Test
        void shouldReturnBadRequestWhenRequiredFieldIsMissing() throws Exception {
            // given
            HospitalizationDTO dto = aHospitalizationDTO().withStartDate(null).build();

            // when / then
            mockMvc.perform(post("/api/hospitalizations")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("error.validation"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("startDate"));
            verifyNoInteractions(hospitalizationService);
        }

        /**
         * Given a patient that is already hospitalized,
         * when {@code POST /api/hospitalizations} is called,
         * then the response is {@code 400 Bad Request} with key {@code alreadyHospitalized}.
         */
        @Test
        void shouldReturnBadRequestWhenPatientIsAlreadyHospitalized() throws Exception {
            // given
            HospitalizationDTO dto = aHospitalizationDTO().build();
            when(hospitalizationService.create(dto))
                .thenThrow(new BadRequestAlertException(randomString(), "hospitalization", "alreadyHospitalized"));

            // when / then
            mockMvc.perform(post("/api/hospitalizations")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("error.alreadyHospitalized"));
        }

        /**
         * Given a user the service rejects because they are neither a social assistant nor a psychologist,
         * when {@code POST /api/hospitalizations} is called,
         * then the response is {@code 403 Forbidden}.
         */
        @Test
        @Disabled("Bug: UnauthorizedAlertException returns 401 Unauthorized; it should return 403 Forbidden")
        void shouldReturnForbiddenWhenUserIsNeitherSocialAssistantNorPsychologist() throws Exception {
            // given
            HospitalizationDTO dto = aHospitalizationDTO().build();
            when(hospitalizationService.create(dto))
                .thenThrow(new UnauthorizedAlertException(randomString(), "hospitalization", "unauthorized"));

            // when / then
            mockMvc.perform(post("/api/hospitalizations")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isForbidden());
        }
    }

    /**
     * Tests for {@link HospitalizationResource#finishHospitalization(HospitalizationDTO)}.
     */
    @Nested
    class FinishHospitalization {

        /**
         * Given a valid hospitalization with end date and release reason,
         * when {@code PUT /api/hospitalizations} is called,
         * then the hospitalization is finished with the request's values and the response is {@code 200 OK}
         * with the hospitalization.
         */
        @Test
        void shouldReturnOkWithHospitalizationWhenHospitalizationIsValid() throws Exception {
            // given
            HospitalizationDTO dto = aHospitalizationDTO().build();

            // when
            String body = mockMvc.perform(put("/api/hospitalizations")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

            // then
            assertThat(objectMapper.readValue(body, HospitalizationDTO.class)).isEqualTo(dto);
            verify(hospitalizationService).finish(dto);
        }

        /**
         * Given a hospitalization the service rejects because it has no end date,
         * when {@code PUT /api/hospitalizations} is called,
         * then the response is {@code 400 Bad Request} with key {@code endDateRequired}.
         */
        @Test
        void shouldReturnBadRequestWhenEndDateIsMissing() throws Exception {
            // given
            HospitalizationDTO dto = aHospitalizationDTO().withEndDate(null).build();
            when(hospitalizationService.finish(dto))
                .thenThrow(new BadRequestAlertException(randomString(), "hospitalization", "endDateRequired"));

            // when / then
            mockMvc.perform(put("/api/hospitalizations")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("error.endDateRequired"));
        }

        /**
         * Given a hospitalization that doesn't exist,
         * when {@code PUT /api/hospitalizations} is called,
         * then the response is {@code 404 Not Found}.
         */
        @Test
        void shouldReturnNotFoundWhenHospitalizationDoesNotExist() throws Exception {
            // given
            HospitalizationDTO dto = aHospitalizationDTO().build();
            when(hospitalizationService.finish(dto))
                .thenThrow(new NotFoundAlertException(randomString(), "hospitalization", "hospitalizationNotFound"));

            // when / then
            mockMvc.perform(put("/api/hospitalizations")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("error.hospitalizationNotFound"));
        }

        /**
         * Given a hospitalization without a required field (the patient id),
         * when {@code PUT /api/hospitalizations} is called,
         * then the response is {@code 400 Bad Request} and nothing is finished.
         */
        @Test
        void shouldReturnBadRequestWhenRequiredFieldIsMissing() throws Exception {
            // given
            HospitalizationDTO dto = aHospitalizationDTO().withPatientId(null).build();

            // when / then
            mockMvc.perform(put("/api/hospitalizations")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("error.validation"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("patientId"));
            verifyNoInteractions(hospitalizationService);
        }
    }

    /**
     * Tests for {@link HospitalizationResource#getAllHospitalizations(String, Instant, Long, Pageable)}.
     */
    @Nested
    class GetAllHospitalizations {

        /**
         * Given a name filter, a start date, a patient id and a page request,
         * when {@code GET /api/hospitalizations} is called,
         * then the service is asked for those filters and page, and the response is {@code 200 OK} with the
         * hospitalizations and the pagination headers ({@code X-Total-Count} and {@code Link}).
         */
        @Test
        void shouldReturnHospitalizationsWithPaginationHeadersWhenFiltersAreGiven() throws Exception {
            // given
            String filter = randomString();
            Instant startDate = randomPastInstant();
            Long patientId = randomId();
            int page = randomInt(1, 5);
            int size = randomInt(1, 20);
            long total = (long) (page + 2) * size;
            Pageable pageable = PageRequest.of(page, size);
            HospitalizationDTO hospitalization = aHospitalizationDTO().withPatientId(patientId).build();
            when(hospitalizationService.getAll(patientId, filter, startDate, pageable))
                .thenReturn(new PageImpl<>(Collections.singletonList(hospitalization), pageable, total));

            // when
            String body = mockMvc.perform(get("/api/hospitalizations")
                    .param("filter", filter)
                    .param("startDate", startDate.toString())
                    .param("patientId", String.valueOf(patientId))
                    .param("page", String.valueOf(page))
                    .param("size", String.valueOf(size)))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Total-Count", String.valueOf(total)))
                .andExpect(header().exists("Link"))
                .andReturn().getResponse().getContentAsString();

            // then
            assertThat(objectMapper.readValue(body, HospitalizationDTO[].class)).containsExactly(hospitalization);
        }

        /**
         * Given no filters,
         * when {@code GET /api/hospitalizations} is called,
         * then the service is asked with no patient id, name or start date.
         */
        @Test
        void shouldAskForAllHospitalizationsWhenFiltersAreMissing() throws Exception {
            // given
            Pageable pageable = PageRequest.of(0, 20);
            when(hospitalizationService.getAll(null, null, null, pageable))
                .thenReturn(new PageImpl<>(Collections.emptyList(), pageable, 0));

            // when
            String body = mockMvc.perform(get("/api/hospitalizations"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Total-Count", "0"))
                .andReturn().getResponse().getContentAsString();

            // then
            assertThat(objectMapper.readValue(body, HospitalizationDTO[].class)).isEmpty();
            verify(hospitalizationService).getAll(null, null, null, pageable);
        }
    }

    /**
     * Tests for {@link HospitalizationResource#getCurrentHospitalized(Long)}.
     */
    @Nested
    class GetCurrentHospitalized {

        /**
         * Given a patient that is hospitalized now,
         * when {@code GET /api/hospitalizations/{patientId}/current} is called,
         * then the response is {@code 200 OK} with the current hospitalization.
         */
        @Test
        void shouldReturnOkWithCurrentHospitalizationWhenPatientIsHospitalized() throws Exception {
            // given
            HospitalizationDTO current = aHospitalizationDTO().withEndDate(null).withReleaseReasonId(null)
                .withReleaseReasonName(null).build();
            when(hospitalizationService.findCurrent(current.getPatientId())).thenReturn(current);

            // when
            String body = mockMvc.perform(get("/api/hospitalizations/{patientId}/current", current.getPatientId()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

            // then
            assertThat(objectMapper.readValue(body, HospitalizationDTO.class)).isEqualTo(current);
        }

        /**
         * Given a patient that isn't hospitalized now,
         * when {@code GET /api/hospitalizations/{patientId}/current} is called,
         * then the response is {@code 200 OK} with an empty body.
         */
        @Test
        void shouldReturnOkWithEmptyBodyWhenPatientIsNotHospitalized() throws Exception {
            // given
            Long patientId = randomId();
            when(hospitalizationService.findCurrent(patientId)).thenReturn(null);

            // when
            String body = mockMvc.perform(get("/api/hospitalizations/{patientId}/current", patientId))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

            // then
            assertThat(body).isEmpty();
        }
    }

    /**
     * Tests for {@link HospitalizationResource#deleteHospitalization(Long, LocalDate)}.
     */
    @Nested
    class DeleteHospitalization {

        /**
         * Given a patient id and a start date in ISO format ({@code yyyy-MM-dd}),
         * when {@code DELETE /api/hospitalizations} is called,
         * then the hospitalization of that patient and date is deleted and the response is {@code 204 No Content}.
         */
        @Test
        void shouldReturnNoContentAndDeleteHospitalization() throws Exception {
            // given
            HospitalizationDTO hospitalization = aHospitalizationDTO().build();

            // when / then
            mockMvc.perform(delete("/api/hospitalizations")
                    .param("patientId", String.valueOf(hospitalization.getPatientId()))
                    .param("startDate", hospitalization.getStartDate().toString()))
                .andExpect(status().isNoContent());
            verify(hospitalizationService).delete(hospitalization.getPatientId(), hospitalization.getStartDate());
        }

        /**
         * Given a patient id without a start date,
         * when {@code DELETE /api/hospitalizations} is called,
         * then the response is {@code 400 Bad Request} and nothing is deleted.
         */
        @Test
        void shouldReturnBadRequestWhenStartDateIsMissing() throws Exception {
            // when / then
            mockMvc.perform(delete("/api/hospitalizations").param("patientId", String.valueOf(randomId())))
                .andExpect(status().isBadRequest());
            verifyNoInteractions(hospitalizationService);
        }

        /**
         * Given a patient id and start date with no hospitalization,
         * when {@code DELETE /api/hospitalizations} is called,
         * then the response is {@code 404 Not Found}.
         */
        @Test
        void shouldReturnNotFoundWhenHospitalizationDoesNotExist() throws Exception {
            // given
            HospitalizationDTO hospitalization = aHospitalizationDTO().build();
            doThrow(new NotFoundAlertException(randomString(), "hospitalization", "hospitalizationNotFound"))
                .when(hospitalizationService).delete(hospitalization.getPatientId(), hospitalization.getStartDate());

            // when / then
            mockMvc.perform(delete("/api/hospitalizations")
                    .param("patientId", String.valueOf(hospitalization.getPatientId()))
                    .param("startDate", hospitalization.getStartDate().toString()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("error.hospitalizationNotFound"));
        }
    }
}
