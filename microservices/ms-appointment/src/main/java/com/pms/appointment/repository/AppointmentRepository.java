package com.pms.appointment.repository;

import com.pms.appointment.model.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Database access for appointments. */
@Repository
public interface AppointmentRepository extends JpaRepository<Appointment,Long>, AppointmentRepositoryCustom {
    Optional<Appointment> findByIdAndPatientId(Long id, Long patientId);

    /** What the doctor or the patient already has in this time, other than the given appointment. */
    @Query("""
            SELECT a FROM Appointment a
            WHERE (a.doctorId = :doctorId OR a.patientId = :patientId)
              AND a.status <> com.pms.models.dto.appointment.AppointmentStatus.CANCELLED
              AND a.startTime < :end AND a.endTime > :start
              AND (:exceptId IS NULL OR a.id <> :exceptId)
            """)
    List<Appointment> findOverlapping(
            Long doctorId, Long patientId, LocalDateTime start, LocalDateTime end, Long exceptId);
}
