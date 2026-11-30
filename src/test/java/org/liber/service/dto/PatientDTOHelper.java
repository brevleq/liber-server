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

import org.liber.domain.enums.Sex;

import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import static org.liber.RandomData.*;

/**
 * Test data helper for {@link PatientDTO}.
 */
public final class PatientDTOHelper {

    private PatientDTOHelper() {
    }

    /**
     * Creates a builder for a {@link PatientDTO} with a random id, names, dates and address,
     * random ids for the birth place, address city, marital status, scholarity and profession,
     * sex {@link Sex#MALE}, {@code working = true} and one document with a random type id and value.
     *
     * @return a builder with every property set
     */
    public static PatientDTOBuilder aPatientDTO() {
        return new PatientDTOBuilder();
    }

    /**
     * Builder for {@link PatientDTO}. Create it with {@link #aPatientDTO()}.
     */
    public static final class PatientDTOBuilder {

        private Long id = randomId();
        private String name = randomString();
        private Instant receptionDate = randomPastInstant();
        private Map<Long, String> documents = documentsWithOneEntry();
        private LocalDate birthDate = randomPastDate();
        private Sex sex = Sex.MALE;
        private Long birthPlaceId = randomId();
        private String motherName = randomString();
        private String fatherName = randomString();
        private Long maritalStatusId = randomId();
        private Long scholarityId = randomId();
        private Long professionId = randomId();
        private boolean working = true;
        private String addressStreet = randomString();
        private String addressNeighborhood = randomString();
        private String addressNumber = randomDigits(4);
        private String addressComplement = randomString();
        private String addressZip = randomDigits(8);
        private Long addressCityId = randomId();

        private PatientDTOBuilder() {
        }

        private static Map<Long, String> documentsWithOneEntry() {
            Map<Long, String> documents = new HashMap<>();
            documents.put(randomId(), randomDigits(11));
            return documents;
        }

        /**
         * Sets the id. Defaults to a random positive id.
         *
         * @param id the id
         * @return this builder
         */
        public PatientDTOBuilder withId(Long id) {
            this.id = id;
            return this;
        }

        /**
         * Sets the name. Defaults to a random 12-letter lowercase string.
         *
         * @param name the name
         * @return this builder
         */
        public PatientDTOBuilder withName(String name) {
            this.name = name;
            return this;
        }

        /**
         * Sets the receptionDate. Defaults to a random instant in the past year.
         *
         * @param receptionDate the receptionDate
         * @return this builder
         */
        public PatientDTOBuilder withReceptionDate(Instant receptionDate) {
            this.receptionDate = receptionDate;
            return this;
        }

        /**
         * Sets the documents. Defaults to one entry with a random document type id and a random 11-digit value.
         *
         * @param documents the documents
         * @return this builder
         */
        public PatientDTOBuilder withDocuments(Map<Long, String> documents) {
            this.documents = documents;
            return this;
        }

        /**
         * Sets the birthDate. Defaults to a random past date.
         *
         * @param birthDate the birthDate
         * @return this builder
         */
        public PatientDTOBuilder withBirthDate(LocalDate birthDate) {
            this.birthDate = birthDate;
            return this;
        }

        /**
         * Sets the sex. Defaults to {@link Sex#MALE}.
         *
         * @param sex the sex
         * @return this builder
         */
        public PatientDTOBuilder withSex(Sex sex) {
            this.sex = sex;
            return this;
        }

        /**
         * Sets the birthPlaceId. Defaults to a random positive id.
         *
         * @param birthPlaceId the birthPlaceId
         * @return this builder
         */
        public PatientDTOBuilder withBirthPlaceId(Long birthPlaceId) {
            this.birthPlaceId = birthPlaceId;
            return this;
        }

        /**
         * Sets the motherName. Defaults to a random 12-letter lowercase string.
         *
         * @param motherName the motherName
         * @return this builder
         */
        public PatientDTOBuilder withMotherName(String motherName) {
            this.motherName = motherName;
            return this;
        }

        /**
         * Sets the fatherName. Defaults to a random 12-letter lowercase string.
         *
         * @param fatherName the fatherName
         * @return this builder
         */
        public PatientDTOBuilder withFatherName(String fatherName) {
            this.fatherName = fatherName;
            return this;
        }

        /**
         * Sets the maritalStatusId. Defaults to a random positive id.
         *
         * @param maritalStatusId the maritalStatusId
         * @return this builder
         */
        public PatientDTOBuilder withMaritalStatusId(Long maritalStatusId) {
            this.maritalStatusId = maritalStatusId;
            return this;
        }

        /**
         * Sets the scholarityId. Defaults to a random positive id.
         *
         * @param scholarityId the scholarityId
         * @return this builder
         */
        public PatientDTOBuilder withScholarityId(Long scholarityId) {
            this.scholarityId = scholarityId;
            return this;
        }

        /**
         * Sets the professionId. Defaults to a random positive id.
         *
         * @param professionId the professionId
         * @return this builder
         */
        public PatientDTOBuilder withProfessionId(Long professionId) {
            this.professionId = professionId;
            return this;
        }

        /**
         * Sets the working. Defaults to {@code true}.
         *
         * @param working the working
         * @return this builder
         */
        public PatientDTOBuilder withWorking(boolean working) {
            this.working = working;
            return this;
        }

        /**
         * Sets the addressStreet. Defaults to a random 12-letter lowercase string.
         *
         * @param addressStreet the addressStreet
         * @return this builder
         */
        public PatientDTOBuilder withAddressStreet(String addressStreet) {
            this.addressStreet = addressStreet;
            return this;
        }

        /**
         * Sets the addressNeighborhood. Defaults to a random 12-letter lowercase string.
         *
         * @param addressNeighborhood the addressNeighborhood
         * @return this builder
         */
        public PatientDTOBuilder withAddressNeighborhood(String addressNeighborhood) {
            this.addressNeighborhood = addressNeighborhood;
            return this;
        }

        /**
         * Sets the addressNumber. Defaults to a random 4-digit string.
         *
         * @param addressNumber the addressNumber
         * @return this builder
         */
        public PatientDTOBuilder withAddressNumber(String addressNumber) {
            this.addressNumber = addressNumber;
            return this;
        }

        /**
         * Sets the addressComplement. Defaults to a random 12-letter lowercase string.
         *
         * @param addressComplement the addressComplement
         * @return this builder
         */
        public PatientDTOBuilder withAddressComplement(String addressComplement) {
            this.addressComplement = addressComplement;
            return this;
        }

        /**
         * Sets the addressZip. Defaults to a random 8-digit string.
         *
         * @param addressZip the addressZip
         * @return this builder
         */
        public PatientDTOBuilder withAddressZip(String addressZip) {
            this.addressZip = addressZip;
            return this;
        }

        /**
         * Sets the addressCityId. Defaults to a random positive id.
         *
         * @param addressCityId the addressCityId
         * @return this builder
         */
        public PatientDTOBuilder withAddressCityId(Long addressCityId) {
            this.addressCityId = addressCityId;
            return this;
        }

        /**
         * Builds a new {@link PatientDTO} on every call. The documents are copied into a new mutable map.
         *
         * @return a new instance with the builder's values
         */
        public PatientDTO build() {
            return PatientDTO.builder()
                .id(id)
                .name(name)
                .receptionDate(receptionDate)
                .documents(documents == null ? null : new HashMap<>(documents))
                .birthDate(birthDate)
                .sex(sex)
                .birthPlaceId(birthPlaceId)
                .motherName(motherName)
                .fatherName(fatherName)
                .maritalStatusId(maritalStatusId)
                .scholarityId(scholarityId)
                .professionId(professionId)
                .working(working)
                .addressStreet(addressStreet)
                .addressNeighborhood(addressNeighborhood)
                .addressNumber(addressNumber)
                .addressComplement(addressComplement)
                .addressZip(addressZip)
                .addressCityId(addressCityId)
                .build();
        }
    }
}
