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
import org.liber.domain.entities.DocumentType;
import org.liber.service.DocumentTypeService;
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
import static org.liber.domain.entities.DocumentTypeHelper.aDocumentType;
import static org.liber.service.dto.CommonDTOHelper.aCommonDTO;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Unit tests for {@link DocumentTypeResource}, through a standalone MockMvc with the project's
 * {@link ExceptionTranslator}.
 */
@ExtendWith(MockitoExtension.class)
class DocumentTypeResourceTest {

    @Mock
    private DocumentTypeService documentTypeService;

    @InjectMocks
    private DocumentTypeResource sut;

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
     * Tests for {@link DocumentTypeResource#createdocumentType(CommonDTO)}.
     */
    @Nested
    class CreateDocumentType {

        /**
         * Given a valid document type name,
         * when {@code POST /api/document-types} is called,
         * then the document type is created and the response is {@code 201 Created} with a {@code Location} header
         * pointing at the new document type's id and the created document type in the body.
         */
        @Test
        void shouldReturnCreatedWithDocumentTypeWhenNameIsValid() throws Exception {
            // given
            CommonDTO dto = aCommonDTO().withId(null).build();
            DocumentType created = aDocumentType().withName(dto.getName()).build();
            when(documentTypeService.create(dto)).thenReturn(created);

            // when
            String body = mockMvc.perform(post("/api/document-types")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/document-types/" + created.getId()))
                .andReturn().getResponse().getContentAsString();

            // then
            assertThat(objectMapper.readValue(body, CommonDTO.class))
                .extracting(CommonDTO::getId, CommonDTO::getName)
                .containsExactly(created.getId(), created.getName());
        }

        /**
         * Given a document type without a name,
         * when {@code POST /api/document-types} is called,
         * then the response is {@code 400 Bad Request} and nothing is created.
         */
        @Test
        void shouldReturnBadRequestWhenNameIsMissing() throws Exception {
            // given
            CommonDTO dto = aCommonDTO().withId(null).withName(null).build();

            // when / then
            mockMvc.perform(post("/api/document-types")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("error.validation"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("name"));
            verifyNoInteractions(documentTypeService);
        }

        /**
         * Given a name the service rejects because another document type uses it,
         * when {@code POST /api/document-types} is called,
         * then the response is {@code 400 Bad Request} with key {@code nameExists}.
         */
        @Test
        void shouldReturnBadRequestWhenNameIsAlreadyUsed() throws Exception {
            // given
            CommonDTO dto = aCommonDTO().withId(null).build();
            when(documentTypeService.create(dto)).thenThrow(new BadRequestAlertException(randomString(), randomString(), "nameExists"));

            // when / then
            mockMvc.perform(post("/api/document-types")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(TestUtil.convertObjectToJsonBytes(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("error.nameExists"));
        }
    }

    /**
     * Tests for {@link DocumentTypeResource#getAllDocumentTypes(String, Pageable)}.
     */
    @Nested
    class GetAllDocumentTypes {

        /**
         * Given a filter and a page request,
         * when {@code GET /api/document-types} is called,
         * then the service is asked for that filter and page, and the response is {@code 200 OK} with the document types
         * and the pagination headers ({@code X-Total-Count} and {@code Link}).
         */
        @Test
        void shouldReturnDocumentTypesWithPaginationHeadersWhenFilterIsGiven() throws Exception {
            // given
            String filter = randomString();
            int page = randomInt(1, 5);
            int size = randomInt(1, 20);
            long total = (long) (page + 2) * size;
            Pageable pageable = PageRequest.of(page, size);
            DocumentType documentType = aDocumentType().build();
            when(documentTypeService.getAll(filter, pageable))
                .thenReturn(new PageImpl<>(Collections.singletonList(documentType), pageable, total));

            // when
            String body = mockMvc.perform(get("/api/document-types")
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
                .containsExactly(tuple(documentType.getId(), documentType.getName()));
        }

        /**
         * Given no filter,
         * when {@code GET /api/document-types} is called,
         * then the service is asked for all document types, with no filter.
         */
        @Test
        void shouldAskForAllDocumentTypesWhenFilterIsMissing() throws Exception {
            // given
            Pageable pageable = PageRequest.of(0, 20);
            when(documentTypeService.getAll(null, pageable)).thenReturn(new PageImpl<>(Collections.emptyList(), pageable, 0));

            // when
            String body = mockMvc.perform(get("/api/document-types"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Total-Count", "0"))
                .andReturn().getResponse().getContentAsString();

            // then
            assertThat(objectMapper.readValue(body, CommonDTO[].class)).isEmpty();
            verify(documentTypeService).getAll(null, pageable);
        }
    }

    /**
     * Tests for {@link DocumentTypeResource#getDocumentType(Long)}.
     */
    @Nested
    class GetDocumentType {

        /**
         * Given an existing document type,
         * when {@code GET /api/document-types/{id}} is called,
         * then the response is {@code 200 OK} with the document type.
         */
        @Test
        void shouldReturnOkWithDocumentTypeWhenDocumentTypeExists() throws Exception {
            // given
            DocumentType documentType = aDocumentType().build();
            when(documentTypeService.getDocumentTypeById(documentType.getId())).thenReturn(Optional.of(documentType));

            // when
            String body = mockMvc.perform(get("/api/document-types/{id}", documentType.getId()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

            // then
            assertThat(objectMapper.readValue(body, CommonDTO.class))
                .extracting(CommonDTO::getId, CommonDTO::getName)
                .containsExactly(documentType.getId(), documentType.getName());
        }

        /**
         * Given that no document type has the id,
         * when {@code GET /api/document-types/{id}} is called,
         * then the response is {@code 404 Not Found}.
         */
        @Test
        void shouldReturnNotFoundWhenDocumentTypeDoesNotExist() throws Exception {
            // given
            Long id = randomId();
            when(documentTypeService.getDocumentTypeById(id)).thenReturn(Optional.empty());

            // when / then
            mockMvc.perform(get("/api/document-types/{id}", id))
                .andExpect(status().isNotFound());
        }
    }

    /**
     * Tests for {@link DocumentTypeResource#deletedocumentType(Long)}.
     */
    @Nested
    class DeleteDocumentType {

        /**
         * Given a document type id,
         * when {@code DELETE /api/document-types/{id}} is called,
         * then the document type is deleted and the response is {@code 204 No Content}.
         */
        @Test
        void shouldReturnNoContentAndDeleteDocumentType() throws Exception {
            // given
            Long id = randomId();

            // when / then
            mockMvc.perform(delete("/api/document-types/{id}", id))
                .andExpect(status().isNoContent());
            verify(documentTypeService).delete(id);
        }
    }
}
