package com.pms.appointment.service;

import com.pms.appointment.config.AppointmentProperties;
import com.pms.appointment.model.Appointment;
import com.pms.appointment.repository.AppointmentRepository;
import com.pms.appointment.repository.DoctorScheduleRepository;
import com.pms.exception.BadRequestException;
import com.pms.exception.ConflictException;
import java.time.LocalDateTime;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Gives an appointment its time, so that a doctor never has two appointments at once. */
@Component
@RequiredArgsConstructor
public class AppointmentScheduler {

  private final AppointmentRepository appointments;
  private final DoctorScheduleRepository schedules;
  private final AppointmentProperties properties;

  /**
   * Saves the appointment at the given time.
   *
   * @param appointment reads the appointment after the doctor is locked, so that it is up to date
   * @throws BadRequestException when the time has passed
   * @throws ConflictException when the doctor has another appointment then
   */
  @Transactional
  public Appointment schedule(
      Long doctorId, LocalDateTime start, Supplier<Appointment> appointment) {
    schedules.lock(doctorId);
    var saved = appointment.get();
    int minutes = properties.getDurationMinutes();
    var end = start.plusMinutes(minutes);

    // An old appointment may still get another title
    if (!start.equals(saved.getStartTime()) && !start.isAfter(now())) {
      throw new BadRequestException("An appointment cannot be in the past");
    }
    if (appointments.isBusy(doctorId, start, end, saved.getId())) {
      throw new ConflictException(
          "The doctor already has an appointment at this time. Choose another time.");
    }

    saved.setDoctorId(doctorId);
    saved.setStartTime(start);
    saved.setEndTime(end);
    saved.setDuration(minutes);
    return appointments.save(saved);
  }

  private LocalDateTime now() {
    return LocalDateTime.now(properties.getTimeZone());
  }
}
