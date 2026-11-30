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

import org.liber.domain.enums.Sex;

import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

import static org.liber.RandomData.*;
import static org.liber.domain.entities.CityHelper.aCity;
import static org.liber.domain.entities.MaritalStatusHelper.aMaritalStatus;
import static org.liber.domain.entities.ProfessionHelper.aProfession;
import static org.liber.domain.entities.ScholarityHelper.aScholarity;

/**
 * Test data helper for the {@link Patient} entity.
 */
public final class PatientHelper {

    private PatientHelper() {
    }

    /**
     * Creates a builder for a {@link Patient} with a random id, names, dates and address,
     * random birth place, address city, marital status, scholarity and profession,
     * sex {@link Sex#MALE}, {@code working = true} and no documents.
     *
     * @return a builder with every property set
     */
    public static PatientBuilder aPatient() {
        return new PatientBuilder();
    }

    /**
     * Builder for {@link Patient}. Create it with {@link #aPatient()}.
     */
    public static final class PatientBuilder {

        private Long id = randomId();
        private String name = randomString();
        private Instant receptionDate = randomPastInstant();
        private LocalDate birthDate = randomPastDate();
        private Sex sex = Sex.MALE;
        private City birthPlace = aCity().build();
        private String motherName = randomString();
        private String fatherName = randomString();
        private MaritalStatus maritalStatus = aMaritalStatus().build();
        private Scholarity scholarity = aScholarity().build();
        private Profession profession = aProfession().build();
        private Boolean working = true;
        private String addressStreet = randomString();
        private String addressNeighborhood = randomString();
        private String addressNumber = randomDigits(4);
        private String addressComplement = randomString();
        private String addressZip = randomDigits(8);
        private City addressCity = aCity().build();
        private Set<PatientDocument> documents = new HashSet<>();

        private PatientBuilder() {
        }

        /**
         * Sets the id. Defaults to a random positive id.
         *
         * @param id the id
         * @return this builder
         */
        public PatientBuilder withId(Long id) {
            this.id = id;
            return this;
        }

        /**
         * Sets the name. Defaults to a random 12-letter lowercase string.
         *
         * @param name the name
         * @return this builder
         */
        public PatientBuilder withName(String name) {
            this.name = name;
            return this;
        }

        /**
         * Sets the receptionDate. Defaults to a random instant in the past year.
         *
         * @param receptionDate the receptionDate
         * @return this builder
         */
        public PatientBuilder withReceptionDate(Instant receptionDate) {
            this.receptionDate = receptionDate;
            return this;
        }

        /**
         * Sets the birthDate. Defaults to a random past date.
         *
         * @param birthDate the birthDate
         * @return this builder
         */
        public PatientBuilder withBirthDate(LocalDate birthDate) {
            this.birthDate = birthDate;
            return this;
        }

        /**
         * Sets the sex. Defaults to {@link Sex#MALE}.
         *
         * @param sex the sex
         * @return this builder
         */
        public PatientBuilder withSex(Sex sex) {
            this.sex = sex;
            return this;
        }

        /**
         * Sets the birthPlace. Defaults to a city built with {@link CityHelper#aCity()}.
         *
         * @param birthPlace the birthPlace
         * @return this builder
         */
        public PatientBuilder withBirthPlace(City birthPlace) {
            this.birthPlace = birthPlace;
            return this;
        }

        /**
         * Sets the motherName. Defaults to a random 12-letter lowercase string.
         *
         * @param motherName the motherName
         * @return this builder
         */
        public PatientBuilder withMotherName(String motherName) {
            this.motherName = motherName;
            return this;
        }

        /**
         * Sets the fatherName. Defaults to a random 12-letter lowercase string.
         *
         * @param fatherName the fatherName
         * @return this builder
         */
        public PatientBuilder withFatherName(String fatherName) {
            this.fatherName = fatherName;
            return this;
        }

        /**
         * Sets the maritalStatus. Defaults to a marital status built with {@link MaritalStatusHelper#aMaritalStatus()}.
         *
         * @param maritalStatus the maritalStatus
         * @return this builder
         */
        public PatientBuilder withMaritalStatus(MaritalStatus maritalStatus) {
            this.maritalStatus = maritalStatus;
            return this;
        }

        /**
         * Sets the scholarity. Defaults to a scholarity built with {@link ScholarityHelper#aScholarity()}.
         *
         * @param scholarity the scholarity
         * @return this builder
         */
        public PatientBuilder withScholarity(Scholarity scholarity) {
            this.scholarity = scholarity;
            return this;
        }

        /**
         * Sets the profession. Defaults to a profession built with {@link ProfessionHelper#aProfession()}.
         *
         * @param profession the profession
         * @return this builder
         */
        public PatientBuilder withProfession(Profession profession) {
            this.profession = profession;
            return this;
        }

        /**
         * Sets the working. Defaults to {@code true}.
         *
         * @param working the working
         * @return this builder
         */
        public PatientBuilder withWorking(Boolean working) {
            this.working = working;
            return this;
        }

        /**
         * Sets the addressStreet. Defaults to a random 12-letter lowercase string.
         *
         * @param addressStreet the addressStreet
         * @return this builder
         */
        public PatientBuilder withAddressStreet(String addressStreet) {
            this.addressStreet = addressStreet;
            return this;
        }

        /**
         * Sets the addressNeighborhood. Defaults to a random 12-letter lowercase string.
         *
         * @param addressNeighborhood the addressNeighborhood
         * @return this builder
         */
        public PatientBuilder withAddressNeighborhood(String addressNeighborhood) {
            this.addressNeighborhood = addressNeighborhood;
            return this;
        }

        /**
         * Sets the addressNumber. Defaults to a random 4-digit string.
         *
         * @param addressNumber the addressNumber
         * @return this builder
         */
        public PatientBuilder withAddressNumber(String addressNumber) {
            this.addressNumber = addressNumber;
            return this;
        }

        /**
         * Sets the addressComplement. Defaults to a random 12-letter lowercase string.
         *
         * @param addressComplement the addressComplement
         * @return this builder
         */
        public PatientBuilder withAddressComplement(String addressComplement) {
            this.addressComplement = addressComplement;
            return this;
        }

        /**
         * Sets the addressZip. Defaults to a random 8-digit string.
         *
         * @param addressZip the addressZip
         * @return this builder
         */
        public PatientBuilder withAddressZip(String addressZip) {
            this.addressZip = addressZip;
            return this;
        }

        /**
         * Sets the addressCity. Defaults to a city built with {@link CityHelper#aCity()}.
         *
         * @param addressCity the addressCity
         * @return this builder
         */
        public PatientBuilder withAddressCity(City addressCity) {
            this.addressCity = addressCity;
            return this;
        }

        /**
         * Sets the documents. Defaults to an empty set (a document needs its patient, so documents are added by the test).
         *
         * @param documents the documents
         * @return this builder
         */
        public PatientBuilder withDocuments(Set<PatientDocument> documents) {
            this.documents = documents;
            return this;
        }

        /**
         * Builds a new {@link Patient} on every call. The documents are copied into a new mutable set.
         *
         * @return a new instance with the builder's values
         */
        public Patient build() {
            Patient patient = new Patient();
            patient.setId(id);
            patient.setName(name);
            patient.setReceptionDate(receptionDate);
            patient.setBirthDate(birthDate);
            patient.setSex(sex);
            patient.setBirthPlace(birthPlace);
            patient.setMotherName(motherName);
            patient.setFatherName(fatherName);
            patient.setMaritalStatus(maritalStatus);
            patient.setScholarity(scholarity);
            patient.setProfession(profession);
            patient.setWorking(working);
            patient.setAddressStreet(addressStreet);
            patient.setAddressNeighborhood(addressNeighborhood);
            patient.setAddressNumber(addressNumber);
            patient.setAddressComplement(addressComplement);
            patient.setAddressZip(addressZip);
            patient.setAddressCity(addressCity);
            patient.setDocuments(documents == null ? null : new HashSet<>(documents));
            return patient;
        }
    }
}
