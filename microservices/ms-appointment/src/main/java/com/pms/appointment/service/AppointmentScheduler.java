package com.pms.appointment.service;

import com.pms.appointment.config.AppointmentProperties;
import com.pms.appointment.model.Appointment;
import com.pms.appointment.repository.AppointmentRepository;
import com.pms.appointment.repository.DoctorScheduleRepository;
import com.pms.appointment.repository.PatientScheduleRepository;
import com.pms.exception.BadRequestException;
import com.pms.exception.ConflictException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Gives an appointment its time, so that nobody has two appointments at once. */
@Component
@RequiredArgsConstructor
public class AppointmentScheduler {

  private final AppointmentRepository appointments;
  private final DoctorScheduleRepository doctorSchedules;
  private final PatientScheduleRepository patientSchedules;
  private final AppointmentProperties properties;

  /**
   * Saves the appointment at the given time.
   *
   * @param appointment reads the appointment after both people are locked, so that it is up to date
   * @throws BadRequestException when the time has passed
   * @throws ConflictException when the doctor or the patient has another appointment then
   */
  @Transactional
  public Appointment schedule(
      Long doctorId, Long patientId, LocalDateTime start, Supplier<Appointment> appointment) {
    doctorSchedules.lock(doctorId);
    patientSchedules.lock(patientId);
    var saved = appointment.get();
    int minutes = properties.getDurationMinutes();
    var end = start.plusMinutes(minutes);

    // An old appointment may still get another title
    if (!start.equals(saved.getStartTime()) && !start.isAfter(now())) {
      throw new BadRequestException("An appointment cannot be in the past");
    }
    rejectOverlap(
        doctorId, appointments.findOverlapping(doctorId, patientId, start, end, saved.getId()));

    saved.setDoctorId(doctorId);
    saved.setStartTime(start);
    saved.setEndTime(end);
    saved.setDuration(minutes);
    return appointments.save(saved);
  }

  private static void rejectOverlap(Long doctorId, List<Appointment> overlapping) {
    if (overlapping.isEmpty()) {
      return;
    }
    boolean doctorIsBusy = overlapping.stream().anyMatch(a -> doctorId.equals(a.getDoctorId()));
    throw new ConflictException(
        "The %s already has an appointment at this time. Choose another time."
            .formatted(doctorIsBusy ? "doctor" : "patient"));
  }

  private LocalDateTime now() {
    return LocalDateTime.now(properties.getTimeZone());
  }
}
