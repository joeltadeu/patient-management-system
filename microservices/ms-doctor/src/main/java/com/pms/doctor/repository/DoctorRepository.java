package com.pms.doctor.repository;

import com.pms.doctor.model.Doctor;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

/** Database access for doctors. */
@Repository
public interface DoctorRepository
    extends JpaRepository<Doctor, Long>, JpaSpecificationExecutor<Doctor>, DoctorRepositoryCustom {
  boolean existsByEmail(@NotNull @Email String email);

  /** Reads the specialities in the same query, not in one for each doctor. */
  @Override
  @EntityGraph(attributePaths = "speciality")
  Page<Doctor> findAll(Specification<Doctor> specification, Pageable page);
}
