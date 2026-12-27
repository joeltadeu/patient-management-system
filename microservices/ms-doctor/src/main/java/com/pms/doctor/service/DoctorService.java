package com.pms.doctor.service;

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
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Doctor rules, keeping each doctor in step with a login account in the auth service. */
@Service
@Slf4j
@RequiredArgsConstructor
public class DoctorService {

  private static final String ROLE_DOCTOR = "ROLE_DOCTOR";

  private final DoctorRepository doctorRepository;
  private final SpecialityRepository specialityRepository;
  private final AuthClient authClient;

  public Doctor findById(Long id) {
    return doctorRepository
        .findById(id)
        .orElseThrow(() -> new NotFoundException("Doctor with Id %s was not found".formatted(id)));
  }

  public Page<Doctor> findAll(DoctorFilter filter) {
    return doctorRepository.findAllWithFilters(filter);
  }

  /** Every doctor by name, for someone who chooses one. */
  public Page<Doctor> findAllByName(PmsFilter page) {
    return doctorRepository.findAllByOrderByLastNameAscFirstNameAsc(
        PageRequest.of(page.getPageNumber(), page.getPageSize()));
  }

  public List<Speciality> findSpecialities() {
    return specialityRepository.findAllByOrderByDescription();
  }

  /**
   * Saves the doctor domain record then creates an auth account in ms-auth. Both operations must
   * succeed — if ms-auth is unreachable the whole request fails and the DB insert is rolled back,
   * keeping domain data and auth data in sync.
   */
  @Transactional
  public void insert(Doctor doctor, String initialPassword) {
    rejectTakenEmail(doctor.getEmail());

    doctor.setSpeciality(findSpeciality(doctor.getSpeciality().getId()));
    doctor.setCreatedAt(LocalDateTime.now());
    doctorRepository.save(doctor);

    log.info("Doctor saved with id={}. Creating auth account...", doctor.getId());
    try {
      authClient.createUser(
          CreateUserRequest.builder()
              .email(doctor.getEmail())
              .password(initialPassword)
              .role(ROLE_DOCTOR)
              .domainId(doctor.getId())
              .build());
      log.info("Auth account created for doctorId={}", doctor.getId());
    } catch (FeignException.BadRequest e) {
      throw emailOfAnotherLogin(doctor.getEmail());
    } catch (Exception e) {
      log.error(
          "Failed to create auth account for doctorId={}: {}", doctor.getId(), e.getMessage());
      throw new ServiceUnavailableException(
          "Doctor was not saved, because the login could not be created. "
              + "Please try again or contact support.");
    }
  }

  /**
   * Updates the record, and the email of the login when it changed. If ms-auth cannot change the
   * login, the exception rolls the record back, so both always have the same email.
   */
  @Transactional
  public void update(Long id, Doctor doctor) {
    log.info("Before update, checking if the doctor exists...");
    var savedDoctor = findById(id);
    boolean emailChanged = !savedDoctor.getEmail().equals(doctor.getEmail());
    if (emailChanged && !savedDoctor.getEmail().equalsIgnoreCase(doctor.getEmail())) {
      rejectTakenEmail(doctor.getEmail());
    }
    savedDoctor.setEmail(doctor.getEmail());
    savedDoctor.setFirstName(doctor.getFirstName());
    savedDoctor.setLastName(doctor.getLastName());
    savedDoctor.setPhone(doctor.getPhone());
    savedDoctor.setDepartment(doctor.getDepartment());
    savedDoctor.setSpeciality(findSpeciality(doctor.getSpeciality().getId()));
    savedDoctor.setTitle(doctor.getTitle());
    doctorRepository.save(savedDoctor);

    if (emailChanged) {
      changeLoginEmail(id, doctor.getEmail());
    }
  }

  private void changeLoginEmail(Long id, String email) {
    try {
      authClient.changeEmail(id, ROLE_DOCTOR, new ChangeEmailRequest(email));
      log.info("Login email changed for doctorId={}", id);
    } catch (FeignException.BadRequest e) {
      throw emailOfAnotherLogin(email);
    } catch (Exception e) {
      log.error("Failed to change the login email for doctorId={}: {}", id, e.getMessage());
      throw new ServiceUnavailableException(
          "Nothing was changed, because the login email could not be changed. Please try again.");
    }
  }

  private void rejectTakenEmail(String email) {
    if (doctorRepository.existsByEmail(email)) {
      throw new BadRequestException(
          "There is another doctor using the same email '%s' informed".formatted(email));
    }
  }

  /** A login can also belong to someone else, or to a person who was deleted. */
  private static BadRequestException emailOfAnotherLogin(String email) {
    return new BadRequestException("Another login already uses the email '%s'".formatted(email));
  }

  private Speciality findSpeciality(Long id) {
    return specialityRepository
        .findById(id)
        .orElseThrow(() -> new BadRequestException("Speciality not found with id: " + id));
  }

  /** Deletes the doctor domain record and soft-disables their auth account. */
  @Transactional
  public void delete(Long id) {
    log.info("Before delete, checking if the doctor exists...");
    final var doctor = findById(id);
    doctorRepository.delete(doctor);

    try {
      authClient.disableUser(doctor.getId(), ROLE_DOCTOR);
      log.info("Auth account disabled for doctorId={}", doctor.getId());
    } catch (Exception e) {
      // Auth disable failure is non-fatal for deletion — log and continue.
      // The account can be manually disabled if needed.
      log.warn(
          "Could not disable auth account for doctorId={}: {}", doctor.getId(), e.getMessage());
    }
  }
}
