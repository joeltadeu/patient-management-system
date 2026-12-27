package com.pms.appointment.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.pms.exception.NotFoundException;
import com.pms.exception.ServiceUnavailableException;
import com.pms.models.dto.doctor.DoctorResponse;
import com.pms.models.dto.patient.PatientResponse;
import feign.FeignException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * Runs in the full application context, because retry and circuit breaker only work through the
 * Spring proxies and the settings in application.yml.
 */
@SpringBootTest(
    properties = {
      "resilience4j.retry.instances.doctorClient.wait-duration=1ms",
      "resilience4j.retry.instances.patientClient.wait-duration=1ms"
    })
class ResilienceClientTest {

  @Autowired private ResilienceClient client;
  @Autowired private CircuitBreakerRegistry circuitBreakers;
  @MockitoBean private DoctorClient doctors;
  @MockitoBean private PatientClient patients;

  private final FeignException down = mock(FeignException.ServiceUnavailable.class);
  private final FeignException missing = mock(FeignException.NotFound.class);

  @BeforeEach
  void closeCircuits() {
    circuitBreakers.getAllCircuitBreakers().forEach(CircuitBreaker::reset);
  }

  @Test
  void recoversFromATransientFailure() {
    var doctor = new DoctorResponse();
    var patient = new PatientResponse();
    when(doctors.findById(1L)).thenThrow(down).thenReturn(doctor);
    when(patients.findById(1L)).thenThrow(down).thenReturn(patient);

    assertThat(client.validateDoctor(1L)).isSameAs(doctor);
    assertThat(client.validatePatient(1L)).isSameAs(patient);
    verify(doctors, times(2)).findById(1L);
    verify(patients, times(2)).findById(1L);
  }

  @Test
  void readsDegradeToTheIdAfterThreeAttempts() {
    when(doctors.findById(1L)).thenThrow(down);
    when(patients.findById(1L)).thenThrow(down);
    when(patients.findName(2L)).thenThrow(down);

    assertThat(client.fetchDoctor(1L)).extracting("id", "firstName").containsExactly(1L, null);
    assertThat(client.fetchPatient(1L)).extracting("id", "firstName").containsExactly(1L, null);
    assertThat(client.fetchPatientName(2L)).extracting("id", "firstName").containsExactly(2L, null);
    verify(doctors, times(3)).findById(1L);
    verify(patients, times(3)).findById(1L);
  }

  @Test
  void writesFailWithServiceUnavailable() {
    when(doctors.findById(1L)).thenThrow(down);
    when(patients.findById(1L)).thenThrow(down);

    assertThatThrownBy(() -> client.validateDoctor(1L))
        .isInstanceOf(ServiceUnavailableException.class);
    assertThatThrownBy(() -> client.validatePatient(1L))
        .isInstanceOf(ServiceUnavailableException.class);
  }

  @Test
  void missingDoctorOrPatientIsNotFoundAndNotRetried() {
    when(doctors.findById(1L)).thenThrow(missing);
    when(patients.findById(1L)).thenThrow(missing);

    assertThatThrownBy(() -> client.validateDoctor(1L)).isInstanceOf(NotFoundException.class);
    assertThatThrownBy(() -> client.validatePatient(1L)).isInstanceOf(NotFoundException.class);
    verify(doctors, times(1)).findById(1L);
    verify(patients, times(1)).findById(1L);
  }

  @Test
  void openCircuitStopsCallingTheService() {
    circuitBreakers.circuitBreaker("doctorClient").transitionToOpenState();

    assertThatThrownBy(() -> client.validateDoctor(1L))
        .isInstanceOf(ServiceUnavailableException.class);
    verifyNoInteractions(doctors);
  }
}
