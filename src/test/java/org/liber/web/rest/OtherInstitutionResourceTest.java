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
import org.liber.domain.entities.OtherInstitution;
import org.liber.service.OtherInstitutionService;
import org.liber.service.dto.CommonDTO;
import org.liber.service.errors.BadRequestAlertException;
import org.liber.service.errors.ExceptionTranslator;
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
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.liber.RandomData.*;
import static org.liber.domain.entities.OtherInstitutionHelper.anOtherInstitution;
import static org.liber.service.dto.CommonDTOHelper.aCommonDTO;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Unit tests for {@link OtherInstitutionResource}, through a standalone MockMvc with the project's
 * {@link ExceptionTranslator}.
 */
@ExtendWith(MockitoExtension.class)
class OtherInstitutionResourceTest {

    @Mock
    private OtherInstitutionService otherInstitutionService;

    @InjectMocks
    private OtherInstitutionResource sut;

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
     * Tests for {@link OtherInstitutionResource#createotherInstitution(CommonDTO)}.
     */
    @Nested
    class CreateOtherInstitution {

        /**
         * Given a valid other institution name,
         * when {@code POST /api/other-institutions} is called,
         * then the other institution is created and the response is {@code 201 Created} with a {@code Location} header
         * pointing at the new other institution's id and the created other institution in the body.
         */
        @Test
        void shouldReturnCreatedWithOtherInstitutionWhenNameIsValid() throws Exception {
            // given
            CommonDTO dto = aCommonDTO().withId(null).build();
            OtherInstitution created = anOtherInstitution().withName(dto.getName()).build();
            when(otherInstitutionService.create(dto)).thenReturn(created);

            // when
            String body = mockMvc.perform(post("/api/other-institutions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/other-institutions/" + created.getId()))
                .andReturn().getResponse().getContentAsString();

            // then
            assertThat(objectMapper.readValue(body, CommonDTO.class))
                .extracting(CommonDTO::getId, CommonDTO::getName)
                .containsExactly(created.getId(), created.getName());
        }

        /**
         * Given an other institution without a name,
         * when {@code POST /api/other-institutions} is called,
         * then the response is {@code 400 Bad Request} and nothing is created.
         */
        @Test
        void shouldReturnBadRequestWhenNameIsMissing() throws Exception {
            // given
            CommonDTO dto = aCommonDTO().withId(null).withName(null).build();

            // when / then
            mockMvc.perform(post("/api/other-institutions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("error.validation"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("name"));
            verifyNoInteractions(otherInstitutionService);
        }

        /**
         * Given a name the service rejects because another other institution uses it,
         * when {@code POST /api/other-institutions} is called,
         * then the response is {@code 400 Bad Request} with key {@code nameExists}.
         */
        @Test
        void shouldReturnBadRequestWhenNameIsAlreadyUsed() throws Exception {
            // given
            CommonDTO dto = aCommonDTO().withId(null).build();
            when(otherInstitutionService.create(dto)).thenThrow(new BadRequestAlertException(randomString(), randomString(), "nameExists"));

            // when / then
            mockMvc.perform(post("/api/other-institutions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("error.nameExists"));
        }
    }

    /**
     * Tests for {@link OtherInstitutionResource#getAllOtherInstitutions(String, Pageable)}.
     */
    @Nested
    class GetAllOtherInstitutions {

        /**
         * Given a filter and a page request,
         * when {@code GET /api/other-institutions} is called,
         * then the service is asked for that filter and page, and the response is {@code 200 OK} with the other institutions
         * and the pagination headers ({@code X-Total-Count} and {@code Link}).
         */
        @Test
        void shouldReturnOtherInstitutionsWithPaginationHeadersWhenFilterIsGiven() throws Exception {
            // given
            String filter = randomString();
            int page = randomInt(1, 5);
            int size = randomInt(1, 20);
            long total = (long) (page + 2) * size;
            Pageable pageable = PageRequest.of(page, size);
            OtherInstitution otherInstitution = anOtherInstitution().build();
            when(otherInstitutionService.getAll(filter, pageable))
                .thenReturn(new PageImpl<>(Collections.singletonList(otherInstitution), pageable, total));

            // when
            String body = mockMvc.perform(get("/api/other-institutions")
                    .param("filter", filter)
                    .param("page", String.valueOf(page))
                    .param("size", String.valueOf(size)))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Total-Count", String.valueOf(total)))
                .andExpect(header().exists("Link"))
                .andReturn().getResponse().getContentAsString();

            // then
            assertThat(objectMapper.readValue(body, CommonDTO[].class))
                .extracting(CommonDTO::getId, CommonDTO::getName)
                .containsExactly(tuple(otherInstitution.getId(), otherInstitution.getName()));
        }

        /**
         * Given no filter,
         * when {@code GET /api/other-institutions} is called,
         * then the service is asked for all other institutions, with no filter.
         */
        @Test
        void shouldAskForAllOtherInstitutionsWhenFilterIsMissing() throws Exception {
            // given
            Pageable pageable = PageRequest.of(0, 20);
            when(otherInstitutionService.getAll(null, pageable)).thenReturn(new PageImpl<>(Collections.emptyList(), pageable, 0));

            // when
            String body = mockMvc.perform(get("/api/other-institutions"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Total-Count", "0"))
                .andReturn().getResponse().getContentAsString();

            // then
            assertThat(objectMapper.readValue(body, CommonDTO[].class)).isEmpty();
            verify(otherInstitutionService).getAll(null, pageable);
        }
    }

    /**
     * Tests for {@link OtherInstitutionResource#getOtherInstitution(Long)}.
     */
    @Nested
    class GetOtherInstitution {

        /**
         * Given an existing other institution,
         * when {@code GET /api/other-institutions/{id}} is called,
         * then the response is {@code 200 OK} with the other institution.
         */
        @Test
        void shouldReturnOkWithOtherInstitutionWhenOtherInstitutionExists() throws Exception {
            // given
            OtherInstitution otherInstitution = anOtherInstitution().build();
            when(otherInstitutionService.getOtherInstitutionById(otherInstitution.getId())).thenReturn(Optional.of(otherInstitution));

            // when
            String body = mockMvc.perform(get("/api/other-institutions/{id}", otherInstitution.getId()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

            // then
            assertThat(objectMapper.readValue(body, CommonDTO.class))
                .extracting(CommonDTO::getId, CommonDTO::getName)
                .containsExactly(otherInstitution.getId(), otherInstitution.getName());
        }

        /**
         * Given that no other institution has the id,
         * when {@code GET /api/other-institutions/{id}} is called,
         * then the response is {@code 404 Not Found}.
         */
        @Test
        void shouldReturnNotFoundWhenOtherInstitutionDoesNotExist() throws Exception {
            // given
            Long id = randomId();
            when(otherInstitutionService.getOtherInstitutionById(id)).thenReturn(Optional.empty());

            // when / then
            mockMvc.perform(get("/api/other-institutions/{id}", id))
                .andExpect(status().isNotFound());
        }
    }

    /**
     * Tests for {@link OtherInstitutionResource#deleteotherInstitution(Long)}.
     */
    @Nested
    class DeleteOtherInstitution {

        /**
         * Given an other institution id,
         * when {@code DELETE /api/other-institutions/{id}} is called,
         * then the other institution is deleted and the response is {@code 204 No Content}.
         */
        @Test
        void shouldReturnNoContentAndDeleteOtherInstitution() throws Exception {
            // given
            Long id = randomId();

            // when / then
            mockMvc.perform(delete("/api/other-institutions/{id}", id))
                .andExpect(status().isNoContent());
            verify(otherInstitutionService).delete(id);
        }
    }
}
