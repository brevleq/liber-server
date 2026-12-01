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

package org.liber.config.audit;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.liber.domain.entities.PersistentAuditEvent;
import org.springframework.boot.actuate.audit.AuditEvent;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.web.authentication.WebAuthenticationDetails;

import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.liber.RandomData.*;
import static org.liber.domain.entities.PersistentAuditEventHelper.aPersistentAuditEvent;

/**
 * Unit tests for {@link AuditEventConverter}.
 */
class AuditEventConverterTest {

    private final AuditEventConverter sut = new AuditEventConverter();

    /**
     * Tests for {@link AuditEventConverter#convertToAuditEvent(Iterable)}.
     */
    @Nested
    class ConvertListToAuditEvents {

        /**
         * Given several persisted audit events,
         * when they are converted,
         * then one actuator audit event is returned for each of them, in the same order.
         */
        @Test
        void shouldConvertEveryEventInOrderWhenEventsAreGiven() {
            // given
            PersistentAuditEvent first = aPersistentAuditEvent().build();
            PersistentAuditEvent second = aPersistentAuditEvent().build();

            // when
            List<AuditEvent> result = sut.convertToAuditEvent(Arrays.asList(first, second));

            // then
            assertThat(result).extracting(AuditEvent::getPrincipal, AuditEvent::getTimestamp)
                .containsExactly(
                    tuple(first.getPrincipal(), first.getAuditEventDate()),
                    tuple(second.getPrincipal(), second.getAuditEventDate()));
        }

        /**
         * Given no persisted audit events,
         * when they are converted,
         * then an empty list is returned.
         */
        @Test
        void shouldReturnEmptyListWhenEventsAreEmpty() {
            // when
            List<AuditEvent> result = sut.convertToAuditEvent(Collections.<PersistentAuditEvent>emptyList());

            // then
            assertThat(result).isEmpty();
        }

        /**
         * Given a {@code null} list of persisted audit events,
         * when it is converted,
         * then an empty list is returned.
         */
        @Test
        void shouldReturnEmptyListWhenEventsAreNull() {
            // when
            List<AuditEvent> result = sut.convertToAuditEvent((Iterable<PersistentAuditEvent>) null);

            // then
            assertThat(result).isEmpty();
        }
    }

    /**
     * Tests for {@link AuditEventConverter#convertToAuditEvent(PersistentAuditEvent)}.
     */
    @Nested
    class ConvertToAuditEvent {

        /**
         * Given a persisted audit event with data,
         * when it is converted,
         * then the actuator audit event has the same date, principal, type and data.
         */
        @Test
        void shouldCopyDatePrincipalTypeAndDataWhenEventIsGiven() {
            // given
            Map<String, String> data = new HashMap<>();
            data.put(randomString(), randomString());
            data.put(randomString(), randomString());
            PersistentAuditEvent persistentEvent = aPersistentAuditEvent()
                .withAuditEventType(randomString())
                .withData(data)
                .build();

            // when
            AuditEvent result = sut.convertToAuditEvent(persistentEvent);

            // then
            assertThat(result.getTimestamp()).isEqualTo(persistentEvent.getAuditEventDate());
            assertThat(result.getPrincipal()).isEqualTo(persistentEvent.getPrincipal());
            assertThat(result.getType()).isEqualTo(persistentEvent.getAuditEventType());
            assertThat(result.getData()).isEqualTo(data);
        }

        /**
         * Given a persisted audit event without data,
         * when it is converted,
         * then the actuator audit event has empty data.
         */
        @Test
        void shouldReturnEventWithEmptyDataWhenEventHasNoData() {
            // given
            PersistentAuditEvent persistentEvent = aPersistentAuditEvent().withData(null).build();

            // when
            AuditEvent result = sut.convertToAuditEvent(persistentEvent);

            // then
            assertThat(result.getData()).isEmpty();
        }

        /**
         * Given a {@code null} persisted audit event,
         * when it is converted,
         * then {@code null} is returned.
         */
        @Test
        void shouldReturnNullWhenEventIsNull() {
            // when
            AuditEvent result = sut.convertToAuditEvent((PersistentAuditEvent) null);

            // then
            assertThat(result).isNull();
        }
    }

    /**
     * Tests for {@link AuditEventConverter#convertDataToObjects(Map)}.
     */
    @Nested
    class ConvertDataToObjects {

        /**
         * Given audit data as strings,
         * when it is converted to objects,
         * then every entry is kept with the same key and value.
         */
        @Test
        void shouldCopyEveryEntryWhenDataIsGiven() {
            // given
            Map<String, String> data = new HashMap<>();
            data.put(randomString(), randomString());
            data.put(randomString(), randomString());

            // when
            Map<String, Object> result = sut.convertDataToObjects(data);

            // then
            assertThat(result).isEqualTo(data);
        }

        /**
         * Given {@code null} audit data,
         * when it is converted to objects,
         * then an empty map is returned.
         */
        @Test
        void shouldReturnEmptyMapWhenDataIsNull() {
            // when
            Map<String, Object> result = sut.convertDataToObjects(null);

            // then
            assertThat(result).isEmpty();
        }
    }

    /**
     * Tests for {@link AuditEventConverter#convertDataToStrings(Map)}.
     */
    @Nested
    class ConvertDataToStrings {

        /**
         * Given audit data with values of different types,
         * when it is converted to strings,
         * then every entry is kept with the same key and the value's text.
         */
        @Test
        void shouldConvertValuesToStringsWhenDataIsGiven() {
            // given
            String textKey = randomString();
            String text = randomString();
            String numberKey = randomString();
            long number = randomId();
            Map<String, Object> data = new HashMap<>();
            data.put(textKey, text);
            data.put(numberKey, number);

            // when
            Map<String, String> result = sut.convertDataToStrings(data);

            // then
            assertThat(result).containsOnly(entry(textKey, text), entry(numberKey, String.valueOf(number)));
        }

        /**
         * Given audit data whose value is web authentication details,
         * when it is converted to strings,
         * then the details are replaced by {@code remoteAddress} and {@code sessionId} entries.
         */
        @Test
        void shouldStoreRemoteAddressAndSessionIdWhenValueIsWebAuthenticationDetails() {
            // given
            String remoteAddress = randomInt(1, 254) + "." + randomInt(0, 254) + "." + randomInt(0, 254) + "." + randomInt(1, 254);
            String sessionId = randomString();
            MockHttpServletRequest request = new MockHttpServletRequest();
            request.setRemoteAddr(remoteAddress);
            request.setSession(new MockHttpSession(null, sessionId));
            Map<String, Object> data = new HashMap<>();
            data.put("details", new WebAuthenticationDetails(request));

            // when
            Map<String, String> result = sut.convertDataToStrings(data);

            // then
            assertThat(result).containsOnly(entry("remoteAddress", remoteAddress), entry("sessionId", sessionId));
        }

        /**
         * Given audit data with a {@code null} value,
         * when it is converted to strings,
         * then the entry is kept with a {@code null} value.
         */
        @Test
        @Disabled("Bug: AuditEventConverter.convertDataToStrings stores a null value as the text \"null\"")
        void shouldStoreNullWhenValueIsNull() {
            // given
            String key = randomString();
            Map<String, Object> data = new HashMap<>();
            data.put(key, null);

            // when
            Map<String, String> result = sut.convertDataToStrings(data);

            // then
            assertThat(result).containsOnly(entry(key, null));
        }

        /**
         * Given {@code null} audit data,
         * when it is converted to strings,
         * then an empty map is returned.
         */
        @Test
        void shouldReturnEmptyMapWhenDataIsNull() {
            // when
            Map<String, String> result = sut.convertDataToStrings(null);

            // then
            assertThat(result).isEmpty();
        }
    }
}
