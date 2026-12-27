package com.pms.patient.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.pms.exception.BadRequestException;
import com.pms.exception.NotFoundException;
import com.pms.models.dto.patient.PatientFilter;
import com.pms.login.outbox.LoginOutbox;
import com.pms.patient.model.Patient;
import com.pms.patient.repository.PatientRepository;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;

@ExtendWith(MockitoExtension.class)
class PatientServiceTest {

  @Mock private PatientRepository repository;
  @Mock private LoginOutbox logins;
  @InjectMocks private PatientService service;

  @Test
  void updateWithTheSameEmailLeavesTheLoginAlone() {
    when(repository.findById(1L)).thenReturn(Optional.of(patient()));

    service.update(1L, patient());

    verifyNoInteractions(logins);
  }

  @Test
  void updateRejectsTheEmailOfAnotherPatient() {
    when(repository.findById(1L)).thenReturn(Optional.of(patient()));
    when(repository.existsByEmail("new@pms.ie")).thenReturn(true);

    assertThatThrownBy(() -> service.update(1L, withEmail("new@pms.ie")))
        .isInstanceOf(BadRequestException.class);
    verifyNoInteractions(logins);
  }

  private static Patient withEmail(String email) {
    var patient = patient();
    patient.setEmail(email);
    return patient;
  }

  @Test
  void findByIdFailsWhenMissing() {
    when(repository.findById(1L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.findById(1L)).isInstanceOf(NotFoundException.class);
  }

  @Test
  void findAllUsesTheFilter() {
    var filter = new PatientFilter();
    Page<Patient> page = Page.empty();
    when(repository.findAllWithFilters(filter)).thenReturn(page);

    assertThat(service.findAll(filter)).isSameAs(page);
  }

  @Test
  void insertSavesAndAsksForALogin() {
    var patient = patient();

    service.insert(patient, "Secret@123");

    verify(repository).save(patient);
    verify(logins).create(1L, "ann@pms.ie", "Secret@123");
  }

  @Test
  void insertRejectsADuplicateEmail() {
    when(repository.existsByEmail("ann@pms.ie")).thenReturn(true);

    assertThatThrownBy(() -> service.insert(patient(), "Secret@123"))
        .isInstanceOf(BadRequestException.class);
    verify(repository, never()).save(any());
  }

  @Test
  void updateCopiesTheNewValues() {
    var saved = patient();
    when(repository.findById(1L)).thenReturn(Optional.of(saved));
    var changes = patient();
    changes.setLastName("Changed");
    changes.setEmail("changed@pms.ie");

    service.update(1L, changes);

    verify(repository).save(saved);
    verify(logins).changeEmail(1L, "changed@pms.ie");
    assertThat(saved).isEqualTo(changes);
  }

  @Test
  void deleteAlsoDisablesTheLogin() {
    var patient = patient();
    when(repository.findById(1L)).thenReturn(Optional.of(patient));

    service.delete(1L);

    verify(repository).delete(patient);
    verify(logins).disable(1L);
  }

  private static Patient patient() {
    return Patient.builder()
        .id(1L)
        .firstName("Ann")
        .lastName("Lee")
        .email("ann@pms.ie")
        .address("Dublin")
        .dateOfBirth(LocalDate.of(1990, 1, 1))
        .build();
  }
}
