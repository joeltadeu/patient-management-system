package com.pms.appointment.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;

/** One row per doctor, which a booking locks while it looks for a free time. */
@Entity
@Table(name = "doctor_schedule")
@Getter
public class DoctorSchedule {
  @Id private Long doctorId;
}
