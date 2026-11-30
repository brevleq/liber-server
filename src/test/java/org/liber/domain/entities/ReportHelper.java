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

import org.liber.domain.enums.ReportStatus;
import org.liber.domain.enums.ReportType;

import java.time.Instant;

import static org.liber.RandomData.*;
import static org.liber.domain.entities.PatientHelper.aPatient;
import static org.liber.domain.entities.UserHelper.aUser;

/**
 * Test data helper for {@link Report}.
 */
public final class ReportHelper {

    private ReportHelper() {
    }

    /**
     * Creates a builder for a {@link Report} with a random id, title, content, audit values, patient and author, type {@link ReportType#PSYCHOLOGICAL} and status {@link ReportStatus#PUBLISHED}.
     *
     * @return a builder with every property set
     */
    public static ReportBuilder aReport() {
        return new ReportBuilder();
    }

    /**
     * Builder for {@link Report}. Create it with {@link #aReport()}.
     */
    public static final class ReportBuilder {

        private Long id = randomId();
        private ReportType type = ReportType.PSYCHOLOGICAL;
        private ReportStatus status = ReportStatus.PUBLISHED;
        private String title = randomString();
        private String content = "<p>" + randomString() + "</p>";
        private Patient patient = aPatient().build();
        private User author = aUser().build();
        private String createdBy = randomString();
        private Instant createdDate = randomPastInstant();
        private String lastModifiedBy = randomString();
        private Instant lastModifiedDate = randomPastInstant();

        private ReportBuilder() {
        }

        /**
         * Sets the id. Defaults to a random positive id.
         *
         * @param id the id
         * @return this builder
         */
        public ReportBuilder withId(Long id) {
            this.id = id;
            return this;
        }

        /**
         * Sets the type. Defaults to {@link ReportType#PSYCHOLOGICAL}.
         *
         * @param type the type
         * @return this builder
         */
        public ReportBuilder withType(ReportType type) {
            this.type = type;
            return this;
        }

        /**
         * Sets the status. Defaults to {@link ReportStatus#PUBLISHED}.
         *
         * @param status the status
         * @return this builder
         */
        public ReportBuilder withStatus(ReportStatus status) {
            this.status = status;
            return this;
        }

        /**
         * Sets the title. Defaults to a random 12-letter lowercase string.
         *
         * @param title the title
         * @return this builder
         */
        public ReportBuilder withTitle(String title) {
            this.title = title;
            return this;
        }

        /**
         * Sets the content. Defaults to a paragraph with random text.
         *
         * @param content the content
         * @return this builder
         */
        public ReportBuilder withContent(String content) {
            this.content = content;
            return this;
        }

        /**
         * Sets the patient. Defaults to a patient built with {@link PatientHelper#aPatient()}.
         *
         * @param patient the patient
         * @return this builder
         */
        public ReportBuilder withPatient(Patient patient) {
            this.patient = patient;
            return this;
        }

        /**
         * Sets the author. Defaults to a user built with {@link UserHelper#aUser()}.
         *
         * @param author the author
         * @return this builder
         */
        public ReportBuilder withAuthor(User author) {
            this.author = author;
            return this;
        }

        /**
         * Sets the createdBy. Defaults to a random 12-letter lowercase string.
         *
         * @param createdBy the createdBy
         * @return this builder
         */
        public ReportBuilder withCreatedBy(String createdBy) {
            this.createdBy = createdBy;
            return this;
        }

        /**
         * Sets the createdDate. Defaults to a random instant in the past year.
         *
         * @param createdDate the createdDate
         * @return this builder
         */
        public ReportBuilder withCreatedDate(Instant createdDate) {
            this.createdDate = createdDate;
            return this;
        }

        /**
         * Sets the lastModifiedBy. Defaults to a random 12-letter lowercase string.
         *
         * @param lastModifiedBy the lastModifiedBy
         * @return this builder
         */
        public ReportBuilder withLastModifiedBy(String lastModifiedBy) {
            this.lastModifiedBy = lastModifiedBy;
            return this;
        }

        /**
         * Sets the lastModifiedDate. Defaults to a random instant in the past year.
         *
         * @param lastModifiedDate the lastModifiedDate
         * @return this builder
         */
        public ReportBuilder withLastModifiedDate(Instant lastModifiedDate) {
            this.lastModifiedDate = lastModifiedDate;
            return this;
        }

        /**
         * Builds a new {@link Report} on every call.
         *
         * @return a new instance with the builder's values
         */
        public Report build() {
            Report report = new Report();
            report.setId(id);
            report.setType(type);
            report.setStatus(status);
            report.setTitle(title);
            report.setContent(content);
            report.setPatient(patient);
            report.setAuthor(author);
            report.setCreatedBy(createdBy);
            report.setCreatedDate(createdDate);
            report.setLastModifiedBy(lastModifiedBy);
            report.setLastModifiedDate(lastModifiedDate);
            return report;
        }
    }
}
