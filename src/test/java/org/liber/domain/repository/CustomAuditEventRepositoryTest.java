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

package org.liber.domain.repository;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.liber.config.Constants;
import org.liber.config.audit.AuditEventConverter;
import org.liber.domain.entities.PersistentAuditEvent;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.actuate.audit.AuditEvent;

import java.time.Instant;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;
import static org.liber.RandomData.*;
import static org.liber.domain.entities.PersistentAuditEventHelper.aPersistentAuditEvent;
import static org.liber.domain.repository.CustomAuditEventRepository.EVENT_DATA_COLUMN_MAX_LENGTH;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link CustomAuditEventRepository}.
 */
@ExtendWith(MockitoExtension.class)
class CustomAuditEventRepositoryTest {

    @Mock
    private PersistenceAuditEventRepository persistenceAuditEventRepository;
    @Mock
    private AuditEventConverter auditEventConverter;

    @InjectMocks
    private CustomAuditEventRepository sut;

    /**
     * Tests for {@link CustomAuditEventRepository#find(String, Instant, String)}.
     */
    @Nested
    class Find {

        /**
         * Given stored audit events of a principal and type after a date,
         * when audit events are searched with that principal, date and type,
         * then the matching events are returned converted to actuator audit events.
         */
        @Test
        void shouldReturnConvertedEventsWhenEventsMatchPrincipalDateAndType() {
            // given
            String principal = randomString();
            Instant after = randomPastInstant();
            String type = randomString();
            List<PersistentAuditEvent> persistentEvents = Collections.singletonList(
                aPersistentAuditEvent().withPrincipal(principal).withAuditEventType(type).build());
            List<AuditEvent> events = Collections.singletonList(
                new AuditEvent(after.plusSeconds(randomInt(1, 1000)), principal, type, Collections.emptyMap()));
            when(persistenceAuditEventRepository.findByPrincipalAndAuditEventDateAfterAndAuditEventType(principal, after, type))
                .thenReturn(persistentEvents);
            when(auditEventConverter.convertToAuditEvent(persistentEvents)).thenReturn(events);

            // when
            List<AuditEvent> result = sut.find(principal, after, type);

            // then
            assertThat(result).isSameAs(events);
        }
    }

    /**
     * Tests for {@link CustomAuditEventRepository#add(AuditEvent)}.
     */
    @Nested
    class Add {

        /**
         * Given an audit event of an authenticated user,
         * when it is added,
         * then it is saved with the same principal, type and date and its data converted to strings.
         */
        @Test
        void shouldSavePrincipalTypeDateAndDataWhenEventIsFromAuthenticatedUser() {
            // given
            Map<String, Object> data = Collections.singletonMap(randomString(), randomId());
            AuditEvent event = new AuditEvent(randomPastInstant(), randomString(), "AUTHENTICATION_SUCCESS", data);
            Map<String, String> convertedData = Collections.singletonMap(randomString(), randomString());
            when(auditEventConverter.convertDataToStrings(event.getData())).thenReturn(convertedData);
            ArgumentCaptor<PersistentAuditEvent> saved = ArgumentCaptor.forClass(PersistentAuditEvent.class);

            // when
            sut.add(event);

            // then
            verify(persistenceAuditEventRepository).save(saved.capture());
            assertThat(saved.getValue().getPrincipal()).isEqualTo(event.getPrincipal());
            assertThat(saved.getValue().getAuditEventType()).isEqualTo(event.getType());
            assertThat(saved.getValue().getAuditEventDate()).isEqualTo(event.getTimestamp());
            assertThat(saved.getValue().getData()).isEqualTo(convertedData);
        }

        /**
         * Given audit data with a value one character longer than the data column,
         * when the event is added,
         * then the value is saved cut to the column length.
         */
        @Test
        void shouldTruncateDataValueWhenValueIsLongerThanColumn() {
            // given
            String key = randomString();
            String longValue = randomString(EVENT_DATA_COLUMN_MAX_LENGTH + 1);
            Map<String, String> convertedData = new HashMap<>();
            convertedData.put(key, longValue);
            AuditEvent event = new AuditEvent(randomPastInstant(), randomString(), randomString(),
                Collections.singletonMap(key, randomString()));
            when(auditEventConverter.convertDataToStrings(event.getData())).thenReturn(convertedData);
            ArgumentCaptor<PersistentAuditEvent> saved = ArgumentCaptor.forClass(PersistentAuditEvent.class);

            // when
            sut.add(event);

            // then
            verify(persistenceAuditEventRepository).save(saved.capture());
            assertThat(saved.getValue().getData()).containsOnly(entry(key, longValue.substring(0, EVENT_DATA_COLUMN_MAX_LENGTH)));
        }

        /**
         * Given audit data with a value exactly as long as the data column,
         * when the event is added,
         * then the value is saved unchanged.
         */
        @Test
        void shouldKeepDataValueWhenValueHasExactlyColumnLength() {
            // given
            String key = randomString();
            String value = randomString(EVENT_DATA_COLUMN_MAX_LENGTH);
            Map<String, String> convertedData = new HashMap<>();
            convertedData.put(key, value);
            AuditEvent event = new AuditEvent(randomPastInstant(), randomString(), randomString(),
                Collections.singletonMap(key, randomString()));
            when(auditEventConverter.convertDataToStrings(event.getData())).thenReturn(convertedData);
            ArgumentCaptor<PersistentAuditEvent> saved = ArgumentCaptor.forClass(PersistentAuditEvent.class);

            // when
            sut.add(event);

            // then
            verify(persistenceAuditEventRepository).save(saved.capture());
            assertThat(saved.getValue().getData()).containsOnly(entry(key, value));
        }

        /**
         * Given converted audit data with a {@code null} value,
         * when the event is added,
         * then the entry is saved with a {@code null} value.
         */
        @Test
        void shouldKeepNullDataValueWhenValueIsNull() {
            // given
            String key = randomString();
            Map<String, String> convertedData = new HashMap<>();
            convertedData.put(key, null);
            AuditEvent event = new AuditEvent(randomPastInstant(), randomString(), randomString(),
                Collections.singletonMap(key, randomString()));
            when(auditEventConverter.convertDataToStrings(event.getData())).thenReturn(convertedData);
            ArgumentCaptor<PersistentAuditEvent> saved = ArgumentCaptor.forClass(PersistentAuditEvent.class);

            // when
            sut.add(event);

            // then
            verify(persistenceAuditEventRepository).save(saved.capture());
            assertThat(saved.getValue().getData()).containsOnly(entry(key, null));
        }

        /**
         * Given audit data that converts to {@code null},
         * when the event is added,
         * then the event is saved with empty data.
         */
        @Test
        void shouldSaveEmptyDataWhenConvertedDataIsNull() {
            // given
            AuditEvent event = new AuditEvent(randomPastInstant(), randomString(), randomString(), Collections.emptyMap());
            when(auditEventConverter.convertDataToStrings(event.getData())).thenReturn(null);
            ArgumentCaptor<PersistentAuditEvent> saved = ArgumentCaptor.forClass(PersistentAuditEvent.class);

            // when
            sut.add(event);

            // then
            verify(persistenceAuditEventRepository).save(saved.capture());
            assertThat(saved.getValue().getData()).isEmpty();
        }

        /**
         * Given an authorization failure event,
         * when it is added,
         * then nothing is saved.
         */
        @Test
        void shouldNotSaveWhenEventIsAuthorizationFailure() {
            // given
            AuditEvent event = new AuditEvent(randomPastInstant(), randomString(), "AUTHORIZATION_FAILURE",
                Collections.emptyMap());

            // when
            sut.add(event);

            // then
            verify(persistenceAuditEventRepository, never()).save(any(PersistentAuditEvent.class));
        }

        /**
         * Given an audit event of the anonymous user,
         * when it is added,
         * then nothing is saved.
         */
        @Test
        void shouldNotSaveWhenPrincipalIsAnonymousUser() {
            // given
            AuditEvent event = new AuditEvent(randomPastInstant(), Constants.ANONYMOUS_USER, randomString(),
                Collections.emptyMap());

            // when
            sut.add(event);

            // then
            verify(persistenceAuditEventRepository, never()).save(any(PersistentAuditEvent.class));
        }
    }
}
