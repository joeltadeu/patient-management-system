package com.pms.doctor.service;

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

import com.pms.doctor.client.AuthClient;
import com.pms.doctor.model.Doctor;
import com.pms.doctor.model.Speciality;
import com.pms.doctor.repository.DoctorRepository;
import com.pms.doctor.repository.SpecialityRepository;
import com.pms.exception.BadRequestException;
import com.pms.exception.NotFoundException;
import com.pms.exception.ServiceUnavailableException;
import com.pms.models.dto.auth.ChangeEmailRequest;
import com.pms.models.dto.auth.CreateUserRequest;
import com.pms.models.dto.PmsFilter;
import com.pms.models.dto.doctor.DoctorFilter;
import feign.FeignException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

@ExtendWith(MockitoExtension.class)
class DoctorServiceTest {

  @Mock private DoctorRepository repository;
  @Mock private SpecialityRepository specialityRepository;
  @Mock private AuthClient authClient;
  @InjectMocks private DoctorService service;

  @Test
  void namesAndSpecialitiesComeFromTheRepository() {
    Page<Doctor> page = Page.empty();
    when(repository.findAllByOrderByLastNameAscFirstNameAsc(PageRequest.of(0, 10))).thenReturn(page);
    var specialities = List.of(new Speciality());
    when(specialityRepository.findAllByOrderByDescription()).thenReturn(specialities);

    assertThat(service.findAllByName(new PmsFilter())).isSameAs(page);
    assertThat(service.findSpecialities()).isSameAs(specialities);
  }

  @Test
  void updateWithTheSameEmailLeavesTheLoginAlone() {
    when(repository.findById(1L)).thenReturn(Optional.of(doctor()));
    when(specialityRepository.findById(2L)).thenReturn(Optional.of(new Speciality()));

    service.update(1L, doctor());

    verifyNoInteractions(authClient);
  }

  @Test
  void updateRejectsTheEmailOfAnotherDoctor() {
    when(repository.findById(1L)).thenReturn(Optional.of(doctor()));
    when(repository.existsByEmail("new@pms.ie")).thenReturn(true);

    assertThatThrownBy(() -> service.update(1L, withEmail("new@pms.ie")))
        .isInstanceOf(BadRequestException.class);
    verifyNoInteractions(authClient);
  }

  /** Any exception makes the surrounding transaction roll the update back. */
  @Test
  void updateFailsWhenTheLoginEmailCannotChange() {
    when(repository.findById(1L)).thenAnswer(call -> Optional.of(doctor()));
    when(specialityRepository.findById(2L)).thenReturn(Optional.of(new Speciality()));
    doThrow(mock(FeignException.BadRequest.class), new IllegalStateException("down"))
        .when(authClient)
        .changeEmail(1L, "ROLE_DOCTOR", new ChangeEmailRequest("new@pms.ie"));

    assertThatThrownBy(() -> service.update(1L, withEmail("new@pms.ie")))
        .isInstanceOf(BadRequestException.class);
    assertThatThrownBy(() -> service.update(1L, withEmail("new@pms.ie")))
        .isInstanceOf(ServiceUnavailableException.class);
  }

  @Test
  void insertRejectsTheEmailOfAnotherLogin() {
    when(specialityRepository.findById(2L)).thenReturn(Optional.of(new Speciality()));
    when(authClient.createUser(any())).thenThrow(mock(FeignException.BadRequest.class));

    assertThatThrownBy(() -> service.insert(doctor(), "Secret@123"))
        .isInstanceOf(BadRequestException.class);
  }

  private static Doctor withEmail(String email) {
    var doctor = doctor();
    doctor.setEmail(email);
    return doctor;
  }

  @Test
  void findByIdFailsWhenMissing() {
    when(repository.findById(1L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.findById(1L)).isInstanceOf(NotFoundException.class);
  }

  @Test
  void findAllUsesTheFilter() {
    var filter = new DoctorFilter();
    Page<Doctor> page = Page.empty();
    when(repository.findAllWithFilters(filter)).thenReturn(page);

    assertThat(service.findAll(filter)).isSameAs(page);
  }

  @Test
  void insertSavesAndCreatesTheLogin() {
    when(specialityRepository.findById(2L)).thenReturn(Optional.of(new Speciality()));
    var doctor = doctor();

    service.insert(doctor, "Secret@123");

    verify(repository).save(doctor);
    var user = ArgumentCaptor.forClass(CreateUserRequest.class);
    verify(authClient).createUser(user.capture());
    assertThat(user.getValue())
        .isEqualTo(new CreateUserRequest("ann@pms.ie", "Secret@123", "ROLE_DOCTOR", 1L));
  }

  @Test
  void insertRejectsADuplicateEmail() {
    when(repository.existsByEmail("ann@pms.ie")).thenReturn(true);

    assertThatThrownBy(() -> service.insert(doctor(), "Secret@123"))
        .isInstanceOf(BadRequestException.class);
    verify(repository, never()).save(any());
  }

  @Test
  void insertRejectsAnUnknownSpeciality() {
    when(specialityRepository.findById(2L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.insert(doctor(), "Secret@123"))
        .isInstanceOf(BadRequestException.class);
  }

  /** The exception makes the surrounding transaction roll the insert back. */
  @Test
  void insertFailsWhenTheLoginCannotBeCreated() {
    when(specialityRepository.findById(2L)).thenReturn(Optional.of(new Speciality()));
    when(authClient.createUser(any())).thenThrow(new IllegalStateException("down"));

    assertThatThrownBy(() -> service.insert(doctor(), "Secret@123"))
        .isInstanceOf(ServiceUnavailableException.class);
  }

  @Test
  void updateCopiesTheNewValues() {
    var saved = doctor();
    when(repository.findById(1L)).thenReturn(Optional.of(saved));
    var changes = doctor();
    changes.setLastName("Changed");
    changes.setEmail("changed@pms.ie");

    when(specialityRepository.findById(2L)).thenReturn(Optional.of(changes.getSpeciality()));

    service.update(1L, changes);

    verify(repository).save(saved);
    verify(authClient).changeEmail(1L, "ROLE_DOCTOR", new ChangeEmailRequest("changed@pms.ie"));
    assertThat(saved).isEqualTo(changes);
  }

  @Test
  void updateRejectsAnUnknownSpeciality() {
    when(repository.findById(1L)).thenReturn(Optional.of(doctor()));

    assertThatThrownBy(() -> service.update(1L, doctor())).isInstanceOf(BadRequestException.class);
    verify(repository, never()).save(any());
  }

  @Test
  void deleteAlsoDisablesTheLogin() {
    var doctor = doctor();
    when(repository.findById(1L)).thenReturn(Optional.of(doctor));

    service.delete(1L);

    verify(repository).delete(doctor);
    verify(authClient).disableUser(1L, "ROLE_DOCTOR");
  }

  @Test
  void deleteSucceedsEvenIfTheLoginCannotBeDisabled() {
    when(repository.findById(1L)).thenReturn(Optional.of(doctor()));
    doThrow(new IllegalStateException("down")).when(authClient).disableUser(1L, "ROLE_DOCTOR");

    assertThatNoException().isThrownBy(() -> service.delete(1L));
  }

  private static Doctor doctor() {
    return Doctor.builder()
        .id(1L)
        .firstName("Ann")
        .lastName("Lee")
        .title("Dr.")
        .email("ann@pms.ie")
        .phone("1")
        .department("Primary Care")
        .speciality(Speciality.builder().id(2L).description("Primary Care").build())
        .build();
  }
}
