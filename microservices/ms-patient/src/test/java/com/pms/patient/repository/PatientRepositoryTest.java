package com.pms.patient.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.pms.models.dto.patient.PatientFilter;
import com.pms.patient.model.Patient;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

@DataJpaTest
class PatientRepositoryTest {

  @Autowired private PatientRepository repository;

  @BeforeEach
  void setUp() {
    save("Ann", "Lee", 1);
    save("Anna", "Smith", 2);
    save("Bob", "Lee", 3);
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
    assertThat(
            find(
                filter -> {
                  filter.setFirstName("ann");
                  filter.setLastName("lee");
                }))
        .containsExactly("Ann Lee");
  }

  @Test
  void pagesTheResultAndCountsEverything() {
    var filter = new PatientFilter();
    filter.setPageNumber(1);
    filter.setPageSize(2);

    var page = repository.findAllWithFilters(filter);

    assertThat(page.getContent()).extracting(Patient::getFirstName).containsExactly("Ann");
    assertThat(page.getTotalElements()).isEqualTo(3);
  }

  private List<String> find(Consumer<PatientFilter> criteria) {
    var filter = new PatientFilter();
    criteria.accept(filter);
    return repository.findAllWithFilters(filter).stream()
        .map(p -> p.getFirstName() + " " + p.getLastName())
        .toList();
  }

  private void save(String first, String last, int day) {
    repository.save(
        Patient.builder()
            .firstName(first)
            .lastName(last)
            .email((first + "." + last + "@pms.ie").toLowerCase())
            .address("Dublin")
            .dateOfBirth(LocalDate.of(1990, 1, 1))
            .createdAt(LocalDateTime.of(2026, 1, day, 0, 0))
            .build());
  }
}
