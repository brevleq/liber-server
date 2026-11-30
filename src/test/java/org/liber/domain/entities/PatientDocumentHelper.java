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

import static org.liber.RandomData.randomDigits;
import static org.liber.domain.entities.DocumentTypeHelper.aDocumentType;
import static org.liber.domain.entities.PatientHelper.aPatient;

/**
 * Test data helper for {@link PatientDocument}.
 */
public final class PatientDocumentHelper {

    private PatientDocumentHelper() {
    }

    /**
     * Creates a builder for a {@link PatientDocument} with a random patient, a random document type
     * and a random 11-digit value. The document is not added to the patient's documents.
     *
     * @return a builder with every property set
     */
    public static PatientDocumentBuilder aPatientDocument() {
        return new PatientDocumentBuilder();
    }

    /**
     * Builder for {@link PatientDocument}. Create it with {@link #aPatientDocument()}.
     */
    public static final class PatientDocumentBuilder {

        private Patient patient = aPatient().build();
        private DocumentType document = aDocumentType().build();
        private String value = randomDigits(11);

        private PatientDocumentBuilder() {
        }

        /**
         * Sets the patient. Defaults to a patient built with {@link PatientHelper#aPatient()}.
         *
         * @param patient the patient
         * @return this builder
         */
        public PatientDocumentBuilder withPatient(Patient patient) {
            this.patient = patient;
            return this;
        }

        /**
         * Sets the document. Defaults to a document type built with {@link DocumentTypeHelper#aDocumentType()}.
         *
         * @param document the document
         * @return this builder
         */
        public PatientDocumentBuilder withDocument(DocumentType document) {
            this.document = document;
            return this;
        }

        /**
         * Sets the value. Defaults to a random 11-digit string.
         *
         * @param value the value
         * @return this builder
         */
        public PatientDocumentBuilder withValue(String value) {
            this.value = value;
            return this;
        }

        /**
         * Builds a new {@link PatientDocument} on every call.
         *
         * @return a new instance with the builder's values
         */
        public PatientDocument build() {
            PatientDocument patientDocument = new PatientDocument();
            patientDocument.setPatient(patient);
            patientDocument.setDocument(document);
            patientDocument.setValue(value);
            return patientDocument;
        }
    }
}
