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

package org.liber.service;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.liber.domain.entities.JusticeProblem;
import org.liber.domain.repository.JusticeProblemRepository;
import org.liber.service.dto.CommonDTO;
import org.liber.service.errors.BadRequestAlertException;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.Collections;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.liber.RandomData.randomId;
import static org.liber.RandomData.randomString;
import static org.liber.domain.entities.JusticeProblemHelper.aJusticeProblem;
import static org.liber.service.dto.CommonDTOHelper.aCommonDTO;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link JusticeProblemService}.
 */
@ExtendWith(MockitoExtension.class)
class JusticeProblemServiceTest {

    @Mock
    private JusticeProblemRepository repository;

    @InjectMocks
    private JusticeProblemService sut;

    /**
     * Tests for {@link JusticeProblemService#create(CommonDTO)}.
     */
    @Nested
    class Create {

        /**
         * Given a DTO whose name isn't used by another justice problem,
         * when a justice problem is created,
         * then a new justice problem with the DTO's name and no id (the DTO's id is ignored) is saved and returned.
         */
        @Test
        void shouldSaveJusticeProblemWithDtoNameWhenNameIsNotUsed() {
            // given
            CommonDTO dto = aCommonDTO().build();
            when(repository.findByName(dto.getName())).thenReturn(Optional.empty());
            when(repository.save(any(JusticeProblem.class))).then(returnsFirstArg());

            // when
            JusticeProblem result = sut.create(dto);

            // then
            assertThat(result)
                .extracting(JusticeProblem::getId, JusticeProblem::getName)
                .containsExactly(null, dto.getName());
            verify(repository).save(result);
        }

        /**
         * Given a DTO whose name is already used by another justice problem,
         * when a justice problem is created,
         * then a {@link BadRequestAlertException} with key {@code nameExists} is thrown
         * and nothing is saved.
         */
        @Test
        void shouldThrowBadRequestAlertExceptionWhenNameIsAlreadyUsed() {
            // given
            CommonDTO dto = aCommonDTO().build();
            JusticeProblem existing = aJusticeProblem().withName(dto.getName()).build();
            when(repository.findByName(dto.getName())).thenReturn(Optional.of(existing));

            // when / then
            assertThatThrownBy(() -> sut.create(dto))
                .isInstanceOf(BadRequestAlertException.class)
                .extracting("errorKey")
                .isEqualTo("nameExists");
            verify(repository, never()).save(any());
        }
    }

    /**
     * Tests for {@link JusticeProblemService#getAll(String, Pageable)}.
     */
    @Nested
    class GetAll {

        /**
         * Given a filter,
         * when justice problems are listed,
         * then the repository is searched with the filter wrapped in {@code %} and its page is returned.
         */
        @Test
        void shouldReturnJusticeProblemsMatchingFilterWhenFilterIsGiven() {
            // given
            String filter = randomString();
            Pageable pageable = PageRequest.of(0, 20);
            Page<JusticeProblem> page = new PageImpl<>(Collections.singletonList(aJusticeProblem().build()), pageable, 1);
            when(repository.findAllByName("%" + filter + "%", pageable)).thenReturn(page);

            // when
            Page<JusticeProblem> result = sut.getAll(filter, pageable);

            // then
            assertThat(result).isSameAs(page);
        }

        /**
         * Given no filter,
         * when justice problems are listed,
         * then the repository is searched with {@code %}, matching every justice problem.
         */
        @Test
        void shouldSearchAllJusticeProblemsWhenFilterIsNull() {
            // given
            Pageable pageable = PageRequest.of(0, 20);
            Page<JusticeProblem> page = Page.empty(pageable);
            when(repository.findAllByName("%", pageable)).thenReturn(page);

            // when
            Page<JusticeProblem> result = sut.getAll(null, pageable);

            // then
            assertThat(result).isSameAs(page);
        }
    }

    /**
     * Tests for {@link JusticeProblemService#getJusticeProblemById(Long)}.
     */
    @Nested
    class GetJusticeProblemById {

        /**
         * Given an existing justice problem,
         * when it is fetched by id,
         * then it is returned.
         */
        @Test
        void shouldReturnJusticeProblemWhenJusticeProblemExists() {
            // given
            JusticeProblem justiceProblem = aJusticeProblem().build();
            when(repository.findById(justiceProblem.getId())).thenReturn(Optional.of(justiceProblem));

            // when
            Optional<JusticeProblem> result = sut.getJusticeProblemById(justiceProblem.getId());

            // then
            assertThat(result).containsSame(justiceProblem);
        }

        /**
         * Given that no justice problem has the id,
         * when it is fetched by id,
         * then an empty result is returned.
         */
        @Test
        void shouldReturnEmptyWhenJusticeProblemDoesNotExist() {
            // given
            Long id = randomId();
            when(repository.findById(id)).thenReturn(Optional.empty());

            // when
            Optional<JusticeProblem> result = sut.getJusticeProblemById(id);

            // then
            assertThat(result).isEmpty();
        }
    }

    /**
     * Tests for {@link JusticeProblemService#delete(Long)}.
     */
    @Nested
    class Delete {

        /**
         * Given a justice problem id,
         * when the justice problem is deleted,
         * then the justice problem with that id is deleted.
         */
        @Test
        void shouldDeleteJusticeProblemById() {
            // given
            Long id = randomId();

            // when
            sut.delete(id);

            // then
            verify(repository).deleteById(id);
        }
    }
}
