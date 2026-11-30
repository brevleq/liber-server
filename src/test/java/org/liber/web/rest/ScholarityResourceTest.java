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
import org.liber.domain.entities.Scholarity;
import org.liber.service.ScholarityService;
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
import static org.liber.domain.entities.ScholarityHelper.aScholarity;
import static org.liber.service.dto.CommonDTOHelper.aCommonDTO;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Unit tests for {@link ScholarityResource}, through a standalone MockMvc with the project's
 * {@link ExceptionTranslator}.
 */
@ExtendWith(MockitoExtension.class)
class ScholarityResourceTest {

    @Mock
    private ScholarityService scholarityService;

    @InjectMocks
    private ScholarityResource sut;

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
     * Tests for {@link ScholarityResource#createscholarity(CommonDTO)}.
     */
    @Nested
    class CreateScholarity {

        /**
         * Given a valid scholarity name,
         * when {@code POST /api/scholarities} is called,
         * then the scholarity is created and the response is {@code 201 Created} with a {@code Location} header
         * pointing at the new scholarity's id and the created scholarity in the body.
         */
        @Test
        void shouldReturnCreatedWithScholarityWhenNameIsValid() throws Exception {
            // given
            CommonDTO dto = aCommonDTO().withId(null).build();
            Scholarity created = aScholarity().withName(dto.getName()).build();
            when(scholarityService.create(dto)).thenReturn(created);

            // when
            String body = mockMvc.perform(post("/api/scholarities")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/scholarities/" + created.getId()))
                .andReturn().getResponse().getContentAsString();

            // then
            assertThat(objectMapper.readValue(body, CommonDTO.class))
                .extracting(CommonDTO::getId, CommonDTO::getName)
                .containsExactly(created.getId(), created.getName());
        }

        /**
         * Given a scholarity without a name,
         * when {@code POST /api/scholarities} is called,
         * then the response is {@code 400 Bad Request} and nothing is created.
         */
        @Test
        void shouldReturnBadRequestWhenNameIsMissing() throws Exception {
            // given
            CommonDTO dto = aCommonDTO().withId(null).withName(null).build();

            // when / then
            mockMvc.perform(post("/api/scholarities")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("error.validation"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("name"));
            verifyNoInteractions(scholarityService);
        }

        /**
         * Given a name the service rejects because another scholarity uses it,
         * when {@code POST /api/scholarities} is called,
         * then the response is {@code 400 Bad Request} with key {@code nameExists}.
         */
        @Test
        void shouldReturnBadRequestWhenNameIsAlreadyUsed() throws Exception {
            // given
            CommonDTO dto = aCommonDTO().withId(null).build();
            when(scholarityService.create(dto)).thenThrow(new BadRequestAlertException(randomString(), randomString(), "nameExists"));

            // when / then
            mockMvc.perform(post("/api/scholarities")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("error.nameExists"));
        }
    }

    /**
     * Tests for {@link ScholarityResource#getAllScholaritys(String, Pageable)}.
     */
    @Nested
    class GetAllScholarities {

        /**
         * Given a filter and a page request,
         * when {@code GET /api/scholarities} is called,
         * then the service is asked for that filter and page, and the response is {@code 200 OK} with the scholarities
         * and the pagination headers ({@code X-Total-Count} and {@code Link}).
         */
        @Test
        void shouldReturnScholaritiesWithPaginationHeadersWhenFilterIsGiven() throws Exception {
            // given
            String filter = randomString();
            int page = randomInt(1, 5);
            int size = randomInt(1, 20);
            long total = (long) (page + 2) * size;
            Pageable pageable = PageRequest.of(page, size);
            Scholarity scholarity = aScholarity().build();
            when(scholarityService.getAll(filter, pageable))
                .thenReturn(new PageImpl<>(Collections.singletonList(scholarity), pageable, total));

            // when
            String body = mockMvc.perform(get("/api/scholarities")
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
                .containsExactly(tuple(scholarity.getId(), scholarity.getName()));
        }

        /**
         * Given no filter,
         * when {@code GET /api/scholarities} is called,
         * then the service is asked for all scholarities, with no filter.
         */
        @Test
        void shouldAskForAllScholaritiesWhenFilterIsMissing() throws Exception {
            // given
            Pageable pageable = PageRequest.of(0, 20);
            when(scholarityService.getAll(null, pageable)).thenReturn(new PageImpl<>(Collections.emptyList(), pageable, 0));

            // when
            String body = mockMvc.perform(get("/api/scholarities"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Total-Count", "0"))
                .andReturn().getResponse().getContentAsString();

            // then
            assertThat(objectMapper.readValue(body, CommonDTO[].class)).isEmpty();
            verify(scholarityService).getAll(null, pageable);
        }
    }

    /**
     * Tests for {@link ScholarityResource#getScholarity(Long)}.
     */
    @Nested
    class GetScholarity {

        /**
         * Given an existing scholarity,
         * when {@code GET /api/scholarities/{id}} is called,
         * then the response is {@code 200 OK} with the scholarity.
         */
        @Test
        void shouldReturnOkWithScholarityWhenScholarityExists() throws Exception {
            // given
            Scholarity scholarity = aScholarity().build();
            when(scholarityService.getScholarityById(scholarity.getId())).thenReturn(Optional.of(scholarity));

            // when
            String body = mockMvc.perform(get("/api/scholarities/{id}", scholarity.getId()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

            // then
            assertThat(objectMapper.readValue(body, CommonDTO.class))
                .extracting(CommonDTO::getId, CommonDTO::getName)
                .containsExactly(scholarity.getId(), scholarity.getName());
        }

        /**
         * Given that no scholarity has the id,
         * when {@code GET /api/scholarities/{id}} is called,
         * then the response is {@code 404 Not Found}.
         */
        @Test
        void shouldReturnNotFoundWhenScholarityDoesNotExist() throws Exception {
            // given
            Long id = randomId();
            when(scholarityService.getScholarityById(id)).thenReturn(Optional.empty());

            // when / then
            mockMvc.perform(get("/api/scholarities/{id}", id))
                .andExpect(status().isNotFound());
        }
    }

    /**
     * Tests for {@link ScholarityResource#deletescholarity(Long)}.
     */
    @Nested
    class DeleteScholarity {

        /**
         * Given a scholarity id,
         * when {@code DELETE /api/scholarities/{id}} is called,
         * then the scholarity is deleted and the response is {@code 204 No Content}.
         */
        @Test
        void shouldReturnNoContentAndDeleteScholarity() throws Exception {
            // given
            Long id = randomId();

            // when / then
            mockMvc.perform(delete("/api/scholarities/{id}", id))
                .andExpect(status().isNoContent());
            verify(scholarityService).delete(id);
        }
    }
}
