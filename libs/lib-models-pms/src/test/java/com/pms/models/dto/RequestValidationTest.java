package com.pms.models.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.pms.models.dto.appointment.AppointmentRequest;
import com.pms.models.dto.appointment.AppointmentStatus;
import com.pms.models.dto.appointment.AppointmentType;
import com.pms.models.dto.appointment.CancelAppointmentRequest;
import com.pms.models.dto.appointment.DoctorAppointment;
import com.pms.models.dto.appointment.PatientAppointment;
import com.pms.models.dto.auth.CreateUserRequest;
import com.pms.models.dto.auth.LoginState;
import com.pms.models.dto.doctor.DoctorNameFilter;
import com.pms.models.dto.doctor.DoctorRequest;
import com.pms.models.dto.patient.PatientRequest;
import com.pms.models.validation.OnCreate;
import com.pms.models.validation.OnUpdate;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class RequestValidationTest {

  private static final String GOOD_PASSWORD = "Doctor@1234!";

  private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

  @Test
  void validRequestsHaveNoViolations() {
    assertThat(invalidFields(user(GOOD_PASSWORD))).isEmpty();
    assertThat(invalidFields(patient(GOOD_PASSWORD), OnCreate.class)).isEmpty();
    assertThat(invalidFields(doctor(GOOD_PASSWORD), OnCreate.class)).isEmpty();
    assertThat(
            invalidFields(
                new AppointmentRequest(
                    1L, LocalDateTime.now(), AppointmentType.CONSULTATION, "Check-up", null)))
        .isEmpty();
    assertThat(invalidFields(new PmsFilter())).isEmpty();
  }

  @ParameterizedTest
  @ValueSource(strings = {"Ab@1", "alllower@1", "NoDigits@@", "NoSpecial11"})
  void weakPasswordsAreRejectedOnCreate(String password) {
    assertThat(invalidFields(user(password))).containsExactly("password");
    assertThat(invalidFields(patient(password), OnCreate.class)).containsExactly("initialPassword");
    assertThat(invalidFields(doctor(password), OnCreate.class)).containsExactly("initialPassword");
  }

  @Test
  void passwordIsNotNeededOnUpdate() {
    assertThat(invalidFields(patient(null), OnUpdate.class)).isEmpty();
    assertThat(invalidFields(doctor(null), OnUpdate.class)).isEmpty();
  }

  @Test
  void mandatoryFieldsAreReported() {
    assertThat(invalidFields(new PatientRequest(), OnCreate.class))
        .containsExactlyInAnyOrder(
            "firstName", "lastName", "email", "address", "dateOfBirth", "initialPassword");
    assertThat(invalidFields(new DoctorRequest(), OnUpdate.class))
        .containsExactlyInAnyOrder(
            "firstName", "lastName", "title", "specialityId", "email", "phone", "department");
    assertThat(invalidFields(new AppointmentRequest()))
        .containsExactlyInAnyOrder("doctorId", "startTime", "type", "title");
  }

  /** Longer values do not fit their column and would end in a 500. */
  @Test
  void valuesLongerThanTheirColumnAreReported() {
    var tooLong = "x".repeat(101);
    var cancel = new CancelAppointmentRequest();
    cancel.setReason(tooLong);

    assertThat(invalidFields(cancel)).containsExactly("reason");
    assertThat(
            invalidFields(
                new AppointmentRequest(
                    1L, LocalDateTime.now(), AppointmentType.CONSULTATION, tooLong, null)))
        .containsExactly("title");
  }

  @Test
  void impossiblePagesAreReported() {
    var filter = new PmsFilter();
    filter.setPageNumber(-1);
    filter.setPageSize(0);

    assertThat(invalidFields(filter)).containsExactlyInAnyOrder("pageNumber", "pageSize");
  }

  @Test
  void aSearchThatIsTooLongIsReported() {
    var filter = new DoctorNameFilter();
    filter.setSearch("x".repeat(101));

    assertThat(invalidFields(filter)).containsExactly("search");
  }

  /** The front end compares these names. */
  @Test
  void loginStatesDoNotChange() {
    assertThat(LoginState.values())
        .extracting(Enum::name)
        .containsExactly("UP_TO_DATE", "PENDING", "FAILED");
  }

  @Test
  void idOnlyParticipantsAreNotEnriched() {
    assertThat(DoctorAppointment.idOnly(1L).isEnriched()).isFalse();
    assertThat(PatientAppointment.idOnly(1L).isEnriched()).isFalse();
    assertThat(DoctorAppointment.builder().firstName("Ann").build().isEnriched()).isTrue();
    assertThat(PatientAppointment.builder().firstName("Ann").build().isEnriched()).isTrue();
  }

  /** The names are stored in the database, so renaming one breaks existing appointments. */
  @Test
  void storedAppointmentNamesDoNotChange() {
    assertThat(AppointmentStatus.values())
        .extracting(Enum::name)
        .containsExactly("SCHEDULED", "CONFIRMED", "COMPLETED", "CANCELLED", "PENDING");
    assertThat(AppointmentType.values())
        .extracting(Enum::name)
        .containsExactly(
            "ANNUAL_PHYSICAL",
            "CONSULTATION",
            "FOLLOW_UP",
            "VACCINATION",
            "EMERGENCY_VISIT",
            "SICK_VISIT",
            "THERAPY_SESSION",
            "PRE_OPERATIVE_CHECKUP",
            "POS_OPERATIVE_CHECKUP");
  }

  private Set<String> invalidFields(Object request, Class<?>... groups) {
    return validator.validate(request, groups).stream()
        .map(v -> v.getPropertyPath().toString())
        .collect(Collectors.toSet());
  }

  private static CreateUserRequest user(String password) {
    return new CreateUserRequest("ann@pms.ie", password, "ROLE_DOCTOR", 1L);
  }

  private static PatientRequest patient(String password) {
    return new PatientRequest(
        "Ann", "Lee", "ann@pms.ie", "1 Main Street", LocalDate.of(1990, 1, 1), password);
  }

  private static DoctorRequest doctor(String password) {
    return new DoctorRequest(
        "Ann", "Lee", "Dr.", 1L, "ann@pms.ie", "1", "Primary Care", password);
  }
}
