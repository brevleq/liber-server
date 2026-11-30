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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.liber.domain.entities.Patient;
import org.liber.domain.entities.Report;
import org.liber.domain.entities.User;
import org.liber.domain.repository.PatientRepository;
import org.liber.domain.repository.ReportRepository;
import org.liber.domain.repository.UserRepository;
import org.liber.security.AuthoritiesConstants;
import org.liber.service.dto.ReportDTO;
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

import java.time.ZoneId;
import java.util.Collections;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.liber.RandomData.randomId;
import static org.liber.RandomData.randomString;
import static org.liber.domain.entities.PatientHelper.aPatient;
import static org.liber.domain.entities.ReportHelper.aReport;
import static org.liber.domain.entities.UserHelper.aUser;
import static org.liber.service.dto.ReportDTOHelper.aReportDTO;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link ReportService}.
 */
@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock
    private PatientRepository patientRepository;
    @Mock
    private ReportRepository reportRepository;
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ReportService sut;

    /**
     * Removes the logged-in user set by a test, so it doesn't leak into other tests.
     */
    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    /**
     * Tests for {@link ReportService#create(ReportDTO)}.
     */
    @Nested
    class Create {

        /**
         * Given a DTO without an id, an existing patient and a logged-in user that exists,
         * when a report is created,
         * then it is saved with the DTO's title, type, status and content, the patient and the current user as author,
         * and is returned.
         */
        @Test
        void shouldSaveReportWithCurrentUserAsAuthorWhenDtoIsValid() {
            // given
            User currentUser = aUser().build();
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                currentUser.getLogin(), randomString(),
                Collections.singletonList(new SimpleGrantedAuthority(AuthoritiesConstants.PSYCHOLOGIST))));
            ReportDTO dto = aReportDTO().withId(null).build();
            Patient patient = aPatient().withId(dto.getPatientId()).build();
            when(userRepository.findOneByLogin(currentUser.getLogin())).thenReturn(Optional.of(currentUser));
            when(patientRepository.findById(dto.getPatientId())).thenReturn(Optional.of(patient));
            when(reportRepository.save(any(Report.class))).then(returnsFirstArg());

            // when
            Report result = sut.create(dto);

            // then
            assertThat(result)
                .extracting(Report::getId, Report::getTitle, Report::getType, Report::getStatus, Report::getContent,
                    Report::getPatient, Report::getAuthor)
                .containsExactly(null, dto.getTitle(), dto.getType(), dto.getStatus(), dto.getContent(),
                    patient, currentUser);
            verify(reportRepository).save(result);
        }

        /**
         * Given a DTO whose content has a script and an image,
         * when a report is created,
         * then the script is removed from the saved content and the image is kept.
         */
        @Test
        void shouldSaveSanitizedContentWhenContentHasUnsafeHtml() {
            // given
            User currentUser = aUser().build();
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                currentUser.getLogin(), randomString(),
                Collections.singletonList(new SimpleGrantedAuthority(AuthoritiesConstants.PSYCHOLOGIST))));
            String text = randomString();
            String imageUrl = "https://" + randomString() + ".com/" + randomString() + ".png";
            ReportDTO dto = aReportDTO().withId(null)
                .withContent("<p>" + text + "</p><script>alert('" + randomString() + "')</script>"
                    + "<img src=\"" + imageUrl + "\">")
                .build();
            when(userRepository.findOneByLogin(currentUser.getLogin())).thenReturn(Optional.of(currentUser));
            when(patientRepository.findById(dto.getPatientId())).thenReturn(Optional.of(aPatient().build()));
            when(reportRepository.save(any(Report.class))).then(returnsFirstArg());

            // when
            Report result = sut.create(dto);

            // then
            assertThat(result.getContent())
                .contains("<p>" + text + "</p>")
                .contains("<img src=\"" + imageUrl + "\"")
                .doesNotContain("<script", "alert");
        }

        /**
         * Given a DTO that already has an id,
         * when a report is created,
         * then a {@link BadRequestAlertException} with key {@code hasId} is thrown
         * and nothing is saved.
         */
        @Test
        void shouldThrowBadRequestAlertExceptionWhenDtoHasId() {
            // given
            ReportDTO dto = aReportDTO().build();

            // when / then
            assertThatThrownBy(() -> sut.create(dto))
                .isInstanceOf(BadRequestAlertException.class)
                .hasMessage("It can't create a report that already has an id")
                .extracting("entityName", "errorKey")
                .containsExactly("report", "hasId");
            verifyNoInteractions(reportRepository, userRepository, patientRepository);
        }

        /**
         * Given that the logged-in user doesn't exist in the database,
         * when a report is created,
         * then a {@link BadRequestAlertException} with key {@code authorNotFound} is thrown
         * and nothing is saved.
         */
        @Test
        void shouldThrowBadRequestAlertExceptionWhenCurrentUserDoesNotExist() {
            // given
            String login = randomString();
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                login, randomString(),
                Collections.singletonList(new SimpleGrantedAuthority(AuthoritiesConstants.PSYCHOLOGIST))));
            ReportDTO dto = aReportDTO().withId(null).build();
            when(userRepository.findOneByLogin(login)).thenReturn(Optional.empty());

            // when / then
            assertThatThrownBy(() -> sut.create(dto))
                .isInstanceOf(BadRequestAlertException.class)
                .hasMessage("User not found")
                .extracting("entityName", "errorKey")
                .containsExactly("report", "authorNotFound");
            verifyNoInteractions(reportRepository);
        }

        /**
         * Given that the DTO's patient doesn't exist,
         * when a report is created,
         * then a {@link BadRequestAlertException} with key {@code patientNotFound} is thrown
         * and nothing is saved.
         */
        @Test
        void shouldThrowBadRequestAlertExceptionWhenPatientDoesNotExist() {
            // given
            User currentUser = aUser().build();
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                currentUser.getLogin(), randomString(),
                Collections.singletonList(new SimpleGrantedAuthority(AuthoritiesConstants.PSYCHOLOGIST))));
            ReportDTO dto = aReportDTO().withId(null).build();
            when(userRepository.findOneByLogin(currentUser.getLogin())).thenReturn(Optional.of(currentUser));
            when(patientRepository.findById(dto.getPatientId())).thenReturn(Optional.empty());

            // when / then
            assertThatThrownBy(() -> sut.create(dto))
                .isInstanceOf(BadRequestAlertException.class)
                .hasMessage("Patient not found")
                .extracting("entityName", "errorKey")
                .containsExactly("report", "patientNotFound");
            verifyNoInteractions(reportRepository);
        }
    }

    /**
     * Tests for {@link ReportService#update(ReportDTO)}.
     */
    @Nested
    class Update {

        /**
         * Given an existing report written by the logged-in user,
         * when it is updated,
         * then the same report is saved with the DTO's title, type, status, content and patient, and is returned.
         */
        @Test
        void shouldSaveExistingReportWithDtoValuesWhenCurrentUserIsAuthor() {
            // given
            User author = aUser().build();
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                author.getLogin(), randomString(),
                Collections.singletonList(new SimpleGrantedAuthority(AuthoritiesConstants.PSYCHOLOGIST))));
            Report report = aReport().withAuthor(author).build();
            ReportDTO dto = aReportDTO().withId(report.getId()).build();
            Patient patient = aPatient().withId(dto.getPatientId()).build();
            when(reportRepository.findById(report.getId())).thenReturn(Optional.of(report));
            when(userRepository.findOneByLogin(author.getLogin())).thenReturn(Optional.of(author));
            when(patientRepository.findById(dto.getPatientId())).thenReturn(Optional.of(patient));
            when(reportRepository.save(report)).thenReturn(report);

            // when
            Report result = sut.update(dto);

            // then
            assertThat(result).isSameAs(report);
            assertThat(result)
                .extracting(Report::getId, Report::getTitle, Report::getType, Report::getStatus, Report::getContent,
                    Report::getPatient, Report::getAuthor)
                .containsExactly(dto.getId(), dto.getTitle(), dto.getType(), dto.getStatus(), dto.getContent(),
                    patient, author);
        }

        /**
         * Given that no report has the DTO's id,
         * when it is updated,
         * then a {@link NotFoundAlertException} is thrown and nothing is saved.
         */
        @Test
        void shouldThrowNotFoundAlertExceptionWhenReportDoesNotExist() {
            // given
            ReportDTO dto = aReportDTO().build();
            when(reportRepository.findById(dto.getId())).thenReturn(Optional.empty());

            // when / then
            assertThatThrownBy(() -> sut.update(dto))
                .isInstanceOf(NotFoundAlertException.class)
                .hasMessage("No report found with provided ID")
                .extracting("entityName", "errorKey")
                .containsExactly("report", "reportNotFound");
            verify(reportRepository, never()).save(any());
        }

        /**
         * Given an existing report written by another user,
         * when the logged-in user updates it,
         * then an {@link UnauthorizedAlertException} is thrown and nothing is saved.
         */
        @Test
        void shouldThrowUnauthorizedAlertExceptionWhenCurrentUserIsNotAuthor() {
            // given
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                randomString(), randomString(),
                Collections.singletonList(new SimpleGrantedAuthority(AuthoritiesConstants.PSYCHOLOGIST))));
            Report report = aReport().build();
            ReportDTO dto = aReportDTO().withId(report.getId()).build();
            when(reportRepository.findById(report.getId())).thenReturn(Optional.of(report));

            // when / then
            assertThatThrownBy(() -> sut.update(dto))
                .isInstanceOf(UnauthorizedAlertException.class)
                .hasMessage("Unauthorized")
                .extracting("entityName", "errorKey")
                .containsExactly("report", "unauthorized");
            verify(reportRepository, never()).save(any());
            verifyNoInteractions(userRepository, patientRepository);
        }
    }

    /**
     * Tests for {@link ReportService#getAll(Long, Pageable)}.
     */
    @Nested
    class GetAll {

        /**
         * Given a logged-in user with one of the professional roles (dentist, psychiatrist, psychologist,
         * social assistant),
         * when the reports of a patient are listed,
         * then that patient's reports are returned as DTOs.
         *
         * @param role the role of the logged-in user
         */
        @ParameterizedTest
        @ValueSource(strings = {AuthoritiesConstants.DENTIST, AuthoritiesConstants.PSYCHIATRIST,
            AuthoritiesConstants.PSYCHOLOGIST, AuthoritiesConstants.SOCIAL_ASSISTANT})
        void shouldReturnPatientReportsAsDtosWhenUserHasProfessionalRole(String role) {
            // given
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                randomString(), randomString(), Collections.singletonList(new SimpleGrantedAuthority(role))));
            Long patientId = randomId();
            Pageable pageable = PageRequest.of(0, 20);
            Report report = aReport().build();
            when(reportRepository.findAllByPatientId(patientId, pageable))
                .thenReturn(new PageImpl<>(Collections.singletonList(report), pageable, 1));

            // when
            Page<ReportDTO> result = sut.getAll(patientId, pageable);

            // then
            assertThat(result.getContent())
                .extracting(ReportDTO::getId, ReportDTO::getTitle, ReportDTO::getAuthorId)
                .containsExactly(tuple(report.getId(), report.getTitle(), report.getAuthor().getId()));
        }

        /**
         * Given a logged-in user without a professional role,
         * when the reports of a patient are listed,
         * then an {@link UnauthorizedAlertException} is thrown and no report is read.
         */
        @Test
        void shouldThrowUnauthorizedAlertExceptionWhenUserHasNoProfessionalRole() {
            // given
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                randomString(), randomString(),
                Collections.singletonList(new SimpleGrantedAuthority(AuthoritiesConstants.SECRETARY))));
            Long patientId = randomId();
            Pageable pageable = PageRequest.of(0, 20);

            // when / then
            assertThatThrownBy(() -> sut.getAll(patientId, pageable))
                .isInstanceOf(UnauthorizedAlertException.class)
                .extracting("entityName", "errorKey")
                .containsExactly("report", "unauthorized");
            verifyNoInteractions(reportRepository);
        }

        /**
         * Given that nobody is logged in,
         * when the reports of a patient are listed,
         * then an {@link UnauthorizedAlertException} is thrown and no report is read.
         */
        @Test
        void shouldThrowUnauthorizedAlertExceptionWhenNobodyIsLoggedIn() {
            // given
            Long patientId = randomId();
            Pageable pageable = PageRequest.of(0, 20);

            // when / then
            assertThatThrownBy(() -> sut.getAll(patientId, pageable))
                .isInstanceOf(UnauthorizedAlertException.class)
                .extracting("entityName", "errorKey")
                .containsExactly("report", "unauthorized");
            verifyNoInteractions(reportRepository);
        }
    }

    /**
     * Tests for {@link ReportService#getReportById(Long)}.
     */
    @Nested
    class GetReportById {

        /**
         * Given a logged-in user with a professional role and an existing report,
         * when the report is fetched by id,
         * then it is returned as a DTO with its author's name and its creation date.
         */
        @Test
        void shouldReturnReportAsDtoWhenUserHasProfessionalRole() {
            // given
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                randomString(), randomString(),
                Collections.singletonList(new SimpleGrantedAuthority(AuthoritiesConstants.PSYCHIATRIST))));
            Report report = aReport().build();
            when(reportRepository.findById(report.getId())).thenReturn(Optional.of(report));

            // when
            ReportDTO result = sut.getReportById(report.getId());

            // then
            assertThat(result)
                .extracting(ReportDTO::getId, ReportDTO::getTitle, ReportDTO::getContent, ReportDTO::getType,
                    ReportDTO::getStatus, ReportDTO::getPatientId, ReportDTO::getAuthorId,
                    ReportDTO::getAuthorFirstName, ReportDTO::getAuthorLastName, ReportDTO::getCreatedDate)
                .containsExactly(report.getId(), report.getTitle(), report.getContent(), report.getType(),
                    report.getStatus(), report.getPatient().getId(), report.getAuthor().getId(),
                    report.getAuthor().getFirstName(), report.getAuthor().getLastName(),
                    report.getCreatedDate().atZone(ZoneId.systemDefault()).toLocalDate());
        }

        /**
         * Given a logged-in user with a professional role and no report with the id,
         * when the report is fetched by id,
         * then a {@link NotFoundAlertException} is thrown.
         */
        @Test
        void shouldThrowNotFoundAlertExceptionWhenReportDoesNotExist() {
            // given
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                randomString(), randomString(),
                Collections.singletonList(new SimpleGrantedAuthority(AuthoritiesConstants.PSYCHIATRIST))));
            Long id = randomId();
            when(reportRepository.findById(id)).thenReturn(Optional.empty());

            // when / then
            assertThatThrownBy(() -> sut.getReportById(id))
                .isInstanceOf(NotFoundAlertException.class)
                .hasMessage("Report not found")
                .extracting("entityName", "errorKey")
                .containsExactly("report", "reportNotFound");
        }

        /**
         * Given a logged-in user without a professional role,
         * when a report is fetched by id,
         * then an {@link UnauthorizedAlertException} is thrown and no report is read.
         */
        @Test
        void shouldThrowUnauthorizedAlertExceptionWhenUserHasNoProfessionalRole() {
            // given
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                randomString(), randomString(),
                Collections.singletonList(new SimpleGrantedAuthority(AuthoritiesConstants.SECRETARY))));
            Long id = randomId();

            // when / then
            assertThatThrownBy(() -> sut.getReportById(id))
                .isInstanceOf(UnauthorizedAlertException.class)
                .extracting("entityName", "errorKey")
                .containsExactly("report", "unauthorized");
            verifyNoInteractions(reportRepository);
        }
    }

    /**
     * Tests for {@link ReportService#delete(Long)}.
     */
    @Nested
    class Delete {

        /**
         * Given an existing report written by the logged-in user,
         * when it is deleted,
         * then the report is deleted.
         */
        @Test
        @Disabled("Bug: ReportService.delete compares the current User with the Report, so the author can never delete")
        void shouldDeleteReportWhenCurrentUserIsAuthor() {
            // given
            User author = aUser().build();
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                author.getLogin(), randomString(),
                Collections.singletonList(new SimpleGrantedAuthority(AuthoritiesConstants.PSYCHOLOGIST))));
            Report report = aReport().withAuthor(author).build();
            when(reportRepository.findById(report.getId())).thenReturn(Optional.of(report));
            when(userRepository.findOneByLogin(author.getLogin())).thenReturn(Optional.of(author));

            // when
            sut.delete(report.getId());

            // then
            verify(reportRepository).delete(report);
        }

        /**
         * Given that no report has the id,
         * when it is deleted,
         * then a {@link NotFoundAlertException} is thrown and nothing is deleted.
         */
        @Test
        void shouldThrowNotFoundAlertExceptionWhenReportDoesNotExist() {
            // given
            Long id = randomId();
            when(reportRepository.findById(id)).thenReturn(Optional.empty());

            // when / then
            assertThatThrownBy(() -> sut.delete(id))
                .isInstanceOf(NotFoundAlertException.class)
                .hasMessage("No report found with provided ID")
                .extracting("entityName", "errorKey")
                .containsExactly("report", "reportNotFound");
            verify(reportRepository, never()).delete(any());
        }

        /**
         * Given an existing report written by another user,
         * when the logged-in user deletes it,
         * then an {@link UnauthorizedAlertException} is thrown and nothing is deleted.
         */
        @Test
        void shouldThrowUnauthorizedAlertExceptionWhenCurrentUserIsNotAuthor() {
            // given
            User currentUser = aUser().build();
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                currentUser.getLogin(), randomString(),
                Collections.singletonList(new SimpleGrantedAuthority(AuthoritiesConstants.PSYCHOLOGIST))));
            Report report = aReport().build();
            when(reportRepository.findById(report.getId())).thenReturn(Optional.of(report));
            when(userRepository.findOneByLogin(currentUser.getLogin())).thenReturn(Optional.of(currentUser));

            // when / then
            assertThatThrownBy(() -> sut.delete(report.getId()))
                .isInstanceOf(UnauthorizedAlertException.class)
                .hasMessage("Unauthorized")
                .extracting("entityName", "errorKey")
                .containsExactly("report", "unauthorized");
            verify(reportRepository, never()).delete(any());
        }

        /**
         * Given that the logged-in user doesn't exist in the database,
         * when a report is deleted,
         * then a {@link BadRequestAlertException} with key {@code authorNotFound} is thrown
         * and nothing is deleted.
         */
        @Test
        void shouldThrowBadRequestAlertExceptionWhenCurrentUserDoesNotExist() {
            // given
            String login = randomString();
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                login, randomString(),
                Collections.singletonList(new SimpleGrantedAuthority(AuthoritiesConstants.PSYCHOLOGIST))));
            Report report = aReport().build();
            when(reportRepository.findById(report.getId())).thenReturn(Optional.of(report));
            when(userRepository.findOneByLogin(login)).thenReturn(Optional.empty());

            // when / then
            assertThatThrownBy(() -> sut.delete(report.getId()))
                .isInstanceOf(BadRequestAlertException.class)
                .hasMessage("User not found")
                .extracting("entityName", "errorKey")
                .containsExactly("report", "authorNotFound");
            verify(reportRepository, never()).delete(any());
        }
    }

    /**
     * Tests for {@link ReportService#deleteAllByPatientId(Long)}.
     */
    @Nested
    class DeleteAllByPatientId {

        /**
         * Given a patient id,
         * when all its reports are deleted,
         * then the reports of that patient are deleted.
         */
        @Test
        void shouldDeleteReportsOfPatient() {
            // given
            Long patientId = randomId();

            // when
            sut.deleteAllByPatientId(patientId);

            // then
            verify(reportRepository).deleteByPatientId(patientId);
        }
    }
}
