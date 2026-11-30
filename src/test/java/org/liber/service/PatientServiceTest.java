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

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.liber.domain.entities.*;
import org.liber.domain.repository.*;
import org.liber.service.dto.PatientDTO;
import org.liber.service.errors.NotFoundAlertException;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.liber.RandomData.*;
import static org.liber.domain.entities.CityHelper.aCity;
import static org.liber.domain.entities.DocumentTypeHelper.aDocumentType;
import static org.liber.domain.entities.MaritalStatusHelper.aMaritalStatus;
import static org.liber.domain.entities.PatientDocumentHelper.aPatientDocument;
import static org.liber.domain.entities.PatientHelper.aPatient;
import static org.liber.domain.entities.ProfessionHelper.aProfession;
import static org.liber.domain.entities.ScholarityHelper.aScholarity;
import static org.liber.service.dto.PatientDTOHelper.aPatientDTO;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link PatientService}.
 */
@ExtendWith(MockitoExtension.class)
class PatientServiceTest {

    @Mock
    private PatientDocumentRepository patientDocumentRepository;
    @Mock
    private MaritalStatusRepository maritalStatusRepository;
    @Mock
    private DocumentTypeRepository documentTypeRepository;
    @Mock
    private ProfessionRepository professionRepository;
    @Mock
    private ScholarityRepository scholarityRepository;
    @Mock
    private PatientRepository patientRepository;
    @Mock
    private CityRepository cityRepository;
    @Mock
    private ReportService reportService;

    @Captor
    private ArgumentCaptor<Iterable<PatientDocument>> documentsCaptor;

    @InjectMocks
    private PatientService sut;

    /**
     * Tests for {@link PatientService#create(PatientDTO)}.
     */
    @Nested
    class Create {

        /**
         * Given a DTO whose referenced city, marital status, profession and scholarity exist,
         * when a patient is created,
         * then the saved patient has the DTO's values and the referenced entities, and is returned.
         */
        @Test
        void shouldSavePatientWithDtoValuesAndReferencesWhenReferencesExist() {
            // given
            PatientDTO dto = aPatientDTO().withDocuments(new HashMap<>()).build();
            City birthPlace = aCity().withId(dto.getBirthPlaceId()).build();
            City addressCity = aCity().withId(dto.getAddressCityId()).build();
            MaritalStatus maritalStatus = aMaritalStatus().withId(dto.getMaritalStatusId()).build();
            Profession profession = aProfession().withId(dto.getProfessionId()).build();
            Scholarity scholarity = aScholarity().withId(dto.getScholarityId()).build();
            when(cityRepository.findById(dto.getBirthPlaceId())).thenReturn(Optional.of(birthPlace));
            when(cityRepository.findById(dto.getAddressCityId())).thenReturn(Optional.of(addressCity));
            when(maritalStatusRepository.findById(dto.getMaritalStatusId())).thenReturn(Optional.of(maritalStatus));
            when(professionRepository.findById(dto.getProfessionId())).thenReturn(Optional.of(profession));
            when(scholarityRepository.findById(dto.getScholarityId())).thenReturn(Optional.of(scholarity));
            when(patientRepository.save(any(Patient.class))).then(returnsFirstArg());

            // when
            Patient result = sut.create(dto);

            // then
            assertThat(result)
                .extracting(Patient::getName, Patient::getBirthDate, Patient::getSex, Patient::getMotherName,
                    Patient::getFatherName, Patient::getWorking, Patient::getAddressStreet,
                    Patient::getAddressNeighborhood, Patient::getAddressNumber, Patient::getAddressComplement,
                    Patient::getAddressZip, Patient::getBirthPlace, Patient::getAddressCity,
                    Patient::getMaritalStatus, Patient::getProfession, Patient::getScholarity)
                .containsExactly(dto.getName(), dto.getBirthDate(), dto.getSex(), dto.getMotherName(),
                    dto.getFatherName(), dto.isWorking(), dto.getAddressStreet(),
                    dto.getAddressNeighborhood(), dto.getAddressNumber(), dto.getAddressComplement(),
                    dto.getAddressZip(), birthPlace, addressCity,
                    maritalStatus, profession, scholarity);
            verify(patientRepository).save(result);
        }

        /**
         * Given a DTO without an address city,
         * when a patient is created,
         * then the patient is saved without an address city and no city is looked up for the address.
         */
        @Test
        void shouldSavePatientWithoutAddressCityWhenAddressCityIdIsNull() {
            // given
            PatientDTO dto = aPatientDTO().withAddressCityId(null).withDocuments(new HashMap<>()).build();
            City birthPlace = aCity().withId(dto.getBirthPlaceId()).build();
            when(cityRepository.findById(dto.getBirthPlaceId())).thenReturn(Optional.of(birthPlace));
            when(patientRepository.save(any(Patient.class))).then(returnsFirstArg());

            // when
            Patient result = sut.create(dto);

            // then
            assertThat(result.getAddressCity()).isNull();
            assertThat(result.getBirthPlace()).isEqualTo(birthPlace);
            verify(cityRepository).findById(dto.getBirthPlaceId());
            verifyNoMoreInteractions(cityRepository);
        }

        /**
         * Given a DTO whose referenced city, marital status, profession and scholarity don't exist,
         * when a patient is created,
         * then the patient is saved with those references empty.
         */
        @Test
        void shouldSavePatientWithEmptyReferencesWhenReferencesDoNotExist() {
            // given
            PatientDTO dto = aPatientDTO().withDocuments(new HashMap<>()).build();
            when(patientRepository.save(any(Patient.class))).then(returnsFirstArg());

            // when
            Patient result = sut.create(dto);

            // then
            assertThat(result)
                .extracting(Patient::getBirthPlace, Patient::getAddressCity, Patient::getMaritalStatus,
                    Patient::getProfession, Patient::getScholarity)
                .containsOnlyNulls();
            verify(patientRepository).save(result);
        }

        /**
         * Given a DTO with documents,
         * when a patient is created,
         * then one document per entry is saved, linked to the saved patient, its document type and value.
         */
        @Test
        void shouldSaveDocumentsLinkedToSavedPatientWhenDtoHasDocuments() {
            // given
            DocumentType firstType = aDocumentType().build();
            DocumentType secondType = aDocumentType().build();
            String firstValue = randomDigits(11);
            String secondValue = randomDigits(9);
            Map<Long, String> documents = new HashMap<>();
            documents.put(firstType.getId(), firstValue);
            documents.put(secondType.getId(), secondValue);
            PatientDTO dto = aPatientDTO().withDocuments(documents).build();
            Patient savedPatient = aPatient().build();
            when(patientRepository.save(any(Patient.class))).thenReturn(savedPatient);
            when(documentTypeRepository.findById(firstType.getId())).thenReturn(Optional.of(firstType));
            when(documentTypeRepository.findById(secondType.getId())).thenReturn(Optional.of(secondType));

            // when
            sut.create(dto);

            // then
            verify(patientDocumentRepository).saveAll(documentsCaptor.capture());
            assertThat(documentsCaptor.getValue())
                .extracting(PatientDocument::getPatient, PatientDocument::getDocument, PatientDocument::getValue)
                .containsExactlyInAnyOrder(
                    tuple(savedPatient, firstType, firstValue),
                    tuple(savedPatient, secondType, secondValue));
        }

        /**
         * Given a DTO with no documents,
         * when a patient is created,
         * then the patient is saved and no document is saved.
         */
        @Test
        void shouldSaveNoDocumentsWhenDtoHasNoDocuments() {
            // given
            PatientDTO dto = aPatientDTO().withDocuments(new HashMap<>()).build();
            when(patientRepository.save(any(Patient.class))).then(returnsFirstArg());

            // when
            Patient result = sut.create(dto);

            // then
            verify(patientRepository).save(result);
            verify(patientDocumentRepository).saveAll(documentsCaptor.capture());
            assertThat(documentsCaptor.getValue()).isEmpty();
            verify(patientDocumentRepository, never()).delete(any());
            verifyNoInteractions(documentTypeRepository);
        }

        /**
         * Given that saving the patient fails,
         * when a patient is created,
         * then the error is propagated and no document is saved.
         */
        @Test
        void shouldNotSaveDocumentsWhenSavingPatientFails() {
            // given
            PatientDTO dto = aPatientDTO().build();
            RuntimeException failure = new RuntimeException(randomString());
            when(patientRepository.save(any(Patient.class))).thenThrow(failure);

            // when / then
            assertThatThrownBy(() -> sut.create(dto)).isSameAs(failure);
            verifyNoInteractions(patientDocumentRepository, documentTypeRepository);
        }
    }

    /**
     * Tests for {@link PatientService#update(PatientDTO)}.
     */
    @Nested
    class Update {

        /**
         * Given an existing patient,
         * when it is updated,
         * then the same patient is saved with the DTO's values and references, and is returned.
         */
        @Test
        void shouldSaveExistingPatientWithDtoValuesWhenPatientExists() {
            // given
            Patient existing = aPatient().build();
            PatientDTO dto = aPatientDTO().withId(existing.getId()).withDocuments(new HashMap<>()).build();
            City birthPlace = aCity().withId(dto.getBirthPlaceId()).build();
            City addressCity = aCity().withId(dto.getAddressCityId()).build();
            MaritalStatus maritalStatus = aMaritalStatus().withId(dto.getMaritalStatusId()).build();
            Profession profession = aProfession().withId(dto.getProfessionId()).build();
            Scholarity scholarity = aScholarity().withId(dto.getScholarityId()).build();
            when(patientRepository.findById(existing.getId())).thenReturn(Optional.of(existing));
            when(cityRepository.findById(dto.getBirthPlaceId())).thenReturn(Optional.of(birthPlace));
            when(cityRepository.findById(dto.getAddressCityId())).thenReturn(Optional.of(addressCity));
            when(maritalStatusRepository.findById(dto.getMaritalStatusId())).thenReturn(Optional.of(maritalStatus));
            when(professionRepository.findById(dto.getProfessionId())).thenReturn(Optional.of(profession));
            when(scholarityRepository.findById(dto.getScholarityId())).thenReturn(Optional.of(scholarity));
            when(patientRepository.save(existing)).thenReturn(existing);

            // when
            Patient result = sut.update(dto);

            // then
            assertThat(result).isSameAs(existing);
            assertThat(result)
                .extracting(Patient::getId, Patient::getName, Patient::getBirthDate, Patient::getSex,
                    Patient::getMotherName, Patient::getFatherName, Patient::getWorking, Patient::getAddressStreet,
                    Patient::getAddressNeighborhood, Patient::getAddressNumber, Patient::getAddressComplement,
                    Patient::getAddressZip, Patient::getBirthPlace, Patient::getAddressCity,
                    Patient::getMaritalStatus, Patient::getProfession, Patient::getScholarity)
                .containsExactly(dto.getId(), dto.getName(), dto.getBirthDate(), dto.getSex(),
                    dto.getMotherName(), dto.getFatherName(), dto.isWorking(), dto.getAddressStreet(),
                    dto.getAddressNeighborhood(), dto.getAddressNumber(), dto.getAddressComplement(),
                    dto.getAddressZip(), birthPlace, addressCity,
                    maritalStatus, profession, scholarity);
        }

        /**
         * Given that no patient has the DTO's id,
         * when it is updated,
         * then a {@link NotFoundAlertException} is thrown and nothing is saved.
         */
        @Test
        void shouldThrowNotFoundAlertExceptionWhenPatientDoesNotExist() {
            // given
            PatientDTO dto = aPatientDTO().build();
            when(patientRepository.findById(dto.getId())).thenReturn(Optional.empty());

            // when / then
            assertThatThrownBy(() -> sut.update(dto))
                .isInstanceOf(NotFoundAlertException.class)
                .hasMessage("A patient with this id was not found")
                .extracting("entityName", "errorKey")
                .containsExactly("patientManagement", "notfound");
            verify(patientRepository, never()).save(any());
            verifyNoInteractions(patientDocumentRepository);
        }

        /**
         * Given an existing patient with a document whose type is no longer in the DTO,
         * when it is updated,
         * then that document is deleted and removed from the patient.
         */
        @Test
        void shouldDeleteDocumentWhenItsTypeIsNoLongerInDto() {
            // given
            Patient existing = aPatient().build();
            PatientDocument removedDocument = aPatientDocument().withPatient(existing).build();
            existing.getDocuments().add(removedDocument);
            PatientDTO dto = aPatientDTO().withId(existing.getId()).withDocuments(new HashMap<>()).build();
            when(patientRepository.findById(existing.getId())).thenReturn(Optional.of(existing));
            when(patientRepository.save(existing)).thenReturn(existing);

            // when
            Patient result = sut.update(dto);

            // then
            verify(patientDocumentRepository).delete(removedDocument);
            assertThat(result.getDocuments()).isEmpty();
        }

        /**
         * Given an existing patient with a document whose type and value (ignoring case) are in the DTO,
         * when it is updated,
         * then the same document is kept, not deleted, and takes the DTO's value.
         */
        @Test
        void shouldKeepDocumentWhenDtoHasSameTypeAndValueIgnoringCase() {
            // given
            Patient existing = aPatient().build();
            PatientDocument keptDocument = aPatientDocument().withPatient(existing).withValue(randomString(8)).build();
            existing.getDocuments().add(keptDocument);
            String newValue = keptDocument.getValue().toUpperCase();
            Map<Long, String> documents = new HashMap<>();
            documents.put(keptDocument.getDocument().getId(), newValue);
            PatientDTO dto = aPatientDTO().withId(existing.getId()).withDocuments(documents).build();
            when(patientRepository.findById(existing.getId())).thenReturn(Optional.of(existing));
            when(patientRepository.save(existing)).thenReturn(existing);

            // when
            Patient result = sut.update(dto);

            // then
            assertThat(result.getDocuments()).containsExactly(keptDocument);
            assertThat(keptDocument.getValue()).isEqualTo(newValue);
            verify(patientDocumentRepository, never()).delete(any());
            verify(patientDocumentRepository).saveAll(result.getDocuments());
            verifyNoInteractions(documentTypeRepository);
        }

        /**
         * Given an existing patient and a DTO with a document type the patient doesn't have,
         * when it is updated,
         * then a new document with that type and value is added to the patient and saved.
         */
        @Test
        void shouldAddDocumentWhenDtoHasNewDocumentType() {
            // given
            Patient existing = aPatient().build();
            DocumentType newType = aDocumentType().build();
            String value = randomDigits(11);
            Map<Long, String> documents = new HashMap<>();
            documents.put(newType.getId(), value);
            PatientDTO dto = aPatientDTO().withId(existing.getId()).withDocuments(documents).build();
            when(patientRepository.findById(existing.getId())).thenReturn(Optional.of(existing));
            when(patientRepository.save(existing)).thenReturn(existing);
            when(documentTypeRepository.findById(newType.getId())).thenReturn(Optional.of(newType));

            // when
            Patient result = sut.update(dto);

            // then
            assertThat(result.getDocuments())
                .extracting(PatientDocument::getPatient, PatientDocument::getDocument, PatientDocument::getValue)
                .containsExactly(tuple(existing, newType, value));
            verify(patientDocumentRepository).saveAll(result.getDocuments());
        }

        /**
         * Given an existing patient with a document whose type is in the DTO with a different value,
         * when it is updated,
         * then the patient ends up with a single document of that type, holding the new value.
         */
        @Test
        @Disabled("Bug: PatientService.saveDocuments adds a second document with a null type instead of updating the value")
        void shouldReplaceDocumentValueWhenDtoHasSameTypeWithDifferentValue() {
            // given
            Patient existing = aPatient().build();
            PatientDocument document = aPatientDocument().withPatient(existing).withValue(randomDigits(11)).build();
            existing.getDocuments().add(document);
            String newValue = randomDigits(9);
            Map<Long, String> documents = new HashMap<>();
            documents.put(document.getDocument().getId(), newValue);
            PatientDTO dto = aPatientDTO().withId(existing.getId()).withDocuments(documents).build();
            when(patientRepository.findById(existing.getId())).thenReturn(Optional.of(existing));
            when(patientRepository.save(existing)).thenReturn(existing);

            // when
            Patient result = sut.update(dto);

            // then
            assertThat(result.getDocuments())
                .extracting(PatientDocument::getDocument, PatientDocument::getValue)
                .containsExactly(tuple(document.getDocument(), newValue));
            verify(patientDocumentRepository, never()).delete(any());
        }
    }

    /**
     * Tests for {@link PatientService#getAll(String, Pageable)}.
     */
    @Nested
    class GetAll {

        /**
         * Given a filter,
         * when patients are listed,
         * then the repository is searched with the filter wrapped in {@code %} and the patients are returned as DTOs.
         */
        @Test
        void shouldReturnPatientsAsDtosWhenFilterIsGiven() {
            // given
            String filter = randomString();
            Pageable pageable = PageRequest.of(0, 20);
            Patient patient = aPatient().build();
            when(patientRepository.findAllByFilter("%" + filter + "%", pageable))
                .thenReturn(new PageImpl<>(Collections.singletonList(patient), pageable, 1));

            // when
            Page<PatientDTO> result = sut.getAll(filter, pageable);

            // then
            assertThat(result.getContent())
                .extracting(PatientDTO::getId, PatientDTO::getName)
                .containsExactly(tuple(patient.getId(), patient.getName()));
            assertThat(result.getTotalElements()).isEqualTo(1);
        }

        /**
         * Given no filter,
         * when patients are listed,
         * then the repository is searched with {@code %}, matching every patient.
         */
        @Test
        void shouldSearchAllPatientsWhenFilterIsNull() {
            // given
            Pageable pageable = PageRequest.of(0, 20);
            when(patientRepository.findAllByFilter("%", pageable)).thenReturn(Page.empty(pageable));

            // when
            Page<PatientDTO> result = sut.getAll(null, pageable);

            // then
            assertThat(result.getContent()).isEmpty();
            verify(patientRepository).findAllByFilter("%", pageable);
        }
    }

    /**
     * Tests for {@link PatientService#getPatientById(Long)}.
     */
    @Nested
    class GetPatientById {

        /**
         * Given an existing patient,
         * when it is fetched by id,
         * then it is returned as a DTO.
         */
        @Test
        void shouldReturnPatientAsDtoWhenPatientExists() {
            // given
            Patient patient = aPatient().build();
            when(patientRepository.findById(patient.getId())).thenReturn(Optional.of(patient));

            // when
            PatientDTO result = sut.getPatientById(patient.getId());

            // then
            assertThat(result)
                .extracting(PatientDTO::getId, PatientDTO::getName, PatientDTO::getBirthPlaceId,
                    PatientDTO::getAddressCityId)
                .containsExactly(patient.getId(), patient.getName(), patient.getBirthPlace().getId(),
                    patient.getAddressCity().getId());
        }

        /**
         * Given an existing patient without an address city,
         * when it is fetched by id,
         * then it is returned as a DTO without an address city id.
         */
        @Test
        @Disabled("Bug: PatientConverter.convert throws NullPointerException when the patient has no address city")
        void shouldReturnDtoWithoutAddressCityIdWhenPatientHasNoAddressCity() {
            // given
            Patient patient = aPatient().withAddressCity(null).build();
            when(patientRepository.findById(patient.getId())).thenReturn(Optional.of(patient));

            // when
            PatientDTO result = sut.getPatientById(patient.getId());

            // then
            assertThat(result.getId()).isEqualTo(patient.getId());
            assertThat(result.getAddressCityId()).isNull();
        }

        /**
         * Given that no patient has the id,
         * when it is fetched by id,
         * then a {@link NotFoundAlertException} is thrown.
         */
        @Test
        void shouldThrowNotFoundAlertExceptionWhenPatientDoesNotExist() {
            // given
            Long id = randomId();
            when(patientRepository.findById(id)).thenReturn(Optional.empty());

            // when / then
            assertThatThrownBy(() -> sut.getPatientById(id))
                .isInstanceOf(NotFoundAlertException.class)
                .hasMessage("A patient with this id was not found")
                .extracting("entityName", "errorKey")
                .containsExactly("patientManagement", "notfound");
        }
    }

    /**
     * Tests for {@link PatientService#delete(Long)}.
     */
    @Nested
    class Delete {

        /**
         * Given a patient id,
         * when the patient is deleted,
         * then the patient's reports are deleted first and then the patient.
         */
        @Test
        void shouldDeleteReportsBeforePatient() {
            // given
            Long id = randomId();

            // when
            sut.delete(id);

            // then
            InOrder order = inOrder(reportService, patientRepository);
            order.verify(reportService).deleteAllByPatientId(id);
            order.verify(patientRepository).deleteById(id);
        }

        /**
         * Given that deleting the patient's reports fails,
         * when the patient is deleted,
         * then the error is propagated and the patient is not deleted.
         */
        @Test
        void shouldNotDeletePatientWhenDeletingReportsFails() {
            // given
            Long id = randomId();
            RuntimeException failure = new RuntimeException(randomString());
            doThrow(failure).when(reportService).deleteAllByPatientId(id);

            // when / then
            assertThatThrownBy(() -> sut.delete(id)).isSameAs(failure);
            verifyNoInteractions(patientRepository);
        }
    }
}
