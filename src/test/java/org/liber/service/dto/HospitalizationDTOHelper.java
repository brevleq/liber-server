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

package org.liber.service.dto;

import java.time.LocalDate;

import static org.liber.RandomData.*;

/**
 * Test data helper for {@link HospitalizationDTO}.
 */
public final class HospitalizationDTOHelper {

    private HospitalizationDTOHelper() {
    }

    /**
     * Creates a builder for a {@link HospitalizationDTO} of a finished hospitalization: a random patient id and name, a random start date between 30 days and 10 years ago, an end date 1 to 29 days after it and a random release reason id and name.
     *
     * @return a builder with every property set
     */
    public static HospitalizationDTOBuilder aHospitalizationDTO() {
        return new HospitalizationDTOBuilder();
    }

    /**
     * Builder for {@link HospitalizationDTO}. Create it with {@link #aHospitalizationDTO()}.
     */
    public static final class HospitalizationDTOBuilder {

        private Long patientId = randomId();
        private LocalDate startDate = LocalDate.now().minusDays(randomInt(30, 3650));
        private LocalDate endDate = startDate.plusDays(randomInt(1, 29));
        private String name = randomString();
        private Long releaseReasonId = randomId();
        private String releaseReasonName = randomString();

        private HospitalizationDTOBuilder() {
        }

        /**
         * Sets the patientId. Defaults to a random positive id.
         *
         * @param patientId the patientId
         * @return this builder
         */
        public HospitalizationDTOBuilder withPatientId(Long patientId) {
            this.patientId = patientId;
            return this;
        }

        /**
         * Sets the startDate. Defaults to a random date between 30 days and 10 years ago.
         *
         * @param startDate the startDate
         * @return this builder
         */
        public HospitalizationDTOBuilder withStartDate(LocalDate startDate) {
            this.startDate = startDate;
            return this;
        }

        /**
         * Sets the endDate. Defaults to a date 1 to 29 days after the default start date.
         *
         * @param endDate the endDate
         * @return this builder
         */
        public HospitalizationDTOBuilder withEndDate(LocalDate endDate) {
            this.endDate = endDate;
            return this;
        }

        /**
         * Sets the name. Defaults to a random 12-letter lowercase string.
         *
         * @param name the name
         * @return this builder
         */
        public HospitalizationDTOBuilder withName(String name) {
            this.name = name;
            return this;
        }

        /**
         * Sets the releaseReasonId. Defaults to a random positive id.
         *
         * @param releaseReasonId the releaseReasonId
         * @return this builder
         */
        public HospitalizationDTOBuilder withReleaseReasonId(Long releaseReasonId) {
            this.releaseReasonId = releaseReasonId;
            return this;
        }

        /**
         * Sets the releaseReasonName. Defaults to a random 12-letter lowercase string.
         *
         * @param releaseReasonName the releaseReasonName
         * @return this builder
         */
        public HospitalizationDTOBuilder withReleaseReasonName(String releaseReasonName) {
            this.releaseReasonName = releaseReasonName;
            return this;
        }

        /**
         * Builds a new {@link HospitalizationDTO} on every call.
         *
         * @return a new instance with the builder's values
         */
        public HospitalizationDTO build() {
            return HospitalizationDTO.builder()
                .patientId(patientId)
                .startDate(startDate)
                .endDate(endDate)
                .name(name)
                .releaseReasonId(releaseReasonId)
                .releaseReasonName(releaseReasonName)
                .build();
        }
    }
}
