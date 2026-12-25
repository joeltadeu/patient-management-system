package com.pms.doctor.repository;

import com.pms.doctor.model.Speciality;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/** Database access for specialities. */
@Repository
public interface SpecialityRepository extends JpaRepository<Speciality, Long> {}
