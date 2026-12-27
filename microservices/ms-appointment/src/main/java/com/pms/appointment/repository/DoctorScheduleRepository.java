package com.pms.appointment.repository;

import com.pms.appointment.model.DoctorSchedule;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/** Locks the schedule of a doctor. */
public interface DoctorScheduleRepository extends Repository<DoctorSchedule, Long> {

  /**
   * Makes others who book the same doctor wait until this transaction ends. It must be the first
   * statement of the transaction, or the ones after it do not see what the others just booked.
   */
  @Modifying
  @Query(
      value =
          "INSERT INTO doctor_schedule (doctor_id) VALUES (:doctorId) "
              + "ON DUPLICATE KEY UPDATE doctor_id = doctor_id",
      nativeQuery = true)
  void lock(Long doctorId);
}
