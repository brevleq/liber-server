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

package org.liber.domain.entities;

import java.time.LocalDate;

import static org.liber.RandomData.randomInt;
import static org.liber.domain.entities.PatientHelper.aPatient;
import static org.liber.domain.entities.ReleaseReasonHelper.aReleaseReason;

/**
 * Test data helper for {@link Hospitalization}.
 */
public final class HospitalizationHelper {

    private HospitalizationHelper() {
    }

    /**
     * Creates a builder for a {@link Hospitalization} that is finished: a random patient, a random start date between 30 days and 10 years ago, an end date 1 to 29 days after it and a random release reason.
     *
     * @return a builder with every property set
     */
    public static HospitalizationBuilder aHospitalization() {
        return new HospitalizationBuilder();
    }

    /**
     * Creates a builder for a {@link Hospitalization} that is still going on: like {@link #aHospitalization()},
     * but without end date and release reason.
     *
     * @return a builder with no end date and no release reason
     */
    public static HospitalizationBuilder aCurrentHospitalization() {
        return aHospitalization().withEndDate(null).withReleaseReason(null);
    }

    /**
     * Builder for {@link Hospitalization}. Create it with {@link #aHospitalization()}.
     */
    public static final class HospitalizationBuilder {

        private Patient patient = aPatient().build();
        private LocalDate startDate = LocalDate.now().minusDays(randomInt(30, 3650));
        private LocalDate endDate = startDate.plusDays(randomInt(1, 29));
        private ReleaseReason releaseReason = aReleaseReason().build();

        private HospitalizationBuilder() {
        }

        /**
         * Sets the patient. Defaults to a patient built with {@link PatientHelper#aPatient()}.
         *
         * @param patient the patient
         * @return this builder
         */
        public HospitalizationBuilder withPatient(Patient patient) {
            this.patient = patient;
            return this;
        }

        /**
         * Sets the startDate. Defaults to a random date between 30 days and 10 years ago.
         *
         * @param startDate the startDate
         * @return this builder
         */
        public HospitalizationBuilder withStartDate(LocalDate startDate) {
            this.startDate = startDate;
            return this;
        }

        /**
         * Sets the endDate. Defaults to a date 1 to 29 days after the default start date.
         *
         * @param endDate the endDate
         * @return this builder
         */
        public HospitalizationBuilder withEndDate(LocalDate endDate) {
            this.endDate = endDate;
            return this;
        }

        /**
         * Sets the releaseReason. Defaults to a release reason built with {@link ReleaseReasonHelper#aReleaseReason()}.
         *
         * @param releaseReason the releaseReason
         * @return this builder
         */
        public HospitalizationBuilder withReleaseReason(ReleaseReason releaseReason) {
            this.releaseReason = releaseReason;
            return this;
        }

        /**
         * Builds a new {@link Hospitalization} on every call.
         *
         * @return a new instance with the builder's values
         */
        public Hospitalization build() {
            Hospitalization hospitalization = new Hospitalization();
            hospitalization.setPatient(patient);
            hospitalization.setStartDate(startDate);
            hospitalization.setEndDate(endDate);
            hospitalization.setReleaseReason(releaseReason);
            return hospitalization;
        }
    }
}
