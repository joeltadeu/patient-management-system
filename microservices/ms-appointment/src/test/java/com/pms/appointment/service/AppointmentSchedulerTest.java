package com.pms.appointment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.pms.appointment.config.AppointmentProperties;
import com.pms.appointment.model.Appointment;
import com.pms.appointment.repository.AppointmentRepository;
import com.pms.exception.BadRequestException;
import com.pms.exception.ConflictException;
import com.pms.models.dto.appointment.AppointmentStatus;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Without a transaction around each test, so that bookings compete as they do for real. */
@DataJpaTest
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@Import({AppointmentScheduler.class, AppointmentProperties.class})
class AppointmentSchedulerTest {

  private static final Long DOCTOR = 2L;
  private static final Long PATIENT = 1L;
  private static final Long OTHER_PATIENT = 9L;
  private static final LocalDateTime TEN = LocalDateTime.of(2099, 1, 1, 10, 0);

  @Autowired private AppointmentScheduler scheduler;
  @Autowired private AppointmentRepository repository;
  @Autowired private AppointmentProperties properties;

  @AfterEach
  void tearDown() {
    repository.deleteAll();
  }

  @Test
  void setsDoctorAndTimes() {
    var saved = book(DOCTOR, TEN);

    assertThat(saved.getId()).isNotNull();
    assertThat(saved.getDoctorId()).isEqualTo(DOCTOR);
    assertThat(saved.getStartTime()).isEqualTo(TEN);
    assertThat(saved.getEndTime()).isEqualTo(TEN.plusHours(1));
    assertThat(saved.getDuration()).isEqualTo(60);
  }

  @Test
  void aDoctorIsNeverBookedTwiceAtOnce() {
    book(DOCTOR, TEN);

    assertTaken(TEN);
    assertTaken(TEN.minusMinutes(59));
    assertTaken(TEN.plusMinutes(59));
    // right before, right after, and another doctor
    book(DOCTOR, TEN.minusHours(1));
    book(DOCTOR, TEN.plusHours(1));
    book(3L, OTHER_PATIENT, TEN);
    assertThat(repository.count()).isEqualTo(4);
  }

  @Test
  void aPatientIsNeverBookedWithTwoDoctorsAtOnce() {
    book(DOCTOR, TEN);

    assertThatThrownBy(() -> book(3L, PATIENT, TEN.plusMinutes(59)))
        .isInstanceOf(ConflictException.class)
        .hasMessageContaining("The patient already has");
    book(3L, PATIENT, TEN.plusHours(1)); // right after
    assertThat(repository.count()).isEqualTo(2);
  }

  @Test
  void ofManyWhoBookOneDoctorTogetherOneSucceeds() throws Exception {
    assertOneSucceeds(i -> book(DOCTOR, 100L + i, TEN));
  }

  @Test
  void ofManyDoctorsBookedTogetherForOnePatientOneSucceeds() throws Exception {
    assertOneSucceeds(i -> book(100L + i, PATIENT, TEN));
  }

  private void assertOneSucceeds(IntConsumer booking) throws Exception {
    IntFunction<Callable<Boolean>> attempt =
        i -> () -> {
          try {
            booking.accept(i);
            return true;
          } catch (ConflictException e) {
            return false;
          }
        };

    int booked = 0;
    try (var threads = Executors.newFixedThreadPool(8)) {
      for (var result : threads.invokeAll(IntStream.range(0, 8).mapToObj(attempt).toList())) {
        booked += result.get() ? 1 : 0;
      }
    }

    assertThat(booked).isEqualTo(1);
    assertThat(repository.count()).isEqualTo(1);
  }

  @Test
  void aCancelledAppointmentLeavesItsTimeFree() {
    var cancelled = book(DOCTOR, TEN);
    cancelled.setStatus(AppointmentStatus.CANCELLED);
    repository.save(cancelled);

    assertThat(book(DOCTOR, TEN).getId()).isNotNull();
  }

  @Test
  void anAppointmentDoesNotStandInItsOwnWay() {
    var saved = book(DOCTOR, TEN);

    var moved = scheduler.schedule(DOCTOR, PATIENT, TEN.plusMinutes(30), () -> saved);

    assertThat(moved.getStartTime()).isEqualTo(TEN.plusMinutes(30));
  }

  @Test
  void thePastCannotBeBooked() {
    var now = LocalDateTime.now(properties.getTimeZone());

    assertThatThrownBy(() -> book(DOCTOR, now.minusMinutes(1)))
        .isInstanceOf(BadRequestException.class);
    assertThat(book(DOCTOR, now.plusMinutes(5)).getId()).isNotNull();
  }

  @Test
  void anOldAppointmentCanBeCorrectedButNotMovedWithinThePast() {
    var yesterday =
        LocalDateTime.now(properties.getTimeZone()).minusDays(1).truncatedTo(ChronoUnit.SECONDS);
    var old = appointment(PATIENT);
    old.setStartTime(yesterday);
    old.setEndTime(yesterday.plusHours(1));
    old.setDoctorId(DOCTOR);
    var saved = repository.save(old);

    assertThat(scheduler.schedule(DOCTOR, PATIENT, yesterday, () -> saved).getStartTime())
        .isEqualTo(yesterday);
    assertThatThrownBy(() -> scheduler.schedule(DOCTOR, PATIENT, yesterday.plusHours(2), () -> saved))
        .isInstanceOf(BadRequestException.class);
  }

  private void assertTaken(LocalDateTime start) {
    assertThatThrownBy(() -> book(DOCTOR, start)).isInstanceOf(ConflictException.class)
        .hasMessageContaining("The doctor already has");
  }

  private Appointment book(Long doctorId, LocalDateTime start) {
    return book(doctorId, PATIENT, start);
  }

  private Appointment book(Long doctorId, Long patientId, LocalDateTime start) {
    return scheduler.schedule(doctorId, patientId, start, () -> appointment(patientId));
  }

  private static Appointment appointment(Long patientId) {
    return Appointment.builder().patientId(patientId).status(AppointmentStatus.SCHEDULED).build();
  }
}
