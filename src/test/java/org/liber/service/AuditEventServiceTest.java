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

package org.liber.service;

import io.github.jhipster.config.JHipsterProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.liber.config.audit.AuditEventConverter;
import org.liber.domain.entities.PersistentAuditEvent;
import org.liber.domain.repository.PersistenceAuditEventRepository;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.actuate.audit.AuditEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.Collections;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.liber.RandomData.*;
import static org.liber.domain.entities.PersistentAuditEventHelper.aPersistentAuditEvent;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link AuditEventService}.
 */
@ExtendWith(MockitoExtension.class)
class AuditEventServiceTest {

    @Mock
    private PersistenceAuditEventRepository persistenceAuditEventRepository;
    @Mock
    private AuditEventConverter auditEventConverter;

    private int retentionPeriod;

    private AuditEventService sut;

    /**
     * Creates the service with JHipster properties that have a random audit event retention period.
     */
    @BeforeEach
    void setUp() {
        retentionPeriod = randomInt(1, 365);
        JHipsterProperties jHipsterProperties = new JHipsterProperties();
        jHipsterProperties.getAuditEvents().setRetentionPeriod(retentionPeriod);
        sut = new AuditEventService(persistenceAuditEventRepository, auditEventConverter, jHipsterProperties);
    }

    /**
     * Tests for {@link AuditEventService#removeOldAuditEvents()}.
     */
    @Nested
    class RemoveOldAuditEvents {

        /**
         * Given audit events older than the configured retention period,
         * when old audit events are removed,
         * then every event stored before now minus the retention period (in days) is deleted.
         */
        @Test
        void shouldDeleteEventsOlderThanRetentionPeriodWhenThereAreOldEvents() {
            // given
            PersistentAuditEvent first = aPersistentAuditEvent().build();
            PersistentAuditEvent second = aPersistentAuditEvent().build();
            ArgumentCaptor<Instant> cutoff = ArgumentCaptor.forClass(Instant.class);
            when(persistenceAuditEventRepository.findByAuditEventDateBefore(cutoff.capture()))
                .thenReturn(Arrays.asList(first, second));
            Instant earliestCutoff = Instant.now().minus(retentionPeriod, ChronoUnit.DAYS);

            // when
            sut.removeOldAuditEvents();

            // then
            Instant latestCutoff = Instant.now().minus(retentionPeriod, ChronoUnit.DAYS);
            assertThat(cutoff.getValue()).isBetween(earliestCutoff, latestCutoff);
            verify(persistenceAuditEventRepository).delete(first);
            verify(persistenceAuditEventRepository).delete(second);
        }

        /**
         * Given no audit events older than the retention period,
         * when old audit events are removed,
         * then nothing is deleted.
         */
        @Test
        void shouldDeleteNothingWhenThereAreNoOldEvents() {
            // given
            when(persistenceAuditEventRepository.findByAuditEventDateBefore(any(Instant.class)))
                .thenReturn(Collections.emptyList());

            // when
            sut.removeOldAuditEvents();

            // then
            verify(persistenceAuditEventRepository, never()).delete(any(PersistentAuditEvent.class));
        }
    }

    /**
     * Tests for {@link AuditEventService#findAll(Pageable)}.
     */
    @Nested
    class FindAll {

        /**
         * Given a page of stored audit events,
         * when all audit events are requested,
         * then the same page is returned with each event converted to an actuator audit event.
         */
        @Test
        void shouldReturnConvertedPageWhenEventsExist() {
            // given
            Pageable pageable = PageRequest.of(randomInt(0, 5), randomInt(1, 20));
            long total = pageable.getOffset() + 1;
            PersistentAuditEvent persistentEvent = aPersistentAuditEvent().build();
            AuditEvent event = new AuditEvent(persistentEvent.getAuditEventDate(), persistentEvent.getPrincipal(),
                persistentEvent.getAuditEventType(), Collections.emptyMap());
            when(auditEventConverter.convertToAuditEvent(persistentEvent)).thenReturn(event);
            when(persistenceAuditEventRepository.findAll(pageable))
                .thenReturn(new PageImpl<>(Collections.singletonList(persistentEvent), pageable, total));

            // when
            Page<AuditEvent> result = sut.findAll(pageable);

            // then
            assertThat(result.getContent()).containsExactly(event);
            assertThat(result.getPageable()).isEqualTo(pageable);
            assertThat(result.getTotalElements()).isEqualTo(total);
        }
    }

    /**
     * Tests for {@link AuditEventService#findByDates(Instant, Instant, Pageable)}.
     */
    @Nested
    class FindByDates {

        /**
         * Given stored audit events between two dates,
         * when the audit events between those dates are requested,
         * then that page is returned with each event converted to an actuator audit event.
         */
        @Test
        void shouldReturnConvertedEventsBetweenDatesWhenEventsExist() {
            // given
            Instant fromDate = randomPastInstant();
            Instant toDate = fromDate.plus(randomInt(1, 30), ChronoUnit.DAYS);
            Pageable pageable = PageRequest.of(randomInt(0, 5), randomInt(1, 20));
            long total = pageable.getOffset() + 1;
            PersistentAuditEvent persistentEvent = aPersistentAuditEvent().build();
            AuditEvent event = new AuditEvent(persistentEvent.getAuditEventDate(), persistentEvent.getPrincipal(),
                persistentEvent.getAuditEventType(), Collections.emptyMap());
            when(auditEventConverter.convertToAuditEvent(persistentEvent)).thenReturn(event);
            when(persistenceAuditEventRepository.findAllByAuditEventDateBetween(fromDate, toDate, pageable))
                .thenReturn(new PageImpl<>(Collections.singletonList(persistentEvent), pageable, total));

            // when
            Page<AuditEvent> result = sut.findByDates(fromDate, toDate, pageable);

            // then
            assertThat(result.getContent()).containsExactly(event);
            assertThat(result.getPageable()).isEqualTo(pageable);
            assertThat(result.getTotalElements()).isEqualTo(total);
        }
    }

    /**
     * Tests for {@link AuditEventService#find(Long)}.
     */
    @Nested
    class Find {

        /**
         * Given an existing audit event id,
         * when the audit event is requested,
         * then the converted event is returned.
         */
        @Test
        void shouldReturnConvertedEventWhenIdExists() {
            // given
            PersistentAuditEvent persistentEvent = aPersistentAuditEvent().build();
            AuditEvent event = new AuditEvent(persistentEvent.getAuditEventDate(), persistentEvent.getPrincipal(),
                persistentEvent.getAuditEventType(), Collections.emptyMap());
            when(auditEventConverter.convertToAuditEvent(persistentEvent)).thenReturn(event);
            when(persistenceAuditEventRepository.findById(persistentEvent.getId())).thenReturn(Optional.of(persistentEvent));

            // when
            Optional<AuditEvent> result = sut.find(persistentEvent.getId());

            // then
            assertThat(result).containsSame(event);
        }

        /**
         * Given an unknown audit event id,
         * when the audit event is requested,
         * then an empty result is returned and nothing is converted.
         */
        @Test
        void shouldReturnEmptyWhenIdDoesNotExist() {
            // given
            long id = randomId();
            when(persistenceAuditEventRepository.findById(id)).thenReturn(Optional.empty());

            // when
            Optional<AuditEvent> result = sut.find(id);

            // then
            assertThat(result).isEmpty();
            verifyNoInteractions(auditEventConverter);
        }
    }
}
