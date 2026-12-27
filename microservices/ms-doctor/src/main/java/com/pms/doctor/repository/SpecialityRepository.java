package com.pms.doctor.repository;

import com.pms.doctor.model.Speciality;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/** Database access for specialities. */
@Repository
public interface SpecialityRepository extends JpaRepository<Speciality, Long> {

  List<Speciality> findAllByOrderByDescription();
}
