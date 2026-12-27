package com.pms.appointment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.pms.appointment.client.ResilienceClient;
import com.pms.appointment.config.AppointmentProperties;
import com.pms.appointment.controller.mapper.AppointmentMapper;
import com.pms.appointment.model.Appointment;
import com.pms.appointment.repository.AppointmentRepository;
import com.pms.appointment.repository.DoctorScheduleRepository;
import com.pms.appointment.repository.PatientScheduleRepository;
import com.pms.exception.ConflictException;
import com.pms.exception.NotFoundException;
import com.pms.exception.ServiceUnavailableException;
import com.pms.models.dto.appointment.AppointmentFilter;
import com.pms.models.dto.appointment.AppointmentRequest;
import com.pms.models.dto.appointment.AppointmentStatus;
import com.pms.models.dto.appointment.AppointmentType;
import com.pms.models.dto.appointment.CancelAppointmentRequest;
import com.pms.models.dto.doctor.DoctorResponse;
import com.pms.models.dto.patient.PatientResponse;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceTest {

  private static final LocalDateTime START = LocalDateTime.of(2099, 1, 1, 10, 0);

  @Mock private AppointmentRepository repository;
  @Mock private ResilienceClient client;
  @Mock private DoctorScheduleRepository doctorSchedules;
  @Mock private PatientScheduleRepository patientSchedules;

  private final AppointmentProperties properties = new AppointmentProperties();
  private AppointmentService service;

  @BeforeEach
  void setUp() {
    service =
        new AppointmentService(
            repository,
            new AppointmentMapper(),
            client,
            new AppointmentScheduler(
                repository, doctorSchedules, patientSchedules, properties));
  }

  @Test
  void insertSchedulesForTheConfiguredDuration() {
    properties.setDurationMinutes(45);
    when(client.validateDoctor(2L)).thenReturn(doctor("Bob"));
    when(client.validatePatient(1L)).thenReturn(patient("Ann"));
    when(repository.save(any())).thenAnswer(call -> call.getArgument(0));

    var saved = service.insert(appointment(null));

    assertThat(saved.getStatus()).isEqualTo(AppointmentStatus.SCHEDULED);
    assertThat(saved.getEndTime()).isEqualTo(START.plusMinutes(45));
    assertThat(saved.getDuration()).isEqualTo(45);
    assertThat(saved.getCreatedAt()).isNotNull();
    verify(repository).save(saved);
  }

  @Test
  void nothingIsSavedWhenTheDoctorCannotBeVerified() {
    when(client.validateDoctor(2L)).thenThrow(new ServiceUnavailableException("down"));

    assertThatThrownBy(() -> service.insert(appointment(null)))
        .isInstanceOf(ServiceUnavailableException.class);
    verify(repository, never()).save(any());
  }

  @Test
  void updateReschedulesAScheduledAppointment() {
    var saved = appointment(AppointmentStatus.SCHEDULED);
    when(client.validateDoctor(2L)).thenReturn(doctor("Bob"));
    when(client.validatePatient(1L)).thenReturn(patient("Ann"));
    when(repository.findByIdAndPatientId(5L, 1L)).thenReturn(Optional.of(saved));

    service.update(
        5L, 1L, new AppointmentRequest(
            2L, START.plusDays(1), AppointmentType.VACCINATION, "New title", "New text"));

    assertThat(saved.getStartTime()).isEqualTo(START.plusDays(1));
    assertThat(saved.getEndTime()).isEqualTo(START.plusDays(1).plusMinutes(60));
    assertThat(saved.getTitle()).isEqualTo("New title");
    assertThat(saved.getType()).isEqualTo(AppointmentType.VACCINATION);
    verify(repository).save(saved);
  }

  @Test
  void cancelRecordsReasonAndTime() {
    var saved = appointment(AppointmentStatus.SCHEDULED);
    when(repository.findByIdAndPatientId(5L, 1L)).thenReturn(Optional.of(saved));

    service.cancel(5L, 1L, reason());

    assertThat(saved.getStatus()).isEqualTo(AppointmentStatus.CANCELLED);
    assertThat(saved.getCancellationReason()).isEqualTo("ill");
    assertThat(saved.getCancellationTime()).isNotNull();
  }

  @Test
  void deleteRemovesAScheduledAppointment() {
    var saved = appointment(AppointmentStatus.SCHEDULED);
    when(repository.findByIdAndPatientId(5L, 1L)).thenReturn(Optional.of(saved));

    service.delete(1L, 5L);

    verify(repository).delete(saved);
  }

  @Test
  void onlyScheduledAppointmentsCanChange() {
    when(client.validateDoctor(2L)).thenReturn(doctor("Bob"));
    when(client.validatePatient(1L)).thenReturn(patient("Ann"));
    when(repository.findByIdAndPatientId(5L, 1L))
        .thenReturn(Optional.of(appointment(AppointmentStatus.CANCELLED)));
    var request = new AppointmentRequest(2L, START, null, null, null);

    assertThatThrownBy(() -> service.cancel(5L, 1L, reason())).isInstanceOf(ConflictException.class);
    assertThatThrownBy(() -> service.delete(1L, 5L)).isInstanceOf(ConflictException.class);
    assertThatThrownBy(() -> service.update(5L, 1L, request)).isInstanceOf(ConflictException.class);
    verify(repository, never()).save(any());
  }

  @Test
  void anotherPatientsAppointmentIsNotFound() {
    when(repository.findByIdAndPatientId(5L, 9L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.findByIdEnriched(9L, 5L)).isInstanceOf(NotFoundException.class);
  }

  @Test
  void enrichesWithDoctorAndPatient() {
    when(repository.findByIdAndPatientId(5L, 1L))
        .thenReturn(Optional.of(appointment(AppointmentStatus.SCHEDULED)));
    when(client.fetchDoctor(2L)).thenReturn(doctor("Bob"));
    when(client.fetchPatient(1L)).thenReturn(patient("Ann"));

    var response = service.findByIdEnriched(1L, 5L);

    assertThat(response.getDoctor().getFirstName()).isEqualTo("Bob");
    assertThat(response.getPatient().getFirstName()).isEqualTo("Ann");
    assertThat(response.getDoctorId()).isNull();
  }

  @Test
  void fallsBackToIdsWhenDetailsAreUnavailable() {
    when(repository.findByIdAndPatientId(5L, 1L))
        .thenReturn(Optional.of(appointment(AppointmentStatus.SCHEDULED)));
    when(client.fetchDoctor(2L)).thenReturn(doctor(null));
    when(client.fetchPatient(1L)).thenReturn(patient(null));

    var response = service.findByIdEnriched(1L, 5L);

    assertThat(response.getDoctor()).isNull();
    assertThat(response.getDoctorId()).isEqualTo(2L);
    assertThat(response.getPatientId()).isEqualTo(1L);
  }

  @Test
  void listsFetchEachDoctorAndPatientOnce() {
    var filter = new AppointmentFilter();
    var page =
        new PageImpl<>(
            List.of(
                appointment(AppointmentStatus.SCHEDULED), appointment(AppointmentStatus.CANCELLED)));
    when(repository.findAllWithFilters(filter)).thenReturn(page);
    when(repository.findAllWithFilters(1L, filter)).thenReturn(page);
    when(client.fetchDoctor(2L)).thenReturn(doctor("Bob"));
    when(client.fetchPatient(1L)).thenReturn(patient("Ann"));

    assertThat(service.findAll(filter).getContent()).hasSize(2);
    assertThat(service.findAllByPatientId(1L, filter).getContent())
        .allSatisfy(a -> assertThat(a.getDoctor().getFirstName()).isEqualTo("Bob"));
    verify(client, times(2)).fetchDoctor(2L); // once per list, not once per appointment
    verify(client, times(2)).fetchPatient(1L);
  }

  @Test
  void aDoctorSeesOnlyTheNamesOfTheirPatients() {
    var filter = new AppointmentFilter();
    filter.setDoctorId(99L); // must not win over the id that was checked
    when(repository.findAllWithFilters(filter))
        .thenReturn(new PageImpl<>(List.of(appointment(AppointmentStatus.SCHEDULED))));
    when(client.fetchDoctor(2L)).thenReturn(doctor("Bob"));
    when(client.fetchPatientName(1L)).thenReturn(patient("Ann"));

    var found = service.findAllByDoctorId(2L, filter).getContent().getFirst();

    assertThat(filter.getDoctorId()).isEqualTo(2L);
    assertThat(found.getPatient().getFirstName()).isEqualTo("Ann");
    verify(client, never()).fetchPatient(any());
  }

  private static Appointment appointment(AppointmentStatus status) {
    return Appointment.builder()
        .id(5L)
        .patientId(1L)
        .doctorId(2L)
        .startTime(START)
        .status(status)
        .build();
  }

  private static CancelAppointmentRequest reason() {
    var request = new CancelAppointmentRequest();
    request.setReason("ill");
    return request;
  }

  private static DoctorResponse doctor(String firstName) {
    var doctor = new DoctorResponse();
    doctor.setId(2L);
    doctor.setFirstName(firstName);
    return doctor;
  }

  private static PatientResponse patient(String firstName) {
    var patient = new PatientResponse();
    patient.setId(1L);
    patient.setFirstName(firstName);
    return patient;
  }
}
