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

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import static org.liber.RandomData.*;

/**
 * Builds {@link PersistentAuditEvent} test data.
 */
public final class PersistentAuditEventHelper {

    private PersistentAuditEventHelper() {
    }

    /**
     * Starts a saved audit event with random values.
     *
     * @return a builder for a complete audit event
     */
    public static PersistentAuditEventBuilder aPersistentAuditEvent() {
        return new PersistentAuditEventBuilder();
    }

    /**
     * Builder for {@link PersistentAuditEvent}.
     */
    public static final class PersistentAuditEventBuilder {

        private Long id = randomId();
        private String principal = randomString();
        private Instant auditEventDate = randomPastInstant();
        private String auditEventType = "AUTHENTICATION_SUCCESS";
        private Map<String, String> data = new HashMap<>();

        private PersistentAuditEventBuilder() {
        }

        /**
         * @param id the id, or {@code null} for an event that isn't saved
         * @return this builder
         */
        public PersistentAuditEventBuilder withId(Long id) {
            this.id = id;
            return this;
        }

        /**
         * @param principal the login of the user the event belongs to
         * @return this builder
         */
        public PersistentAuditEventBuilder withPrincipal(String principal) {
            this.principal = principal;
            return this;
        }

        /**
         * @param auditEventDate when the event happened
         * @return this builder
         */
        public PersistentAuditEventBuilder withAuditEventDate(Instant auditEventDate) {
            this.auditEventDate = auditEventDate;
            return this;
        }

        /**
         * @param auditEventType the event type
         * @return this builder
         */
        public PersistentAuditEventBuilder withAuditEventType(String auditEventType) {
            this.auditEventType = auditEventType;
            return this;
        }

        /**
         * @param data the event data
         * @return this builder
         */
        public PersistentAuditEventBuilder withData(Map<String, String> data) {
            this.data = data;
            return this;
        }

        /**
         * @return a new audit event with the builder's values
         */
        public PersistentAuditEvent build() {
            PersistentAuditEvent event = new PersistentAuditEvent();
            event.setId(id);
            event.setPrincipal(principal);
            event.setAuditEventDate(auditEventDate);
            event.setAuditEventType(auditEventType);
            event.setData(data == null ? null : new HashMap<>(data));
            return event;
        }
    }
}
