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
import org.liber.domain.entities.City;
import org.liber.domain.repository.CityRepository;
import org.liber.service.dto.CommonDTO;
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
import static org.assertj.core.api.Assertions.tuple;
import static org.liber.RandomData.randomId;
import static org.liber.RandomData.randomString;
import static org.liber.domain.entities.CityHelper.aCity;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link CityService}.
 */
@ExtendWith(MockitoExtension.class)
class CityServiceTest {

    @Mock
    private CityRepository repository;

    @InjectMocks
    private CityService sut;

    /**
     * Tests for {@link CityService#getAll(String, Pageable)}.
     */
    @Nested
    class GetAll {

        /**
         * Given a filter,
         * when cities are listed,
         * then the repository is searched with the filter wrapped in {@code %} and each city is returned with its id
         * and a name in the format {@code "<city>, <state abbreviation> - <country>"}.
         */
        @Test
        void shouldReturnCitiesWithStateAndCountryInNameWhenFilterIsGiven() {
            // given
            String filter = randomString();
            Pageable pageable = PageRequest.of(0, 20);
            City city = aCity().build();
            when(repository.findAllByName("%" + filter + "%", pageable))
                .thenReturn(new PageImpl<>(Collections.singletonList(city), pageable, 1));

            // when
            Page<CommonDTO> result = sut.getAll(filter, pageable);

            // then
            assertThat(result.getContent())
                .extracting(CommonDTO::getId, CommonDTO::getName)
                .containsExactly(tuple(city.getId(), city.getName() + ", " + city.getState().getAbbreviation()
                    + " - " + city.getState().getCountry().getName()));
        }

        /**
         * Given no filter,
         * when cities are listed,
         * then the repository is searched with {@code %}, matching every city.
         */
        @Test
        void shouldSearchAllCitiesWhenFilterIsNull() {
            // given
            Pageable pageable = PageRequest.of(0, 20);
            when(repository.findAllByName("%", pageable)).thenReturn(Page.empty(pageable));

            // when
            Page<CommonDTO> result = sut.getAll(null, pageable);

            // then
            assertThat(result.getContent()).isEmpty();
            verify(repository).findAllByName("%", pageable);
        }
    }

    /**
     * Tests for {@link CityService#getCityById(Long)}.
     */
    @Nested
    class GetCityById {

        /**
         * Given an existing city,
         * when it is fetched by id,
         * then it is returned with its id and a name in the format
         * {@code "<city>, <state abbreviation> - <country>"}.
         */
        @Test
        void shouldReturnCityWithStateAndCountryInNameWhenCityExists() {
            // given
            City city = aCity().build();
            when(repository.findById(city.getId())).thenReturn(Optional.of(city));

            // when
            Optional<CommonDTO> result = sut.getCityById(city.getId());

            // then
            assertThat(result).hasValueSatisfying(dto -> assertThat(dto)
                .extracting(CommonDTO::getId, CommonDTO::getName)
                .containsExactly(city.getId(), city.getName() + ", " + city.getState().getAbbreviation()
                    + " - " + city.getState().getCountry().getName()));
        }

        /**
         * Given that no city has the id,
         * when it is fetched by id,
         * then an empty result is returned.
         */
        @Test
        void shouldReturnEmptyWhenCityDoesNotExist() {
            // given
            Long id = randomId();
            when(repository.findById(id)).thenReturn(Optional.empty());

            // when
            Optional<CommonDTO> result = sut.getCityById(id);

            // then
            assertThat(result).isEmpty();
        }
    }
}
