package com.pms.patient.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.pms.exception.BadRequestException;
import com.pms.exception.NotFoundException;
import com.pms.exception.ServiceUnavailableException;
import com.pms.models.dto.auth.ChangeEmailRequest;
import com.pms.models.dto.auth.CreateUserRequest;
import com.pms.models.dto.patient.PatientFilter;
import com.pms.patient.client.AuthClient;
import com.pms.patient.model.Patient;
import com.pms.patient.repository.PatientRepository;
import feign.FeignException;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;

@ExtendWith(MockitoExtension.class)
class PatientServiceTest {

  @Mock private PatientRepository repository;
  @Mock private AuthClient authClient;
  @InjectMocks private PatientService service;

  @Test
  void updateWithTheSameEmailLeavesTheLoginAlone() {
    when(repository.findById(1L)).thenReturn(Optional.of(patient()));

    service.update(1L, patient());

    verifyNoInteractions(authClient);
  }

  @Test
  void updateRejectsTheEmailOfAnotherPatient() {
    when(repository.findById(1L)).thenReturn(Optional.of(patient()));
    when(repository.existsByEmail("new@pms.ie")).thenReturn(true);

    assertThatThrownBy(() -> service.update(1L, withEmail("new@pms.ie")))
        .isInstanceOf(BadRequestException.class);
    verifyNoInteractions(authClient);
  }

  /** Any exception makes the surrounding transaction roll the update back. */
  @Test
  void updateFailsWhenTheLoginEmailCannotChange() {
    when(repository.findById(1L)).thenAnswer(call -> Optional.of(patient()));
    doThrow(mock(FeignException.BadRequest.class), new IllegalStateException("down"))
        .when(authClient)
        .changeEmail(1L, "ROLE_PATIENT", new ChangeEmailRequest("new@pms.ie"));

    assertThatThrownBy(() -> service.update(1L, withEmail("new@pms.ie")))
        .isInstanceOf(BadRequestException.class);
    assertThatThrownBy(() -> service.update(1L, withEmail("new@pms.ie")))
        .isInstanceOf(ServiceUnavailableException.class);
  }

  @Test
  void insertRejectsTheEmailOfAnotherLogin() {
    when(authClient.createUser(any())).thenThrow(mock(FeignException.BadRequest.class));

    assertThatThrownBy(() -> service.insert(patient(), "Secret@123"))
        .isInstanceOf(BadRequestException.class);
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
  void insertSavesAndCreatesTheLogin() {
    var patient = patient();

    service.insert(patient, "Secret@123");

    verify(repository).save(patient);
    var user = ArgumentCaptor.forClass(CreateUserRequest.class);
    verify(authClient).createUser(user.capture());
    assertThat(user.getValue())
        .isEqualTo(new CreateUserRequest("ann@pms.ie", "Secret@123", "ROLE_PATIENT", 1L));
  }

  @Test
  void insertRejectsADuplicateEmail() {
    when(repository.existsByEmail("ann@pms.ie")).thenReturn(true);

    assertThatThrownBy(() -> service.insert(patient(), "Secret@123"))
        .isInstanceOf(BadRequestException.class);
    verify(repository, never()).save(any());
  }

  /** The exception makes the surrounding transaction roll the insert back. */
  @Test
  void insertFailsWhenTheLoginCannotBeCreated() {
    when(authClient.createUser(any())).thenThrow(new IllegalStateException("down"));

    assertThatThrownBy(() -> service.insert(patient(), "Secret@123"))
        .isInstanceOf(ServiceUnavailableException.class);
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
    verify(authClient).changeEmail(1L, "ROLE_PATIENT", new ChangeEmailRequest("changed@pms.ie"));
    assertThat(saved).isEqualTo(changes);
  }

  @Test
  void deleteAlsoDisablesTheLogin() {
    var patient = patient();
    when(repository.findById(1L)).thenReturn(Optional.of(patient));

    service.delete(1L);

    verify(repository).delete(patient);
    verify(authClient).disableUser(1L, "ROLE_PATIENT");
  }

  @Test
  void deleteSucceedsEvenIfTheLoginCannotBeDisabled() {
    when(repository.findById(1L)).thenReturn(Optional.of(patient()));
    doThrow(new IllegalStateException("down")).when(authClient).disableUser(1L, "ROLE_PATIENT");

    assertThatNoException().isThrownBy(() -> service.delete(1L));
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
