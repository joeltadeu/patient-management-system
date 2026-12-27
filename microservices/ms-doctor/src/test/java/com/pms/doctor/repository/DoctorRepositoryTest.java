package com.pms.doctor.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.pms.doctor.model.Doctor;
import com.pms.doctor.model.Speciality;
import com.pms.models.dto.doctor.DoctorFilter;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

@DataJpaTest
class DoctorRepositoryTest {

  @Autowired private DoctorRepository repository;
  @Autowired private SpecialityRepository specialities;

  @BeforeEach
  void setUp() {
    var cardiology = specialities.save(Speciality.builder().description("Cardiology").build());
    var oncology = specialities.save(Speciality.builder().description("Oncology").build());
    save("Ann", "Lee", cardiology, 1);
    save("Anna", "Smith", oncology, 2);
    save("Bob", "Lee", oncology, 3);
  }

  @Test
  void namesAndSpecialitiesAreSorted() {
    assertThat(repository.findAllByOrderByLastNameAscFirstNameAsc(PageRequest.of(0, 10)))
        .extracting(Doctor::getFirstName)
        .containsExactly("Ann", "Bob", "Anna");
    assertThat(specialities.findAllByOrderByDescription())
        .extracting(Speciality::getDescription)
        .containsExactly("Cardiology", "Oncology");
  }

  @Test
  void withoutFiltersReturnsEveryoneNewestFirst() {
    assertThat(find(filter -> {})).containsExactly("Bob Lee", "Anna Smith", "Ann Lee");
  }

  @Test
  void filtersIgnoreCaseAndMatchPartially() {
    assertThat(find(filter -> filter.setFirstName("ANN"))).containsExactly("Anna Smith", "Ann Lee");
    assertThat(find(filter -> filter.setLastName("lee"))).containsExactly("Bob Lee", "Ann Lee");
    assertThat(find(filter -> filter.setEmail("bob."))).containsExactly("Bob Lee");
    assertThat(find(filter -> filter.setSpeciality("cardio"))).containsExactly("Ann Lee");
  }

  @Test
  void pagesTheResultAndCountsEverything() {
    var filter = new DoctorFilter();
    filter.setPageNumber(1);
    filter.setPageSize(2);

    var page = repository.findAllWithFilters(filter);

    assertThat(page.getContent()).extracting(Doctor::getFirstName).containsExactly("Ann");
    assertThat(page.getTotalElements()).isEqualTo(3);
  }

  private List<String> find(Consumer<DoctorFilter> criteria) {
    var filter = new DoctorFilter();
    criteria.accept(filter);
    return repository.findAllWithFilters(filter).stream()
        .map(d -> d.getFirstName() + " " + d.getLastName())
        .toList();
  }

  private void save(String first, String last, Speciality speciality, int day) {
    repository.save(
        Doctor.builder()
            .firstName(first)
            .lastName(last)
            .title("Dr.")
            .email((first + "." + last + "@pms.ie").toLowerCase())
            .phone("1")
            .department("Primary Care")
            .speciality(speciality)
            .createdAt(LocalDateTime.of(2026, 1, day, 0, 0))
            .build());
  }
}
