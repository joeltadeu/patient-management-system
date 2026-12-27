package com.pms.appointment.controller;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.pms.appointment.config.SecurityConfig;
import com.pms.appointment.controller.mapper.AppointmentMapper;
import com.pms.appointment.model.Appointment;
import com.pms.appointment.service.AppointmentService;
import com.pms.exception.ConflictException;
import com.pms.models.dto.appointment.AppointmentResponse;
import com.pms.models.dto.appointment.AppointmentStatus;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.aop.AopAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** HTTP contract and access rules, with the real security configuration. */
@WebMvcTest(AppointmentController.class)
@ImportAutoConfiguration(AopAutoConfiguration.class) // class proxies, as in the running service
@Import({SecurityConfig.class, AppointmentMapper.class})
class AppointmentApiTest {

  private static final String MINE = "/v1/patients/1/appointments";
  private static final String SOMEONE_ELSES = "/v1/patients/2/appointments";
  private static final String BODY =
      """
      {"doctorId":2,"startTime":"2027-01-01T10:00:00","type":"CONSULTATION","title":"Check-up"}
      """;
  private static final RequestPostProcessor ADMIN = as("ROLE_HEALTHCARE_ADMIN", null);
  private static final RequestPostProcessor PATIENT = as("ROLE_PATIENT", 1L);

  @Autowired private MockMvc mvc;
  @MockitoBean private AppointmentService service;

  @Test
  void doctorsSeeOnlyTheirOwnAppointments() throws Exception {
    when(service.findAllByDoctorId(eq(2L), any()))
        .thenReturn(
            new PageImpl<>(
                List.of(AppointmentResponse.builder().id(5L).build()), PageRequest.of(0, 10), 1));
    var doctor = as("ROLE_DOCTOR", 2L);

    mvc.perform(get("/v1/doctors/2/appointments").with(doctor))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[0].id").value(5));
    mvc.perform(get("/v1/doctors/2/appointments").with(ADMIN)).andExpect(status().isOk());
    mvc.perform(get("/v1/doctors/3/appointments").with(doctor)).andExpect(status().isForbidden());
    // patient 2 is another person than doctor 2
    mvc.perform(get("/v1/doctors/2/appointments").with(as("ROLE_PATIENT", 2L)))
        .andExpect(status().isForbidden());
    mvc.perform(get("/v1/doctors/2/appointments")).andExpect(status().isUnauthorized());
    mvc.perform(get(MINE).with(as("ROLE_DOCTOR", 1L))).andExpect(status().isForbidden());
  }

  @Test
  void patientManagesTheirOwnAppointments() throws Exception {
    var appointment =
        Appointment.builder().id(5L).patientId(1L).status(AppointmentStatus.SCHEDULED).build();
    when(service.insert(any())).thenReturn(appointment);
    when(service.update(eq(5L), eq(1L), any())).thenReturn(appointment);
    when(service.cancel(eq(5L), eq(1L), any())).thenReturn(appointment);
    when(service.findByIdEnriched(1L, 5L))
        .thenReturn(AppointmentResponse.builder().id(5L).build());
    when(service.findAllByPatientId(eq(1L), any()))
        .thenReturn(
            new PageImpl<>(
                List.of(AppointmentResponse.builder().id(5L).build()), PageRequest.of(0, 10), 1));

    mvc.perform(post(MINE).with(PATIENT).contentType(MediaType.APPLICATION_JSON).content(BODY))
        .andExpect(status().isCreated())
        .andExpect(header().string("Location", "http://localhost" + MINE + "/5"));
    mvc.perform(put(MINE + "/5").with(PATIENT).contentType(MediaType.APPLICATION_JSON).content(BODY))
        .andExpect(status().isOk());
    mvc.perform(
            post(MINE + "/5/cancel")
                .with(PATIENT)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"ill\"}"))
        .andExpect(status().isOk());
    mvc.perform(get(MINE + "/5").with(PATIENT)).andExpect(jsonPath("$.id").value(5));
    mvc.perform(get(MINE).with(PATIENT)).andExpect(jsonPath("$.content[0].id").value(5));
  }

  @Test
  void patientCannotTouchSomeoneElsesAppointments() throws Exception {
    mvc.perform(get(SOMEONE_ELSES).with(PATIENT)).andExpect(status().isForbidden());
    mvc.perform(get(SOMEONE_ELSES + "/5").with(PATIENT)).andExpect(status().isForbidden());
    mvc.perform(
            post(SOMEONE_ELSES).with(PATIENT).contentType(MediaType.APPLICATION_JSON).content(BODY))
        .andExpect(status().isForbidden());
  }

  @Test
  void deletingAndListingEverythingAreForAdminsOnly() throws Exception {
    when(service.findAll(any())).thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 10), 0));

    mvc.perform(delete(MINE + "/5").with(PATIENT)).andExpect(status().isForbidden());
    mvc.perform(get("/v1/appointments").with(PATIENT))
        .andExpect(status().isForbidden())
        .andExpect(status().reason(nullValue())); // a reason means a forward to /error: 401
    mvc.perform(get("/v1/appointments").with(ADMIN)).andExpect(status().isOk());
    mvc.perform(delete(MINE + "/5").with(ADMIN)).andExpect(status().isNoContent());
    verify(service).delete(1L, 5L);
  }

  @Test
  void invalidRequestNamesTheFields() throws Exception {
    mvc.perform(post(MINE).with(PATIENT).contentType(MediaType.APPLICATION_JSON).content("{}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.attributes.length()").value(4));
  }

  @Test
  void changingACancelledAppointmentIsAConflict() throws Exception {
    when(service.update(any(), any(), any())).thenThrow(new ConflictException("cancelled"));

    mvc.perform(put(MINE + "/5").with(ADMIN).contentType(MediaType.APPLICATION_JSON).content(BODY))
        .andExpect(status().isConflict());
  }

  @Test
  void withoutATokenEverythingIsUnauthorized() throws Exception {
    mvc.perform(get(MINE)).andExpect(status().isUnauthorized());
    mvc.perform(post("/actuator/refresh")).andExpect(status().isUnauthorized());
  }

  private static RequestPostProcessor as(String role, Long domainId) {
    return authentication(
        new UsernamePasswordAuthenticationToken(
            "1", domainId, AuthorityUtils.createAuthorityList(role)));
  }
}
