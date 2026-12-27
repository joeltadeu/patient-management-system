package com.pms.auth.controller;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.anonymous;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.pms.auth.config.SecurityConfig;
import com.pms.auth.dto.TokenResponse;
import com.pms.auth.service.AuthService;
import com.pms.auth.service.UserService;
import com.pms.exception.BadRequestException;
import com.pms.exception.TooManyRequestsException;
import com.pms.models.dto.auth.CreateUserResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.aop.AopAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.UserRequestPostProcessor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@WebMvcTest({AuthController.class, UserController.class})
@ImportAutoConfiguration(AopAutoConfiguration.class) // class proxies, as in the running service
@Import(SecurityConfig.class)
class AuthApiTest {

  private static final String LOGIN = "{\"email\":\"ann@pms.ie\",\"password\":\"Secret@123\"}";
  private static final String NEW_USER =
      "{\"email\":\"ann@pms.ie\",\"password\":\"Secret@123\",\"role\":\"ROLE_DOCTOR\",\"domainId\":3}";
  private static final UserRequestPostProcessor ADMIN = user("1").roles("HEALTHCARE_ADMIN");

  @Autowired private MockMvc mvc;
  @MockitoBean private AuthService authService;
  @MockitoBean private UserService userService;

  @Test
  void tooManyFailuresHaveToWait() throws Exception {
    when(authService.login(any())).thenThrow(new TooManyRequestsException("wait"));

    mvc.perform(post("/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(LOGIN))
        .andExpect(status().isTooManyRequests())
        .andExpect(jsonPath("$.description").value("wait"));
  }

  @Test
  void refreshAndLogoutNeedNoAccessToken() throws Exception {
    when(authService.refresh("abc"))
        .thenReturn(TokenResponse.builder().accessToken("jwt").refreshToken("def").build());
    var body = "{\"refreshToken\":\"abc\"}";

    mvc.perform(post("/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.refreshToken").value("def"));
    mvc.perform(post("/v1/auth/logout").contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isNoContent());
    verify(authService).logout("abc");
  }

  @Test
  void aRefreshTokenIsRequiredAndMustBeKnown() throws Exception {
    when(authService.refresh("abc")).thenThrow(new BadCredentialsException("ended"));

    mvc.perform(post("/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON).content("{}"))
        .andExpect(status().isBadRequest());
    mvc.perform(
            post("/v1/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"refreshToken\":\"abc\"}"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void theOwnerAndAdminsChangeTheLoginEmail() throws Exception {
    changeEmail("3", "ROLE_DOCTOR", as("ROLE_DOCTOR", 3L)).andExpect(status().isNoContent());
    changeEmail("3", "ROLE_DOCTOR", as("ROLE_HEALTHCARE_ADMIN", null))
        .andExpect(status().isNoContent());
    verify(userService, times(2)).changeEmail(3L, "ROLE_DOCTOR", "new@pms.ie");
  }

  @Test
  void nobodyElseChangesTheLoginEmail() throws Exception {
    changeEmail("4", "ROLE_DOCTOR", as("ROLE_DOCTOR", 3L)).andExpect(status().isForbidden());
    // patient 3 is another person than doctor 3
    changeEmail("3", "ROLE_DOCTOR", as("ROLE_PATIENT", 3L)).andExpect(status().isForbidden());
    changeEmail("3", "ROLE_HEALTHCARE_ADMIN", as("ROLE_DOCTOR", 3L))
        .andExpect(status().isForbidden());
    changeEmail("3", "ROLE_DOCTOR", anonymous()).andExpect(status().isUnauthorized());
    verifyNoInteractions(userService);
  }

  private ResultActions changeEmail(String domainId, String role, RequestPostProcessor caller)
      throws Exception {
    return mvc.perform(
        put("/v1/users/domain/" + domainId + "/email")
            .with(caller)
            .param("role", role)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"email\":\"new@pms.ie\"}"));
  }

  private static RequestPostProcessor as(String role, Long domainId) {
    return authentication(
        new UsernamePasswordAuthenticationToken(
            "1", domainId, AuthorityUtils.createAuthorityList(role)));
  }

  @Test
  void loginNeedsNoToken() throws Exception {
    when(authService.login(any()))
        .thenReturn(TokenResponse.builder().accessToken("jwt").tokenType("Bearer").build());

    mvc.perform(post("/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(LOGIN))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.accessToken").value("jwt"));
  }

  @Test
  void wrongPasswordIsUnauthorized() throws Exception {
    when(authService.login(any())).thenThrow(new BadCredentialsException("Invalid credentials"));

    mvc.perform(post("/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(LOGIN))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.description").value("Invalid credentials"));
  }

  @Test
  void adminCreatesAndDisablesUsers() throws Exception {
    when(userService.create(any())).thenReturn(CreateUserResponse.builder().id(4L).build());

    mvc.perform(
            post("/v1/users").with(ADMIN).contentType(MediaType.APPLICATION_JSON).content(NEW_USER))
        .andExpect(status().isCreated())
        .andExpect(header().string("Location", "http://localhost/v1/users/4"));
    mvc.perform(delete("/v1/users/domain/3").with(ADMIN).param("role", "ROLE_DOCTOR"))
        .andExpect(status().isNoContent());
    verify(userService).disableByDomainId(3L, "ROLE_DOCTOR");
  }

  @Test
  void duplicateEmailIsABadRequest() throws Exception {
    when(userService.create(any())).thenThrow(new BadRequestException("already exists"));

    mvc.perform(
            post("/v1/users").with(ADMIN).contentType(MediaType.APPLICATION_JSON).content(NEW_USER))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.description").value("already exists"));
  }

  @Test
  void userManagementIsForAdminsOnly() throws Exception {
    mvc.perform(delete("/v1/users/domain/3").param("role", "ROLE_DOCTOR"))
        .andExpect(status().isUnauthorized());
    mvc.perform(
            delete("/v1/users/domain/3").param("role", "ROLE_DOCTOR").with(user("2").roles("DOCTOR")))
        .andExpect(status().isForbidden())
        .andExpect(status().reason(nullValue())); // a reason means a forward to /error: 401
  }

  @Test
  void refreshIsForAdminsOnly() throws Exception {
    mvc.perform(post("/actuator/refresh")).andExpect(status().isUnauthorized());
    mvc.perform(post("/actuator/refresh").with(user("2").roles("DOCTOR")))
        .andExpect(status().isForbidden());
  }
}
