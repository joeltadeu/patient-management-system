package com.pms.appointment.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.pms.appointment.model.Appointment;
import com.pms.models.dto.appointment.AppointmentFilter;
import com.pms.models.dto.appointment.AppointmentStatus;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

@DataJpaTest
class AppointmentRepositoryTest {

  @Autowired private AppointmentRepository repository;

  @BeforeEach
  void setUp() {
    save("a", 1L, 10L, 1, AppointmentStatus.SCHEDULED);
    save("b", 1L, 20L, 2, AppointmentStatus.CANCELLED);
    save("c", 2L, 10L, 3, AppointmentStatus.SCHEDULED);
  }

  @Test
  void listsEverythingOrOnePatientNewestFirst() {
    assertThat(find(null, filter -> {})).containsExactly("c", "b", "a");
    assertThat(find(1L, filter -> {})).containsExactly("b", "a");
  }

  @Test
  void appliesEveryFilter() {
    assertThat(find(null, f -> f.setPatientId(1L))).containsExactly("b", "a");
    assertThat(find(null, f -> f.setDoctorId(10L))).containsExactly("c", "a");
    assertThat(find(null, f -> f.setStatus(AppointmentStatus.CANCELLED))).containsExactly("b");
    assertThat(find(null, f -> f.setStartDate(LocalDate.of(2027, 1, 2)))).containsExactly("c", "b");
    assertThat(find(null, f -> f.setEndDate(LocalDate.of(2027, 1, 2)))).containsExactly("b", "a");
  }

  @Test
  void findsAnAppointmentOnlyForItsPatient() {
    var id = repository.findAll().getFirst().getId();

    assertThat(repository.findByIdAndPatientId(id, 1L)).isPresent();
    assertThat(repository.findByIdAndPatientId(id, 2L)).isEmpty();
  }

  private List<String> find(Long patientId, Consumer<AppointmentFilter> criteria) {
    var filter = new AppointmentFilter();
    criteria.accept(filter);
    var page =
        patientId == null
            ? repository.findAllWithFilters(filter)
            : repository.findAllWithFilters(patientId, filter);
    assertThat(page.getTotalElements()).isEqualTo(page.getNumberOfElements());
    return page.map(Appointment::getTitle).getContent();
  }

  private void save(String title, Long patient, Long doctor, int day, AppointmentStatus status) {
    var start = LocalDateTime.of(2027, 1, day, 10, 0);
    repository.save(
        Appointment.builder()
            .title(title)
            .patientId(patient)
            .doctorId(doctor)
            .startTime(start)
            .endTime(start.plusHours(1))
            .status(status)
            .createdAt(LocalDateTime.of(2026, 1, day, 0, 0))
            .build());
  }
}
