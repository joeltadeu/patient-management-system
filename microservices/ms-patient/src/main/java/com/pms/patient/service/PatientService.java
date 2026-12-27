package com.pms.patient.service;

import com.pms.exception.BadRequestException;
import com.pms.exception.NotFoundException;
import com.pms.login.outbox.LoginOutbox;
import com.pms.models.dto.patient.PatientFilter;
import com.pms.patient.model.Patient;
import com.pms.patient.repository.PatientRepository;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Patient rules, and what they mean for the login of the patient. */
@Service
@Slf4j
@RequiredArgsConstructor
public class PatientService {

  private final PatientRepository repository;
  private final LoginOutbox logins;

  public Patient findById(Long id) {
    return repository
        .findById(id)
        .orElseThrow(() -> new NotFoundException("Patient with Id %s was not found".formatted(id)));
  }

  public Page<Patient> findAll(PatientFilter filter) {
    return repository.findAllWithFilters(filter);
  }

  /** Saves the patient. The login follows a moment later, through the outbox. */
  @Transactional
  public void insert(Patient patient, String initialPassword) {
    rejectTakenEmail(patient.getEmail());

    patient.setCreatedAt(LocalDateTime.now());
    repository.save(patient);

    logins.create(patient.getId(), patient.getEmail(), initialPassword);
  }

  /** Updates the record. When the email changed, the login follows a moment later. */
  @Transactional
  public void update(Long id, Patient patient) {
    log.info("Before update, checking if the patient exists...");
    var savedPatient = findById(id);
    boolean emailChanged = !savedPatient.getEmail().equals(patient.getEmail());
    if (emailChanged && !savedPatient.getEmail().equalsIgnoreCase(patient.getEmail())) {
      rejectTakenEmail(patient.getEmail());
    }
    savedPatient.setEmail(patient.getEmail());
    savedPatient.setFirstName(patient.getFirstName());
    savedPatient.setLastName(patient.getLastName());
    savedPatient.setAddress(patient.getAddress());
    savedPatient.setDateOfBirth(patient.getDateOfBirth());
    repository.save(savedPatient);

    if (emailChanged) {
      logins.changeEmail(id, patient.getEmail());
    }
  }

  private void rejectTakenEmail(String email) {
    if (repository.existsByEmail(email)) {
      throw new BadRequestException(
          "There is another patient using the same email '%s' informed".formatted(email));
    }
  }

  /** Deletes the record. The login stops working a moment later. */
  @Transactional
  public void delete(Long id) {
    log.info("Before delete, checking if the patient exists...");
    repository.delete(findById(id));
    logins.disable(id);
  }
}
