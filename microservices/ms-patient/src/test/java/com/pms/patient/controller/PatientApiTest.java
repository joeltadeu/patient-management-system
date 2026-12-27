package com.pms.patient.controller;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.doThrow;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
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

import com.pms.exception.ConflictException;
import com.pms.models.dto.auth.LoginStatusResponse;
import com.pms.models.dto.auth.LoginState;
import com.pms.login.outbox.LoginOutbox;
import com.pms.exception.NotFoundException;
import com.pms.patient.config.SecurityConfig;
import com.pms.patient.controller.mapper.PatientMapper;
import com.pms.patient.model.Patient;
import com.pms.patient.service.PatientService;
import java.time.LocalDate;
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
@WebMvcTest({PatientController.class, PatientLoginController.class})
@ImportAutoConfiguration(AopAutoConfiguration.class) // class proxies, as in the running service
@Import({SecurityConfig.class, PatientMapper.class})
class PatientApiTest {

  private static final String URL = "/v1/patients";
  private static final String BODY =
      """
      {"firstName":"Ann","lastName":"Lee","email":"ann@pms.ie","address":"Dublin",
       "dateOfBirth":"1990-01-01","initialPassword":"Secret@123"}
      """;
  private static final RequestPostProcessor ADMIN = as("ROLE_HEALTHCARE_ADMIN", null);

  @Autowired private MockMvc mvc;
  @MockitoBean private PatientService service;
  @MockitoBean private LoginOutbox logins;

  @Test
  void doctorsSeeTheNameOfAPatientAndNothingElse() throws Exception {
    when(service.findById(7L))
        .thenReturn(
            Patient.builder().id(7L).firstName("Ann").lastName("Lee").email("ann@pms.ie").build());
    var doctor = as("ROLE_DOCTOR", 7L);

    mvc.perform(get(URL + "/7/name").with(doctor))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.lastName").value("Lee"))
        .andExpect(jsonPath("$.length()").value(3));
    mvc.perform(get(URL + "/7").with(doctor)).andExpect(status().isForbidden());
    mvc.perform(get(URL + "/7/name").with(as("ROLE_PATIENT", 8L)))
        .andExpect(status().isForbidden());
    mvc.perform(get(URL + "/7/name")).andExpect(status().isUnauthorized());
  }

  @Test
  void theOwnerAndAdminsSeeTheStateOfTheLogin() throws Exception {
    when(logins.status(7L)).thenReturn(new LoginStatusResponse(LoginState.FAILED, "taken"));

    mvc.perform(get(URL + "/7/login").with(as("ROLE_PATIENT", 7L)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("FAILED"))
        .andExpect(jsonPath("$.error").value("taken"));
    mvc.perform(get(URL + "/7/login").with(ADMIN)).andExpect(status().isOk());
    mvc.perform(get(URL + "/8/login").with(as("ROLE_PATIENT", 7L)))
        .andExpect(status().isForbidden());
    mvc.perform(get(URL + "/7/login").with(as("ROLE_DOCTOR", 7L)))
        .andExpect(status().isForbidden());
    mvc.perform(get(URL + "/7/login")).andExpect(status().isUnauthorized());
    when(service.findById(9L)).thenThrow(new NotFoundException("missing"));
    mvc.perform(get(URL + "/9/login").with(ADMIN)).andExpect(status().isNotFound());
  }

  @Test
  void onlyAdminsTryAFailedLoginAgain() throws Exception {
    mvc.perform(post(URL + "/7/login/retry").with(as("ROLE_PATIENT", 7L)))
        .andExpect(status().isForbidden());
    mvc.perform(post(URL + "/7/login/retry")).andExpect(status().isUnauthorized());
    verifyNoInteractions(logins);

    mvc.perform(post(URL + "/7/login/retry").with(ADMIN)).andExpect(status().isAccepted());
    verify(logins).retry(7L);
    doThrow(new ConflictException("nothing failed")).when(logins).retry(7L);
    mvc.perform(post(URL + "/7/login/retry").with(ADMIN)).andExpect(status().isConflict());
  }

  @Test
  void adminCreates() throws Exception {
    doAnswer(
            call -> {
              call.getArgument(0, Patient.class).setId(7L);
              return null;
            })
        .when(service)
        .insert(any(), eq("Secret@123"));

    mvc.perform(post(URL).with(ADMIN).contentType(MediaType.APPLICATION_JSON).content(BODY))
        .andExpect(status().isCreated())
        .andExpect(header().string("Location", "http://localhost/v1/patients/7"))
        .andExpect(jsonPath("$.id").value(7))
        .andExpect(jsonPath("$.initialPassword").doesNotExist());
  }

  @Test
  void createReportsEveryInvalidField() throws Exception {
    mvc.perform(post(URL).with(ADMIN).contentType(MediaType.APPLICATION_JSON).content("{}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.attributes.length()").value(6));
  }

  @Test
  void adminListsAndDeletes() throws Exception {
    when(service.findAll(any()))
        .thenReturn(new PageImpl<>(List.of(patient()), PageRequest.of(0, 10), 1));

    mvc.perform(get(URL).with(ADMIN))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[0].firstName").value("Ann"));
    mvc.perform(delete(URL + "/7").with(ADMIN)).andExpect(status().isNoContent());
    verify(service).delete(7L);
  }

  @Test
  void listCreateAndDeleteAreForAdminsOnly() throws Exception {
    var self = as("ROLE_PATIENT", 7L);

    mvc.perform(get(URL).with(self))
        .andExpect(status().isForbidden())
        .andExpect(status().reason(nullValue())); // a reason means a forward to /error: 401
    mvc.perform(post(URL).with(self).contentType(MediaType.APPLICATION_JSON).content(BODY))
        .andExpect(status().isForbidden());
    mvc.perform(delete(URL + "/7").with(self)).andExpect(status().isForbidden());
  }

  @Test
  void ownerReadsAndUpdatesOnlyTheirOwnRecord() throws Exception {
    var self = as("ROLE_PATIENT", 7L);
    when(service.findById(7L)).thenReturn(patient());

    mvc.perform(get(URL + "/7").with(self))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.email").value("ann@pms.ie"));
    mvc.perform(put(URL + "/7").with(self).contentType(MediaType.APPLICATION_JSON).content(BODY))
        .andExpect(status().isOk());
    mvc.perform(get(URL + "/8").with(self)).andExpect(status().isForbidden());
    mvc.perform(put(URL + "/8").with(self).contentType(MediaType.APPLICATION_JSON).content(BODY))
        .andExpect(status().isForbidden());
  }

  @Test
  void doctorsCannotReadPatients() throws Exception {
    mvc.perform(get(URL + "/7").with(as("ROLE_DOCTOR", 7L))).andExpect(status().isForbidden());
  }

  @Test
  void impossiblePageIsABadRequest() throws Exception {
    mvc.perform(get(URL + "?pageNumber=-1").with(ADMIN)).andExpect(status().isBadRequest());
  }

  @Test
  void missingRecordIsNotFound() throws Exception {
    when(service.findById(9L)).thenThrow(new NotFoundException("missing"));

    mvc.perform(get(URL + "/9").with(ADMIN))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.description").value("missing"));
  }

  @Test
  void withoutATokenEverythingIsUnauthorized() throws Exception {
    mvc.perform(get(URL + "/7")).andExpect(status().isUnauthorized());
    mvc.perform(post("/actuator/refresh")).andExpect(status().isUnauthorized());
  }

  private static RequestPostProcessor as(String role, Long domainId) {
    return authentication(
        new UsernamePasswordAuthenticationToken(
            "1", domainId, AuthorityUtils.createAuthorityList(role)));
  }

  private static Patient patient() {
    return Patient.builder()
        .id(1L)
        .firstName("Ann")
        .lastName("Lee")
        .email("ann@pms.ie")
        .address("Dublin")
        .dateOfBirth(LocalDate.of(1990, 1, 1))
        .build();
  }
}
