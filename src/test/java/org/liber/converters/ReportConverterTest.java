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

package org.liber.converters;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.liber.domain.entities.Report;
import org.liber.service.dto.ReportDTO;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.liber.RandomData.randomPastDate;
import static org.liber.domain.entities.ReportHelper.aReport;

/**
 * Unit tests for {@link ReportConverter}.
 */
class ReportConverterTest {

    /**
     * Tests for {@link ReportConverter#convert(Report)}.
     */
    @Nested
    class Convert {

        /**
         * Given a report with every value set,
         * when it is converted,
         * then the DTO has the report's values, the patient's id and the author's id, first name and last name.
         */
        @Test
        void shouldCopyValuesAuthorAndPatientIdWhenReportIsComplete() {
            // given
            Report report = aReport().build();

            // when
            ReportDTO result = ReportConverter.convert(report);

            // then
            assertThat(result)
                .extracting(ReportDTO::getId, ReportDTO::getTitle, ReportDTO::getContent, ReportDTO::getType,
                    ReportDTO::getStatus, ReportDTO::getPatientId, ReportDTO::getAuthorId,
                    ReportDTO::getAuthorFirstName, ReportDTO::getAuthorLastName)
                .containsExactly(report.getId(), report.getTitle(), report.getContent(), report.getType(),
                    report.getStatus(), report.getPatient().getId(), report.getAuthor().getId(),
                    report.getAuthor().getFirstName(), report.getAuthor().getLastName());
        }

        /**
         * Given a report created at an instant,
         * when it is converted,
         * then the DTO's creation date is that instant's date in the system time zone.
         */
        @Test
        void shouldConvertCreatedDateToLocalDateInSystemTimeZone() {
            // given
            LocalDate creationDay = randomPastDate();
            Instant createdAt = creationDay.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant();
            Report report = aReport().withCreatedDate(createdAt).build();

            // when
            ReportDTO result = ReportConverter.convert(report);

            // then
            assertThat(result.getCreatedDate()).isEqualTo(creationDay);
        }
    }
}
