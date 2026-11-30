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
import org.liber.domain.entities.Hospitalization;
import org.liber.service.dto.HospitalizationDTO;

import static org.assertj.core.api.Assertions.assertThat;
import static org.liber.domain.entities.HospitalizationHelper.aCurrentHospitalization;
import static org.liber.domain.entities.HospitalizationHelper.aHospitalization;

/**
 * Unit tests for {@link HospitalizationConverter}.
 */
class HospitalizationConverterTest {

    /**
     * Tests for {@link HospitalizationConverter#convert(Hospitalization)}.
     */
    @Nested
    class Convert {

        /**
         * Given a finished hospitalization,
         * when it is converted,
         * then the DTO has the patient's id and name, the start and end dates and the release reason's id and name.
         */
        @Test
        void shouldCopyDatesPatientAndReleaseReasonWhenHospitalizationIsFinished() {
            // given
            Hospitalization hospitalization = aHospitalization().build();

            // when
            HospitalizationDTO result = HospitalizationConverter.convert(hospitalization);

            // then
            assertThat(result)
                .extracting(HospitalizationDTO::getPatientId, HospitalizationDTO::getName,
                    HospitalizationDTO::getStartDate, HospitalizationDTO::getEndDate,
                    HospitalizationDTO::getReleaseReasonId, HospitalizationDTO::getReleaseReasonName)
                .containsExactly(hospitalization.getPatient().getId(), hospitalization.getPatient().getName(),
                    hospitalization.getStartDate(), hospitalization.getEndDate(),
                    hospitalization.getReleaseReason().getId(), hospitalization.getReleaseReason().getName());
        }

        /**
         * Given a hospitalization that is still going on,
         * when it is converted,
         * then the DTO has the patient and start date, and no end date or release reason.
         */
        @Test
        void shouldLeaveReleaseReasonEmptyWhenHospitalizationIsCurrent() {
            // given
            Hospitalization hospitalization = aCurrentHospitalization().build();

            // when
            HospitalizationDTO result = HospitalizationConverter.convert(hospitalization);

            // then
            assertThat(result)
                .extracting(HospitalizationDTO::getPatientId, HospitalizationDTO::getName,
                    HospitalizationDTO::getStartDate, HospitalizationDTO::getEndDate,
                    HospitalizationDTO::getReleaseReasonId, HospitalizationDTO::getReleaseReasonName)
                .containsExactly(hospitalization.getPatient().getId(), hospitalization.getPatient().getName(),
                    hospitalization.getStartDate(), null, null, null);
        }
    }
}
