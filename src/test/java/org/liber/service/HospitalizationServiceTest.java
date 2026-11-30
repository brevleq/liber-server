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

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.liber.domain.entities.Hospitalization;
import org.liber.domain.entities.HospitalizationPK;
import org.liber.domain.entities.Patient;
import org.liber.domain.entities.ReleaseReason;
import org.liber.domain.repository.HospitalizationRepository;
import org.liber.domain.repository.PatientRepository;
import org.liber.domain.repository.ReleaseReasonRepository;
import org.liber.security.AuthoritiesConstants;
import org.liber.service.dto.HospitalizationDTO;
import org.liber.service.errors.BadRequestAlertException;
import org.liber.service.errors.NotFoundAlertException;
import org.liber.service.errors.UnauthorizedAlertException;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collections;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.liber.RandomData.*;
import static org.liber.domain.entities.HospitalizationHelper.aCurrentHospitalization;
import static org.liber.domain.entities.HospitalizationHelper.aHospitalization;
import static org.liber.domain.entities.PatientHelper.aPatient;
import static org.liber.domain.entities.ReleaseReasonHelper.aReleaseReason;
import static org.liber.service.dto.HospitalizationDTOHelper.aHospitalizationDTO;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link HospitalizationService}.
 */
@ExtendWith(MockitoExtension.class)
class HospitalizationServiceTest {

    @Mock
    private HospitalizationRepository hospitalizationRepository;
    @Mock
    private PatientRepository patientRepository;
    @Mock
    private ReleaseReasonRepository releaseReasonRepository;

    @InjectMocks
    private HospitalizationService sut;

    /**
     * Removes the logged-in user set by a test, so it doesn't leak into other tests.
     */
    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    /**
     * Tests for {@link HospitalizationService#create(HospitalizationDTO)}.
     */
    @Nested
    class Create {

        /**
         * Given a logged-in social assistant, an existing patient that isn't hospitalized,
         * when a hospitalization is created,
         * then it is saved with the patient and the DTO's start date, without end date or release reason,
         * and is returned.
         */
        @Test
        void shouldSaveHospitalizationWhenPatientIsNotHospitalized() {
            // given
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                randomString(), randomString(),
                Collections.singletonList(new SimpleGrantedAuthority(AuthoritiesConstants.SOCIAL_ASSISTANT))));
            HospitalizationDTO dto = aHospitalizationDTO().build();
            Patient patient = aPatient().withId(dto.getPatientId()).build();
            when(patientRepository.findById(dto.getPatientId())).thenReturn(Optional.of(patient));
            when(hospitalizationRepository.findCurrentByPatientId(patient.getId())).thenReturn(Optional.empty());
            when(hospitalizationRepository.save(any(Hospitalization.class))).then(returnsFirstArg());

            // when
            Hospitalization result = sut.create(dto);

            // then
            assertThat(result)
                .extracting(Hospitalization::getPatient, Hospitalization::getStartDate, Hospitalization::getEndDate,
                    Hospitalization::getReleaseReason)
                .containsExactly(patient, dto.getStartDate(), null, null);
            verify(hospitalizationRepository).save(result);
        }

        /**
         * Given a logged-in psychologist and an existing patient that isn't hospitalized,
         * when a hospitalization is created,
         * then it is saved, as it is for a social assistant.
         */
        @Test
        @Disabled("Bug: HospitalizationService only accepts social assistants; psychologists should have the same permissions")
        void shouldSaveHospitalizationWhenUserIsPsychologist() {
            // given
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                randomString(), randomString(),
                Collections.singletonList(new SimpleGrantedAuthority(AuthoritiesConstants.PSYCHOLOGIST))));
            HospitalizationDTO dto = aHospitalizationDTO().build();
            Patient patient = aPatient().withId(dto.getPatientId()).build();
            when(patientRepository.findById(dto.getPatientId())).thenReturn(Optional.of(patient));
            when(hospitalizationRepository.findCurrentByPatientId(patient.getId())).thenReturn(Optional.empty());
            when(hospitalizationRepository.save(any(Hospitalization.class))).then(returnsFirstArg());

            // when
            Hospitalization result = sut.create(dto);

            // then
            assertThat(result)
                .extracting(Hospitalization::getPatient, Hospitalization::getStartDate, Hospitalization::getEndDate,
                    Hospitalization::getReleaseReason)
                .containsExactly(patient, dto.getStartDate(), null, null);
            verify(hospitalizationRepository).save(result);
        }

        /**
         * Given a logged-in user who is neither a social assistant nor a psychologist,
         * when a hospitalization is created,
         * then an {@link UnauthorizedAlertException} is thrown and nothing is read or saved.
         */
        @Test
        void shouldThrowUnauthorizedAlertExceptionWhenUserIsNeitherSocialAssistantNorPsychologist() {
            // given
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                randomString(), randomString(),
                Collections.singletonList(new SimpleGrantedAuthority(AuthoritiesConstants.PSYCHIATRIST))));
            HospitalizationDTO dto = aHospitalizationDTO().build();

            // when / then
            assertThatThrownBy(() -> sut.create(dto))
                .isInstanceOf(UnauthorizedAlertException.class)
                .hasMessage("Unauthorized")
                .extracting("entityName", "errorKey")
                .containsExactly("hospitalization", "unauthorized");
            verifyNoInteractions(patientRepository, hospitalizationRepository);
        }

        /**
         * Given that nobody is logged in,
         * when a hospitalization is created,
         * then an {@link UnauthorizedAlertException} is thrown and nothing is read or saved.
         */
        @Test
        void shouldThrowUnauthorizedAlertExceptionWhenNobodyIsLoggedIn() {
            // given
            HospitalizationDTO dto = aHospitalizationDTO().build();

            // when / then
            assertThatThrownBy(() -> sut.create(dto))
                .isInstanceOf(UnauthorizedAlertException.class)
                .extracting("entityName", "errorKey")
                .containsExactly("hospitalization", "unauthorized");
            verifyNoInteractions(patientRepository, hospitalizationRepository);
        }

        /**
         * Given a logged-in social assistant and a patient that doesn't exist,
         * when a hospitalization is created,
         * then a {@link BadRequestAlertException} with key {@code patientNotFound} is thrown
         * and nothing is saved.
         */
        @Test
        void shouldThrowBadRequestAlertExceptionWhenPatientDoesNotExist() {
            // given
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                randomString(), randomString(),
                Collections.singletonList(new SimpleGrantedAuthority(AuthoritiesConstants.SOCIAL_ASSISTANT))));
            HospitalizationDTO dto = aHospitalizationDTO().build();
            when(patientRepository.findById(dto.getPatientId())).thenReturn(Optional.empty());

            // when / then
            assertThatThrownBy(() -> sut.create(dto))
                .isInstanceOf(BadRequestAlertException.class)
                .hasMessage("Patient not found")
                .extracting("entityName", "errorKey")
                .containsExactly("hospitalization", "patientNotFound");
            verifyNoInteractions(hospitalizationRepository);
        }

        /**
         * Given a logged-in social assistant and a patient that is already hospitalized,
         * when a hospitalization is created,
         * then a {@link BadRequestAlertException} with key {@code alreadyHospitalized}
         * is thrown and nothing is saved.
         */
        @Test
        void shouldThrowBadRequestAlertExceptionWhenPatientIsAlreadyHospitalized() {
            // given
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                randomString(), randomString(),
                Collections.singletonList(new SimpleGrantedAuthority(AuthoritiesConstants.SOCIAL_ASSISTANT))));
            HospitalizationDTO dto = aHospitalizationDTO().build();
            Patient patient = aPatient().withId(dto.getPatientId()).build();
            Hospitalization current = aCurrentHospitalization().withPatient(patient).build();
            when(patientRepository.findById(dto.getPatientId())).thenReturn(Optional.of(patient));
            when(hospitalizationRepository.findCurrentByPatientId(patient.getId())).thenReturn(Optional.of(current));

            // when / then
            assertThatThrownBy(() -> sut.create(dto))
                .isInstanceOf(BadRequestAlertException.class)
                .hasMessage("Patient already hospitalized")
                .extracting("entityName", "errorKey")
                .containsExactly("hospitalization", "alreadyHospitalized");
            verify(hospitalizationRepository, never()).save(any());
        }
    }

    /**
     * Tests for {@link HospitalizationService#finish(HospitalizationDTO)}.
     */
    @Nested
    class Finish {

        /**
         * Given a logged-in social assistant, an existing hospitalization and an existing release reason,
         * when the hospitalization is finished,
         * then the same hospitalization is saved with the DTO's end date and the release reason, and is returned.
         */
        @Test
        void shouldSaveEndDateAndReleaseReasonWhenHospitalizationExists() {
            // given
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                randomString(), randomString(),
                Collections.singletonList(new SimpleGrantedAuthority(AuthoritiesConstants.SOCIAL_ASSISTANT))));
            HospitalizationDTO dto = aHospitalizationDTO().build();
            ReleaseReason releaseReason = aReleaseReason().withId(dto.getReleaseReasonId()).build();
            Hospitalization hospitalization = aCurrentHospitalization()
                .withPatient(aPatient().withId(dto.getPatientId()).build())
                .withStartDate(dto.getStartDate())
                .build();
            when(releaseReasonRepository.findById(dto.getReleaseReasonId())).thenReturn(Optional.of(releaseReason));
            when(hospitalizationRepository.findById(new HospitalizationPK(dto.getPatientId(), dto.getStartDate())))
                .thenReturn(Optional.of(hospitalization));
            when(hospitalizationRepository.save(hospitalization)).thenReturn(hospitalization);

            // when
            Hospitalization result = sut.finish(dto);

            // then
            assertThat(result).isSameAs(hospitalization);
            assertThat(result)
                .extracting(Hospitalization::getStartDate, Hospitalization::getEndDate, Hospitalization::getReleaseReason)
                .containsExactly(dto.getStartDate(), dto.getEndDate(), releaseReason);
        }

        /**
         * Given a logged-in psychologist, an existing hospitalization and an existing release reason,
         * when the hospitalization is finished,
         * then it is saved with the end date and release reason, as it is for a social assistant.
         */
        @Test
        @Disabled("Bug: HospitalizationService only accepts social assistants; psychologists should have the same permissions")
        void shouldFinishHospitalizationWhenUserIsPsychologist() {
            // given
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                randomString(), randomString(),
                Collections.singletonList(new SimpleGrantedAuthority(AuthoritiesConstants.PSYCHOLOGIST))));
            HospitalizationDTO dto = aHospitalizationDTO().build();
            ReleaseReason releaseReason = aReleaseReason().withId(dto.getReleaseReasonId()).build();
            Hospitalization hospitalization = aCurrentHospitalization()
                .withPatient(aPatient().withId(dto.getPatientId()).build())
                .withStartDate(dto.getStartDate())
                .build();
            when(releaseReasonRepository.findById(dto.getReleaseReasonId())).thenReturn(Optional.of(releaseReason));
            when(hospitalizationRepository.findById(new HospitalizationPK(dto.getPatientId(), dto.getStartDate())))
                .thenReturn(Optional.of(hospitalization));
            when(hospitalizationRepository.save(hospitalization)).thenReturn(hospitalization);

            // when
            Hospitalization result = sut.finish(dto);

            // then
            assertThat(result).isSameAs(hospitalization);
            assertThat(result)
                .extracting(Hospitalization::getStartDate, Hospitalization::getEndDate, Hospitalization::getReleaseReason)
                .containsExactly(dto.getStartDate(), dto.getEndDate(), releaseReason);
        }

        /**
         * Given a logged-in user who is neither a social assistant nor a psychologist,
         * when a hospitalization is finished,
         * then an {@link UnauthorizedAlertException} is thrown and nothing is read or saved.
         */
        @Test
        void shouldThrowUnauthorizedAlertExceptionWhenUserIsNeitherSocialAssistantNorPsychologist() {
            // given
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                randomString(), randomString(),
                Collections.singletonList(new SimpleGrantedAuthority(AuthoritiesConstants.PSYCHIATRIST))));
            HospitalizationDTO dto = aHospitalizationDTO().build();

            // when / then
            assertThatThrownBy(() -> sut.finish(dto))
                .isInstanceOf(UnauthorizedAlertException.class)
                .hasMessage("Unauthorized")
                .extracting("entityName", "errorKey")
                .containsExactly("hospitalization", "unauthorized");
            verifyNoInteractions(releaseReasonRepository, hospitalizationRepository);
        }

        /**
         * Given a logged-in social assistant and a DTO without an end date,
         * when a hospitalization is finished,
         * then a {@link BadRequestAlertException} with key {@code endDateRequired} is thrown
         * and nothing is read or saved.
         */
        @Test
        void shouldThrowBadRequestAlertExceptionWhenEndDateIsNull() {
            // given
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                randomString(), randomString(),
                Collections.singletonList(new SimpleGrantedAuthority(AuthoritiesConstants.SOCIAL_ASSISTANT))));
            HospitalizationDTO dto = aHospitalizationDTO().withEndDate(null).build();

            // when / then
            assertThatThrownBy(() -> sut.finish(dto))
                .isInstanceOf(BadRequestAlertException.class)
                .hasMessage("You need a end date to finish an hospitalization")
                .extracting("entityName", "errorKey")
                .containsExactly("hospitalization", "endDateRequired");
            verifyNoInteractions(releaseReasonRepository, hospitalizationRepository);
        }

        /**
         * Given a logged-in social assistant and a DTO without a release reason,
         * when a hospitalization is finished,
         * then a {@link BadRequestAlertException} with key {@code releaseReasonRequired}
         * is thrown and nothing is read or saved.
         */
        @Test
        void shouldThrowBadRequestAlertExceptionWhenReleaseReasonIdIsNull() {
            // given
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                randomString(), randomString(),
                Collections.singletonList(new SimpleGrantedAuthority(AuthoritiesConstants.SOCIAL_ASSISTANT))));
            HospitalizationDTO dto = aHospitalizationDTO().withReleaseReasonId(null).build();

            // when / then
            assertThatThrownBy(() -> sut.finish(dto))
                .isInstanceOf(BadRequestAlertException.class)
                .hasMessage("You need a release reason to finish an hospitalization")
                .extracting("entityName", "errorKey")
                .containsExactly("hospitalization", "releaseReasonRequired");
            verifyNoInteractions(releaseReasonRepository, hospitalizationRepository);
        }

        /**
         * Given a logged-in social assistant and a release reason that doesn't exist,
         * when a hospitalization is finished,
         * then a {@link BadRequestAlertException} with key {@code releaseReasonNotFound}
         * is thrown and nothing is saved.
         */
        @Test
        void shouldThrowBadRequestAlertExceptionWhenReleaseReasonDoesNotExist() {
            // given
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                randomString(), randomString(),
                Collections.singletonList(new SimpleGrantedAuthority(AuthoritiesConstants.SOCIAL_ASSISTANT))));
            HospitalizationDTO dto = aHospitalizationDTO().build();
            when(releaseReasonRepository.findById(dto.getReleaseReasonId())).thenReturn(Optional.empty());

            // when / then
            assertThatThrownBy(() -> sut.finish(dto))
                .isInstanceOf(BadRequestAlertException.class)
                .hasMessage("No release reason found with this id")
                .extracting("entityName", "errorKey")
                .containsExactly("hospitalization", "releaseReasonNotFound");
            verifyNoInteractions(hospitalizationRepository);
        }

        /**
         * Given a logged-in social assistant and no hospitalization for the DTO's patient and start date,
         * when a hospitalization is finished,
         * then a {@link NotFoundAlertException} is thrown and nothing is saved.
         */
        @Test
        void shouldThrowNotFoundAlertExceptionWhenHospitalizationDoesNotExist() {
            // given
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                randomString(), randomString(),
                Collections.singletonList(new SimpleGrantedAuthority(AuthoritiesConstants.SOCIAL_ASSISTANT))));
            HospitalizationDTO dto = aHospitalizationDTO().build();
            ReleaseReason releaseReason = aReleaseReason().withId(dto.getReleaseReasonId()).build();
            when(releaseReasonRepository.findById(dto.getReleaseReasonId())).thenReturn(Optional.of(releaseReason));
            when(hospitalizationRepository.findById(new HospitalizationPK(dto.getPatientId(), dto.getStartDate())))
                .thenReturn(Optional.empty());

            // when / then
            assertThatThrownBy(() -> sut.finish(dto))
                .isInstanceOf(NotFoundAlertException.class)
                .hasMessage("No hospitalization found with provided patient ID and start date")
                .extracting("entityName", "errorKey")
                .containsExactly("hospitalization", "hospitalizationNotFound");
            verify(hospitalizationRepository, never()).save(any());
        }
    }

    /**
     * Tests for {@link HospitalizationService#getAll(Long, String, Instant, Pageable)}.
     */
    @Nested
    class GetAll {

        /**
         * Given a patient id, a patient name and a start date,
         * when hospitalizations are listed,
         * then the repository is searched with the id, the name wrapped in {@code %} and the date, and the
         * hospitalizations are returned as DTOs with the patient's name and the release reason.
         */
        @Test
        void shouldReturnHospitalizationsAsDtosWhenFiltersAreGiven() {
            // given
            Long patientId = randomId();
            String patientName = randomString();
            Instant startDate = randomPastInstant();
            Pageable pageable = PageRequest.of(0, 20);
            Hospitalization hospitalization = aHospitalization().build();
            when(hospitalizationRepository.findAllByFilter(patientId, "%" + patientName + "%", startDate, pageable))
                .thenReturn(new PageImpl<>(Collections.singletonList(hospitalization), pageable, 1));

            // when
            Page<HospitalizationDTO> result = sut.getAll(patientId, patientName, startDate, pageable);

            // then
            assertThat(result.getContent())
                .extracting(HospitalizationDTO::getPatientId, HospitalizationDTO::getName,
                    HospitalizationDTO::getStartDate, HospitalizationDTO::getEndDate,
                    HospitalizationDTO::getReleaseReasonId, HospitalizationDTO::getReleaseReasonName)
                .containsExactly(tuple(hospitalization.getPatient().getId(), hospitalization.getPatient().getName(),
                    hospitalization.getStartDate(), hospitalization.getEndDate(),
                    hospitalization.getReleaseReason().getId(), hospitalization.getReleaseReason().getName()));
        }

        /**
         * Given no filters,
         * when hospitalizations are listed,
         * then the repository is searched with no patient id, {@code %} as the name and no start date.
         */
        @Test
        void shouldSearchAllHospitalizationsWhenFiltersAreNull() {
            // given
            Pageable pageable = PageRequest.of(0, 20);
            when(hospitalizationRepository.findAllByFilter(null, "%", null, pageable)).thenReturn(Page.empty(pageable));

            // when
            Page<HospitalizationDTO> result = sut.getAll(null, null, null, pageable);

            // then
            assertThat(result.getContent()).isEmpty();
            verify(hospitalizationRepository).findAllByFilter(null, "%", null, pageable);
        }
    }

    /**
     * Tests for {@link HospitalizationService#delete(Long, LocalDate)}.
     */
    @Nested
    class Delete {

        /**
         * Given a hospitalization for the patient id and start date,
         * when it is deleted,
         * then that hospitalization is deleted.
         */
        @Test
        void shouldDeleteHospitalizationWhenItExists() {
            // given
            Hospitalization hospitalization = aHospitalization().build();
            Long patientId = hospitalization.getPatient().getId();
            LocalDate startDate = hospitalization.getStartDate();
            when(hospitalizationRepository.findById(new HospitalizationPK(patientId, startDate)))
                .thenReturn(Optional.of(hospitalization));

            // when
            sut.delete(patientId, startDate);

            // then
            verify(hospitalizationRepository).delete(hospitalization);
        }

        /**
         * Given no hospitalization for the patient id and start date,
         * when it is deleted,
         * then a {@link NotFoundAlertException} is thrown and nothing is deleted.
         */
        @Test
        void shouldThrowNotFoundAlertExceptionWhenHospitalizationDoesNotExist() {
            // given
            Long patientId = randomId();
            LocalDate startDate = aHospitalization().build().getStartDate();
            when(hospitalizationRepository.findById(new HospitalizationPK(patientId, startDate)))
                .thenReturn(Optional.empty());

            // when / then
            assertThatThrownBy(() -> sut.delete(patientId, startDate))
                .isInstanceOf(NotFoundAlertException.class)
                .hasMessage("No hospitalization found with provided patient ID and start date")
                .extracting("entityName", "errorKey")
                .containsExactly("hospitalization", "hospitalizationNotFound");
            verify(hospitalizationRepository, never()).delete(any());
        }
    }

    /**
     * Tests for {@link HospitalizationService#findCurrent(Long)}.
     */
    @Nested
    class FindCurrent {

        /**
         * Given a patient that is hospitalized now,
         * when the current hospitalization is fetched,
         * then it is returned as a DTO without end date or release reason.
         */
        @Test
        void shouldReturnCurrentHospitalizationAsDtoWhenPatientIsHospitalized() {
            // given
            Hospitalization current = aCurrentHospitalization().build();
            Long patientId = current.getPatient().getId();
            when(hospitalizationRepository.findCurrentByPatientId(patientId)).thenReturn(Optional.of(current));

            // when
            HospitalizationDTO result = sut.findCurrent(patientId);

            // then
            assertThat(result)
                .extracting(HospitalizationDTO::getPatientId, HospitalizationDTO::getName,
                    HospitalizationDTO::getStartDate, HospitalizationDTO::getEndDate,
                    HospitalizationDTO::getReleaseReasonId, HospitalizationDTO::getReleaseReasonName)
                .containsExactly(patientId, current.getPatient().getName(), current.getStartDate(), null, null, null);
        }

        /**
         * Given a patient that isn't hospitalized now,
         * when the current hospitalization is fetched,
         * then {@code null} is returned.
         */
        @Test
        void shouldReturnNullWhenPatientIsNotHospitalized() {
            // given
            Long patientId = randomId();
            when(hospitalizationRepository.findCurrentByPatientId(patientId)).thenReturn(Optional.empty());

            // when
            HospitalizationDTO result = sut.findCurrent(patientId);

            // then
            assertThat(result).isNull();
        }
    }
}
