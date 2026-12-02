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
import org.liber.domain.entities.Patient;
import org.liber.domain.entities.PatientDocument;
import org.liber.service.dto.PatientDTO;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;
import static org.liber.domain.entities.PatientDocumentHelper.aPatientDocument;
import static org.liber.domain.entities.PatientHelper.aPatient;

/**
 * Unit tests for {@link PatientConverter}.
 */
class PatientConverterTest {

    /**
     * Tests for {@link PatientConverter#convert(Patient)}.
     */
    @Nested
    class Convert {

        /**
         * Given a patient with every value and reference set,
         * when it is converted,
         * then the DTO has the patient's values and the ids of its birth place, address city, marital status, profession and scholarity.
         */
        @Test
        void shouldCopyValuesAndReferencedIdsWhenPatientIsComplete() {
            // given
            Patient patient = aPatient().build();

            // when
            PatientDTO result = PatientConverter.convert(patient);

            // then
            assertThat(result)
                .extracting(PatientDTO::getId, PatientDTO::getName, PatientDTO::getReceptionDate,
                    PatientDTO::getBirthDate, PatientDTO::getSex, PatientDTO::getMotherName,
                    PatientDTO::getFatherName, PatientDTO::isWorking, PatientDTO::getAddressStreet,
                    PatientDTO::getAddressNeighborhood, PatientDTO::getAddressNumber,
                    PatientDTO::getAddressComplement, PatientDTO::getAddressZip, PatientDTO::getBirthPlaceId,
                    PatientDTO::getAddressCityId, PatientDTO::getMaritalStatusId, PatientDTO::getProfessionId,
                    PatientDTO::getScholarityId)
                .containsExactly(patient.getId(), patient.getName(), patient.getReceptionDate(),
                    patient.getBirthDate(), patient.getSex(), patient.getMotherName(),
                    patient.getFatherName(), patient.getWorking(), patient.getAddressStreet(),
                    patient.getAddressNeighborhood(), patient.getAddressNumber(),
                    patient.getAddressComplement(), patient.getAddressZip(), patient.getBirthPlace().getId(),
                    patient.getAddressCity().getId(), patient.getMaritalStatus().getId(),
                    patient.getProfession().getId(), patient.getScholarity().getId());
        }

        /**
         * Given a patient with documents,
         * when it is converted,
         * then the DTO's documents map each document type id to the document's value.
         */
        @Test
        void shouldMapDocumentsByTypeIdWhenPatientHasDocuments() {
            // given
            Patient patient = aPatient().build();
            PatientDocument firstDocument = aPatientDocument().withPatient(patient).build();
            PatientDocument secondDocument = aPatientDocument().withPatient(patient).build();
            patient.getDocuments().add(firstDocument);
            patient.getDocuments().add(secondDocument);

            // when
            PatientDTO result = PatientConverter.convert(patient);

            // then
            assertThat(result.getDocuments()).containsOnly(
                entry(firstDocument.getDocument().getId(), firstDocument.getValue()),
                entry(secondDocument.getDocument().getId(), secondDocument.getValue()));
        }

        /**
         * Given a patient without documents,
         * when it is converted,
         * then the DTO's documents are an empty map.
         */
        @Test
        void shouldReturnEmptyDocumentsWhenPatientHasNoDocuments() {
            // given
            Patient patient = aPatient().build();

            // when
            PatientDTO result = PatientConverter.convert(patient);

            // then
            assertThat(result.getDocuments()).isEmpty();
        }

        /**
         * Given a patient without an address city,
         * when it is converted,
         * then the DTO has no address city id.
         */
        @Test
        void shouldReturnNullAddressCityIdWhenPatientHasNoAddressCity() {
            // given
            Patient patient = aPatient().withAddressCity(null).build();

            // when
            PatientDTO result = PatientConverter.convert(patient);

            // then
            assertThat(result.getAddressCityId()).isNull();
            assertThat(result.getId()).isEqualTo(patient.getId());
        }

        /**
         * Given a patient without a birth place,
         * when it is converted,
         * then the DTO has no birth place id.
         */
        @Test
        void shouldReturnNullBirthPlaceIdWhenPatientHasNoBirthPlace() {
            // given
            Patient patient = aPatient().withBirthPlace(null).build();

            // when
            PatientDTO result = PatientConverter.convert(patient);

            // then
            assertThat(result.getBirthPlaceId()).isNull();
            assertThat(result.getId()).isEqualTo(patient.getId());
        }
    }
}
