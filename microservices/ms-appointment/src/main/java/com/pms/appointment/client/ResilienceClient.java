package com.pms.appointment.client;

import com.pms.exception.NotFoundException;
import com.pms.exception.ServiceUnavailableException;
import com.pms.models.dto.doctor.DoctorResponse;
import com.pms.models.dto.patient.PatientResponse;
import feign.FeignException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Calls the doctor and patient services with retry and circuit breaking.
 *
 * <p>Retry wraps the circuit breaker, so the fallback is declared on {@code @Retry} only. A fallback
 * on the circuit breaker would answer the first failure itself and no retry would ever happen.
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class ResilienceClient {

  private static final String DOCTOR_CB = "doctorClient";
  private static final String PATIENT_CB = "patientClient";

  private final DoctorClient doctorClient;
  private final PatientClient patientClient;

  // ── Soft fetches — used by reads, fallback returns an id-only shell ───────

  @Retry(name = DOCTOR_CB, fallbackMethod = "fetchDoctorFallback")
  @CircuitBreaker(name = DOCTOR_CB)
  public DoctorResponse fetchDoctor(Long doctorId) {
    log.debug("Fetching doctor id={}", doctorId);
    return doctorClient.findById(doctorId);
  }

  // ── Soft fallbacks (reads) ────────────────────────────────────────────────

  public DoctorResponse fetchDoctorFallback(Long doctorId, Throwable ex) {
    log.warn(
            "Doctor service unavailable for doctorId={}. Falling back to id-only. Cause: {}",
            doctorId,
            ex.getMessage());
    var fallback = new DoctorResponse();
    fallback.setId(doctorId);
    return fallback;
  }

  @Retry(name = PATIENT_CB, fallbackMethod = "fetchPatientFallback")
  @CircuitBreaker(name = PATIENT_CB)
  public PatientResponse fetchPatient(Long patientId) {
    log.debug("Fetching patient id={}", patientId);
    return patientClient.findById(patientId);
  }

  @Retry(name = PATIENT_CB, fallbackMethod = "fetchPatientFallback")
  @CircuitBreaker(name = PATIENT_CB)
  public PatientResponse fetchPatientName(Long patientId) {
    log.debug("Fetching name of patient id={}", patientId);
    return patientClient.findName(patientId);
  }

  // ── Hard validates — used by writes, fallback throws 503 ─────────────────

  @Retry(name = DOCTOR_CB, fallbackMethod = "validateDoctorFallback")
  @CircuitBreaker(name = DOCTOR_CB)
  public DoctorResponse validateDoctor(Long doctorId) {
    log.debug("Validating doctor id={}", doctorId);
    return doctorClient.findById(doctorId);
  }

  @Retry(name = PATIENT_CB, fallbackMethod = "validatePatientFallback")
  @CircuitBreaker(name = PATIENT_CB)
  public PatientResponse validatePatient(Long patientId) {
    log.debug("Validating patient id={}", patientId);
    return patientClient.findById(patientId);
  }



  public PatientResponse fetchPatientFallback(Long patientId, Throwable ex) {
    log.warn(
        "Patient service unavailable for patientId={}. Falling back to id-only. Cause: {}",
        patientId,
        ex.getMessage());
    var fallback = new PatientResponse();
    fallback.setId(patientId);
    return fallback;
  }

  // ── Hard fallbacks (writes) ───────────────────────────────────────────────

  /** The service answered that the doctor does not exist, which is the caller's mistake: 404. */
  public DoctorResponse validateDoctorFallback(Long doctorId, FeignException.NotFound ex) {
    throw new NotFoundException("Doctor with Id %d was not found".formatted(doctorId));
  }

  public DoctorResponse validateDoctorFallback(Long doctorId, Throwable ex) {
    log.error(
        "Doctor service unavailable for doctorId={}. Blocking write. Cause: {}",
        doctorId,
        ex.getMessage());
    throw new ServiceUnavailableException(
        "Doctor service is currently unavailable. Cannot validate doctor id %d. Please try again later."
            .formatted(doctorId));
  }

  /** The service answered that the patient does not exist, which is the caller's mistake: 404. */
  public PatientResponse validatePatientFallback(Long patientId, FeignException.NotFound ex) {
    throw new NotFoundException("Patient with Id %d was not found".formatted(patientId));
  }

  public PatientResponse validatePatientFallback(Long patientId, Throwable ex) {
    log.error(
        "Patient service unavailable for patientId={}. Blocking write. Cause: {}",
        patientId,
        ex.getMessage());
    throw new ServiceUnavailableException(
        "Patient service is currently unavailable. Cannot validate patient id %d. Please try again later."
            .formatted(patientId));
  }
}
