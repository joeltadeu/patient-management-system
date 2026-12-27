package com.pms.doctor.service;

import com.pms.doctor.model.Doctor;
import com.pms.doctor.model.Speciality;
import com.pms.doctor.repository.DoctorRepository;
import com.pms.doctor.repository.DoctorSearch;
import com.pms.doctor.repository.SpecialityRepository;
import com.pms.exception.BadRequestException;
import com.pms.exception.NotFoundException;
import com.pms.login.outbox.LoginOutbox;
import com.pms.models.dto.doctor.DoctorFilter;
import com.pms.models.dto.doctor.DoctorNameFilter;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Doctor rules, and what they mean for the login of the doctor. */
@Service
@Slf4j
@RequiredArgsConstructor
public class DoctorService {

  private static final Sort BY_NAME = Sort.by("lastName", "firstName", "id");

  private final DoctorRepository doctorRepository;
  private final SpecialityRepository specialityRepository;
  private final LoginOutbox logins;

  public Doctor findById(Long id) {
    return doctorRepository
        .findById(id)
        .orElseThrow(() -> new NotFoundException("Doctor with Id %s was not found".formatted(id)));
  }

  public Page<Doctor> findAll(DoctorFilter filter) {
    return doctorRepository.findAllWithFilters(filter);
  }

  /** Sorted by name, for someone who chooses a doctor. */
  public Page<Doctor> findAllByName(DoctorNameFilter filter) {
    return doctorRepository.findAll(
        DoctorSearch.matching(filter.getSearch()),
        PageRequest.of(filter.getPageNumber(), filter.getPageSize(), BY_NAME));
  }

  public List<Speciality> findSpecialities() {
    return specialityRepository.findAllByOrderByDescription();
  }

  /** Saves the doctor. The login follows a moment later, through the outbox. */
  @Transactional
  public void insert(Doctor doctor, String initialPassword) {
    rejectTakenEmail(doctor.getEmail());

    doctor.setSpeciality(findSpeciality(doctor.getSpeciality().getId()));
    doctor.setCreatedAt(LocalDateTime.now());
    doctorRepository.save(doctor);

    logins.create(doctor.getId(), doctor.getEmail(), initialPassword);
  }

  /** Updates the record. When the email changed, the login follows a moment later. */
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
      logins.changeEmail(id, doctor.getEmail());
    }
  }

  private void rejectTakenEmail(String email) {
    if (doctorRepository.existsByEmail(email)) {
      throw new BadRequestException(
          "There is another doctor using the same email '%s' informed".formatted(email));
    }
  }

  private Speciality findSpeciality(Long id) {
    return specialityRepository
        .findById(id)
        .orElseThrow(() -> new BadRequestException("Speciality not found with id: " + id));
  }

  /** Deletes the record. The login stops working a moment later. */
  @Transactional
  public void delete(Long id) {
    log.info("Before delete, checking if the doctor exists...");
    doctorRepository.delete(findById(id));
    logins.disable(id);
  }
}
