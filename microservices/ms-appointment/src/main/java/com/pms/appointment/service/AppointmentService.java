package com.pms.appointment.service;

import com.pms.appointment.client.ResilienceClient;
import com.pms.appointment.controller.mapper.AppointmentMapper;
import com.pms.appointment.model.Appointment;
import com.pms.appointment.repository.AppointmentRepository;
import com.pms.exception.ConflictException;
import com.pms.exception.NotFoundException;
import com.pms.models.dto.appointment.AppointmentFilter;
import com.pms.models.dto.appointment.AppointmentRequest;
import com.pms.models.dto.appointment.AppointmentResponse;
import com.pms.models.dto.appointment.AppointmentStatus;
import com.pms.models.dto.appointment.CancelAppointmentRequest;
import com.pms.models.dto.doctor.DoctorResponse;
import com.pms.models.dto.patient.PatientResponse;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;

/**
 * Appointment rules: the doctor and patient must exist, and only scheduled appointments can change.
 * {@link AppointmentScheduler} checks the time.
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class AppointmentService {

  private final AppointmentRepository repository;
  private final AppointmentMapper mapper;
  private final ResilienceClient resilienceClient;
  private final AppointmentScheduler scheduler;

  // ── Enriched reads (soft fallback — degrade gracefully) ───────────────────

  public AppointmentResponse findByIdEnriched(Long patientId, Long id) {
    var appointment = findById(id, patientId);
    DoctorResponse doctor = resilienceClient.fetchDoctor(appointment.getDoctorId());
    PatientResponse patient = resilienceClient.fetchPatient(appointment.getPatientId());
    return mapper.toAppointmentResponse(appointment, doctor, patient);
  }

  public Page<AppointmentResponse> findAll(AppointmentFilter filter) {
    return enrich(repository.findAllWithFilters(filter), resilienceClient::fetchPatient);
  }

  public Page<AppointmentResponse> findAllByPatientId(Long patientId, AppointmentFilter filter) {
    return enrich(repository.findAllWithFilters(patientId, filter), resilienceClient::fetchPatient);
  }

  /** The appointments of one doctor, who sees the name of each patient and no other detail. */
  public Page<AppointmentResponse> findAllByDoctorId(Long doctorId, AppointmentFilter filter) {
    filter.setDoctorId(doctorId); // the checked id wins over one sent as a filter
    return enrich(repository.findAllWithFilters(filter), resilienceClient::fetchPatientName);
  }

  private Page<AppointmentResponse> enrich(
      Page<Appointment> page, Function<Long, PatientResponse> fetchPatient) {
    var doctors = fetchOnce(page, Appointment::getDoctorId, resilienceClient::fetchDoctor);
    var patients = fetchOnce(page, Appointment::getPatientId, fetchPatient);
    return page.map(
        appointment ->
            mapper.toAppointmentResponse(
                appointment,
                doctors.get(appointment.getDoctorId()),
                patients.get(appointment.getPatientId())));
  }

  /** Calls the other service once for each person, not once for each appointment. */
  private static <T> Map<Long, T> fetchOnce(
      Page<Appointment> page, Function<Appointment, Long> id, Function<Long, T> fetch) {
    return page.stream().map(id).distinct().collect(Collectors.toMap(Function.identity(), fetch));
  }

  // ── Writes (hard fail — no write without a verified doctor and patient) ───

  public Appointment insert(Appointment appointment) {
    // Both must succeed — a write with an unverified reference is data corruption.
    // validateDoctor/validatePatient retry then throw ServiceUnavailableException
    // if the downstream is still unreachable, which maps to HTTP 503.
    var doctor = resilienceClient.validateDoctor(appointment.getDoctorId());
    var patient = resilienceClient.validatePatient(appointment.getPatientId());

    var start = appointment.getStartTime();
    appointment.setStartTime(null); // it has none until the scheduler accepts it
    appointment.setPatientId(patient.getId());
    appointment.setCreatedAt(LocalDateTime.now());
    appointment.setStatus(AppointmentStatus.SCHEDULED);
    return scheduler.schedule(doctor.getId(), patient.getId(), start, () -> appointment);
  }

  public Appointment update(Long id, Long patientId, AppointmentRequest request) {
    var doctor = resilienceClient.validateDoctor(request.getDoctorId());
    var patient = resilienceClient.validatePatient(patientId);

    return scheduler.schedule(
        doctor.getId(),
        patient.getId(),
        request.getStartTime(),
        () -> {
          var appointment = findById(id, patient.getId());
          validateScheduledStatus(appointment, "updated");
          appointment.setType(request.getType());
          appointment.setTitle(request.getTitle());
          appointment.setDescription(request.getDescription());
          return appointment;
        });
  }

  // ── Standard CRUD ─────────────────────────────────────────────────────────

  public Appointment findById(Long id, Long patientId) {
    return repository
        .findByIdAndPatientId(id, patientId)
        .orElseThrow(
            () -> new NotFoundException("Appointment with Id %s was not found".formatted(id)));
  }

  public Appointment cancel(
      Long id, Long patientId, CancelAppointmentRequest cancelAppointmentRequest) {
    log.info("Cancelling appointment {} for patient {}...", id, patientId);

    var appointment = findById(id, patientId);
    validateScheduledStatus(appointment, "cancelled");

    appointment.setCancellationReason(cancelAppointmentRequest.getReason());
    appointment.setCancellationTime(LocalDateTime.now());
    appointment.setLastUpdated(LocalDateTime.now());
    appointment.setStatus(AppointmentStatus.CANCELLED);

    repository.save(appointment);
    return appointment;
  }

  public void delete(Long patientId, Long id) {
    log.info("Deleting appointment {} for patient {}...", id, patientId);

    var appointment = findById(id, patientId);
    validateScheduledStatus(appointment, "deleted");

    log.info("Appointment {} deleted successfully.", id);
    repository.delete(appointment);
  }

  private void validateScheduledStatus(Appointment appointment, String action) {
    if (!AppointmentStatus.SCHEDULED.equals(appointment.getStatus())) {
      throw new ConflictException(
          "Appointment cannot be %s because it is not in the SCHEDULED state. Current status: '%s'."
              .formatted(action, appointment.getStatus()));
    }
  }
}
