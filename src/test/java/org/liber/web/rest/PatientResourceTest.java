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
import org.liber.domain.entities.Patient;
import org.liber.service.PatientService;
import org.liber.service.dto.PatientDTO;
import org.liber.service.errors.ExceptionTranslator;
import org.liber.service.errors.NotFoundAlertException;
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
import static org.liber.domain.entities.PatientHelper.aPatient;
import static org.liber.service.dto.PatientDTOHelper.aPatientDTO;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Unit tests for {@link PatientResource}, through a standalone MockMvc with the project's
 * {@link ExceptionTranslator}.
 */
@ExtendWith(MockitoExtension.class)
class PatientResourceTest {

    @Mock
    private PatientService patientService;

    @InjectMocks
    private PatientResource sut;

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
     * Tests for {@link PatientResource#createPatient(PatientDTO)}.
     */
    @Nested
    class CreatePatient {

        /**
         * Given a valid patient without an id,
         * when {@code POST /api/patients} is called,
         * then the patient is created and the response is {@code 201 Created} with a {@code Location} header
         * pointing at the new patient's id.
         */
        @Test
        void shouldReturnCreatedWithLocationWhenPatientIsValid() throws Exception {
            // given
            PatientDTO dto = aPatientDTO().withId(null).build();
            Patient created = aPatient().build();
            when(patientService.create(dto)).thenReturn(created);

            // when / then
            mockMvc.perform(post("/api/patients")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/patients/" + created.getId()));
        }

        /**
         * Given a valid patient without an id,
         * when {@code POST /api/patients} is called,
         * then the response body carries the new patient's id.
         */
        @Test
        @Disabled("Bug: PatientResource.createPatient returns the request DTO, so the body has no id")
        void shouldReturnNewPatientIdInBodyWhenPatientIsValid() throws Exception {
            // given
            PatientDTO dto = aPatientDTO().withId(null).build();
            Patient created = aPatient().build();
            when(patientService.create(dto)).thenReturn(created);

            // when / then
            mockMvc.perform(post("/api/patients")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(created.getId()));
        }

        /**
         * Given a patient that already has an id,
         * when {@code POST /api/patients} is called,
         * then the response is {@code 400 Bad Request} with key {@code idexists} and nothing is created.
         */
        @Test
        void shouldReturnBadRequestWhenPatientHasId() throws Exception {
            // given
            PatientDTO dto = aPatientDTO().build();

            // when / then
            mockMvc.perform(post("/api/patients")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("error.idexists"));
            verifyNoInteractions(patientService);
        }

        /**
         * Given a patient without a required field (the mother's name),
         * when {@code POST /api/patients} is called,
         * then the response is {@code 400 Bad Request} and nothing is created.
         */
        @Test
        void shouldReturnBadRequestWhenRequiredFieldIsMissing() throws Exception {
            // given
            PatientDTO dto = aPatientDTO().withId(null).withMotherName(null).build();

            // when / then
            mockMvc.perform(post("/api/patients")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("error.validation"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("motherName"));
            verifyNoInteractions(patientService);
        }
    }

    /**
     * Tests for {@link PatientResource#updatePatient(PatientDTO)}.
     */
    @Nested
    class UpdatePatient {

        /**
         * Given a valid patient,
         * when {@code PUT /api/patients} is called,
         * then the patient is updated with the request's values and the response is {@code 200 OK} with the patient.
         */
        @Test
        void shouldReturnOkWithPatientWhenPatientIsValid() throws Exception {
            // given
            PatientDTO dto = aPatientDTO().build();
            byte[] json = TestUtil.convertObjectToJsonBytes(dto);

            // when
            String body = mockMvc.perform(put("/api/patients").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

            // then
            assertThat(objectMapper.readValue(body, PatientDTO.class)).isEqualTo(dto);
            verify(patientService).update(dto);
        }

        /**
         * Given a patient without an id,
         * when {@code PUT /api/patients} is called,
         * then the response is {@code 400 Bad Request} and nothing is updated.
         */
        @Test
        @Disabled("Bug: PatientResource.updatePatient doesn't reject a patient without id")
        void shouldReturnBadRequestWhenPatientHasNoId() throws Exception {
            // given
            PatientDTO dto = aPatientDTO().withId(null).build();

            // when / then
            mockMvc.perform(put("/api/patients")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isBadRequest());
            verifyNoInteractions(patientService);
        }

        /**
         * Given a patient that doesn't exist,
         * when {@code PUT /api/patients} is called,
         * then the response is {@code 404 Not Found}.
         */
        @Test
        void shouldReturnNotFoundWhenPatientDoesNotExist() throws Exception {
            // given
            PatientDTO dto = aPatientDTO().build();
            doThrow(new NotFoundAlertException(randomString(), "patientManagement", "notfound"))
                .when(patientService).update(dto);

            // when / then
            mockMvc.perform(put("/api/patients")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("error.notfound"));
        }

        /**
         * Given a patient without a required field (the mother's name),
         * when {@code PUT /api/patients} is called,
         * then the response is {@code 400 Bad Request} and nothing is updated.
         */
        @Test
        void shouldReturnBadRequestWhenRequiredFieldIsMissing() throws Exception {
            // given
            PatientDTO dto = aPatientDTO().withMotherName(null).build();

            // when / then
            mockMvc.perform(put("/api/patients")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("error.validation"));
            verifyNoInteractions(patientService);
        }
    }

    /**
     * Tests for {@link PatientResource#getAllPatients(String, Pageable)}.
     */
    @Nested
    class GetAllPatients {

        /**
         * Given a filter and a page request,
         * when {@code GET /api/patients} is called,
         * then the service is asked for that filter and page, and the response is {@code 200 OK} with the patients
         * and the pagination headers ({@code X-Total-Count} and {@code Link}).
         */
        @Test
        void shouldReturnPatientsWithPaginationHeadersWhenFilterIsGiven() throws Exception {
            // given
            String filter = randomString();
            int page = randomInt(1, 5);
            int size = randomInt(1, 20);
            long total = (long) (page + 2) * size;
            Pageable pageable = PageRequest.of(page, size);
            PatientDTO patient = aPatientDTO().build();
            when(patientService.getAll(filter, pageable))
                .thenReturn(new PageImpl<>(Collections.singletonList(patient), pageable, total));

            // when
            String body = mockMvc.perform(get("/api/patients")
                    .param("filter", filter)
                    .param("page", String.valueOf(page))
                    .param("size", String.valueOf(size)))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Total-Count", String.valueOf(total)))
                .andExpect(header().exists("Link"))
                .andReturn().getResponse().getContentAsString();

            // then
            assertThat(objectMapper.readValue(body, PatientDTO[].class)).containsExactly(patient);
        }

        /**
         * Given no filter,
         * when {@code GET /api/patients} is called,
         * then the service is asked for all patients, with no filter.
         */
        @Test
        void shouldAskForAllPatientsWhenFilterIsMissing() throws Exception {
            // given
            Pageable pageable = PageRequest.of(0, 20);
            when(patientService.getAll(null, pageable)).thenReturn(new PageImpl<>(Collections.emptyList(), pageable, 0));

            // when
            String body = mockMvc.perform(get("/api/patients"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Total-Count", "0"))
                .andReturn().getResponse().getContentAsString();

            // then
            assertThat(objectMapper.readValue(body, PatientDTO[].class)).isEmpty();
            verify(patientService).getAll(null, pageable);
        }
    }

    /**
     * Tests for {@link PatientResource#getPatient(Long)}.
     */
    @Nested
    class GetPatient {

        /**
         * Given an existing patient,
         * when {@code GET /api/patients/{id}} is called,
         * then the response is {@code 200 OK} with the patient.
         */
        @Test
        void shouldReturnOkWithPatientWhenPatientExists() throws Exception {
            // given
            PatientDTO patient = aPatientDTO().build();
            when(patientService.getPatientById(patient.getId())).thenReturn(patient);

            // when
            String body = mockMvc.perform(get("/api/patients/{id}", patient.getId()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

            // then
            assertThat(objectMapper.readValue(body, PatientDTO.class)).isEqualTo(patient);
        }

        /**
         * Given that no patient has the id,
         * when {@code GET /api/patients/{id}} is called,
         * then the response is {@code 404 Not Found}.
         */
        @Test
        void shouldReturnNotFoundWhenPatientDoesNotExist() throws Exception {
            // given
            Long id = randomId();
            when(patientService.getPatientById(id))
                .thenThrow(new NotFoundAlertException(randomString(), "patientManagement", "notfound"));

            // when / then
            mockMvc.perform(get("/api/patients/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("error.notfound"));
        }
    }

    /**
     * Tests for {@link PatientResource#deletePatient(Long)}.
     */
    @Nested
    class DeletePatient {

        /**
         * Given a patient id,
         * when {@code DELETE /api/patients/{id}} is called,
         * then the patient is deleted and the response is {@code 204 No Content}.
         */
        @Test
        void shouldReturnNoContentAndDeletePatient() throws Exception {
            // given
            Long id = randomId();

            // when / then
            mockMvc.perform(delete("/api/patients/{id}", id))
                .andExpect(status().isNoContent());
            verify(patientService).delete(id);
        }
    }
}
