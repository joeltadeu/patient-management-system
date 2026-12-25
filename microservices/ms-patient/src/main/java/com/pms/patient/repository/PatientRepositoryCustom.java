package com.pms.patient.repository;

import com.pms.models.dto.patient.PatientFilter;
import com.pms.patient.model.Patient;
import org.springframework.data.domain.Page;

/** Patient queries whose conditions depend on the filters given. */
public interface PatientRepositoryCustom {
  Page<Patient> findAllWithFilters(PatientFilter filter);
}
