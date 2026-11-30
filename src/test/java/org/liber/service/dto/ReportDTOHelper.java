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

import org.liber.domain.enums.ReportStatus;
import org.liber.domain.enums.ReportType;

import java.time.LocalDate;

import static org.liber.RandomData.*;

/**
 * Test data helper for {@link ReportDTO}.
 */
public final class ReportDTOHelper {

    private ReportDTOHelper() {
    }

    /**
     * Creates a builder for a {@link ReportDTO} with a random id, title, content, patient id, author and creation date, type {@link ReportType#PSYCHOLOGICAL} and status {@link ReportStatus#PUBLISHED}.
     *
     * @return a builder with every property set
     */
    public static ReportDTOBuilder aReportDTO() {
        return new ReportDTOBuilder();
    }

    /**
     * Builder for {@link ReportDTO}. Create it with {@link #aReportDTO()}.
     */
    public static final class ReportDTOBuilder {

        private Long id = randomId();
        private ReportType type = ReportType.PSYCHOLOGICAL;
        private ReportStatus status = ReportStatus.PUBLISHED;
        private String title = randomString();
        private String content = "<p>" + randomString() + "</p>";
        private Long patientId = randomId();
        private Long authorId = randomId();
        private String authorFirstName = randomString();
        private String authorLastName = randomString();
        private LocalDate createdDate = randomPastDate();

        private ReportDTOBuilder() {
        }

        /**
         * Sets the id. Defaults to a random positive id.
         *
         * @param id the id
         * @return this builder
         */
        public ReportDTOBuilder withId(Long id) {
            this.id = id;
            return this;
        }

        /**
         * Sets the type. Defaults to {@link ReportType#PSYCHOLOGICAL}.
         *
         * @param type the type
         * @return this builder
         */
        public ReportDTOBuilder withType(ReportType type) {
            this.type = type;
            return this;
        }

        /**
         * Sets the status. Defaults to {@link ReportStatus#PUBLISHED}.
         *
         * @param status the status
         * @return this builder
         */
        public ReportDTOBuilder withStatus(ReportStatus status) {
            this.status = status;
            return this;
        }

        /**
         * Sets the title. Defaults to a random 12-letter lowercase string.
         *
         * @param title the title
         * @return this builder
         */
        public ReportDTOBuilder withTitle(String title) {
            this.title = title;
            return this;
        }

        /**
         * Sets the content. Defaults to a paragraph with random text.
         *
         * @param content the content
         * @return this builder
         */
        public ReportDTOBuilder withContent(String content) {
            this.content = content;
            return this;
        }

        /**
         * Sets the patientId. Defaults to a random positive id.
         *
         * @param patientId the patientId
         * @return this builder
         */
        public ReportDTOBuilder withPatientId(Long patientId) {
            this.patientId = patientId;
            return this;
        }

        /**
         * Sets the authorId. Defaults to a random positive id.
         *
         * @param authorId the authorId
         * @return this builder
         */
        public ReportDTOBuilder withAuthorId(Long authorId) {
            this.authorId = authorId;
            return this;
        }

        /**
         * Sets the authorFirstName. Defaults to a random 12-letter lowercase string.
         *
         * @param authorFirstName the authorFirstName
         * @return this builder
         */
        public ReportDTOBuilder withAuthorFirstName(String authorFirstName) {
            this.authorFirstName = authorFirstName;
            return this;
        }

        /**
         * Sets the authorLastName. Defaults to a random 12-letter lowercase string.
         *
         * @param authorLastName the authorLastName
         * @return this builder
         */
        public ReportDTOBuilder withAuthorLastName(String authorLastName) {
            this.authorLastName = authorLastName;
            return this;
        }

        /**
         * Sets the createdDate. Defaults to a random past date.
         *
         * @param createdDate the createdDate
         * @return this builder
         */
        public ReportDTOBuilder withCreatedDate(LocalDate createdDate) {
            this.createdDate = createdDate;
            return this;
        }

        /**
         * Builds a new {@link ReportDTO} on every call.
         *
         * @return a new instance with the builder's values
         */
        public ReportDTO build() {
            return ReportDTO.builder()
                .id(id)
                .type(type)
                .status(status)
                .title(title)
                .content(content)
                .patientId(patientId)
                .authorId(authorId)
                .authorFirstName(authorFirstName)
                .authorLastName(authorLastName)
                .createdDate(createdDate)
                .build();
        }
    }
}
