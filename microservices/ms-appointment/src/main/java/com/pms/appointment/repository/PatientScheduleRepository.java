package com.pms.appointment.repository;

import com.pms.appointment.model.PatientSchedule;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/** Locks the schedule of a patient. */
public interface PatientScheduleRepository extends Repository<PatientSchedule, Long> {

  /**
   * Makes other bookings of the same patient wait until this transaction ends. Call it right after
   * {@link DoctorScheduleRepository#lock}, always in that order, so that two bookings never wait
   * for each other.
   */
  @Modifying
  @Query(
      value =
          "INSERT INTO patient_schedule (patient_id) VALUES (:patientId) "
              + "ON DUPLICATE KEY UPDATE patient_id = patient_id",
      nativeQuery = true)
  void lock(Long patientId);
}
