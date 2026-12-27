package com.pms.appointment.client;

import com.pms.models.dto.patient.PatientResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/** Feign client for the patient service. Use it through {@link ResilienceClient}. */
@Component
@FeignClient(name = "patient-service")
public interface PatientClient {

  @GetMapping("/v1/patients/{id}")
  PatientResponse findById(@PathVariable Long id);

  /** For doctors, who may see the name of a patient and nothing else. */
  @GetMapping("/v1/patients/{id}/name")
  PatientResponse findName(@PathVariable Long id);
}
