package com.pms.appointment.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;

/** One row per patient, which a booking locks while it looks for a free time. */
@Entity
@Table(name = "patient_schedule")
@Getter
public class PatientSchedule {
  @Id private Long patientId;
}
