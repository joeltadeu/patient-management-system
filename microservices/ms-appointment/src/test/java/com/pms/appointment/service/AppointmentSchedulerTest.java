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
    book(3L, TEN);
    assertThat(repository.count()).isEqualTo(4);
  }

  @Test
  void ofManyWhoBookTogetherOneSucceeds() throws Exception {
    Callable<Boolean> attempt =
        () -> {
          try {
            book(DOCTOR, TEN);
            return true;
          } catch (ConflictException e) {
            return false;
          }
        };

    int booked = 0;
    try (var threads = Executors.newFixedThreadPool(8)) {
      for (var result : threads.invokeAll(IntStream.range(0, 8).mapToObj(i -> attempt).toList())) {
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

    var moved = scheduler.schedule(DOCTOR, TEN.plusMinutes(30), () -> saved);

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
    var old = appointment();
    old.setStartTime(yesterday);
    old.setEndTime(yesterday.plusHours(1));
    old.setDoctorId(DOCTOR);
    var saved = repository.save(old);

    assertThat(scheduler.schedule(DOCTOR, yesterday, () -> saved).getStartTime())
        .isEqualTo(yesterday);
    assertThatThrownBy(() -> scheduler.schedule(DOCTOR, yesterday.plusHours(2), () -> saved))
        .isInstanceOf(BadRequestException.class);
  }

  private void assertTaken(LocalDateTime start) {
    assertThatThrownBy(() -> book(DOCTOR, start)).isInstanceOf(ConflictException.class);
  }

  private Appointment book(Long doctorId, LocalDateTime start) {
    return scheduler.schedule(doctorId, start, AppointmentSchedulerTest::appointment);
  }

  private static Appointment appointment() {
    return Appointment.builder().patientId(1L).status(AppointmentStatus.SCHEDULED).build();
  }
}
