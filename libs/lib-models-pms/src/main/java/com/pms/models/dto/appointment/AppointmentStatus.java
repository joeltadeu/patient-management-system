package com.pms.models.dto.appointment;

/** Life cycle of an appointment. The names are stored in the database. */
public enum AppointmentStatus {
  SCHEDULED,
  CONFIRMED,
  COMPLETED,
  CANCELLED,
  PENDING,
}
