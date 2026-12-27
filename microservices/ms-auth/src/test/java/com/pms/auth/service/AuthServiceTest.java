package com.pms.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.pms.auth.dto.LoginRequest;
import com.pms.auth.model.User;
import com.pms.auth.repository.UserRepository;
import com.pms.exception.TooManyRequestsException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

  private static final String EMAIL = "ann@pms.ie";

  @Mock private UserRepository userRepository;
  @Mock private LoginAttemptService loginAttempts;
  @Mock private RefreshTokenService refreshTokens;

  private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
  private final JwtService jwtService =
      new JwtService("a-test-secret-that-is-at-least-32-bytes", 15);
  private AuthService service;

  @BeforeEach
  void setUp() {
    service = new AuthService(userRepository, jwtService, encoder, loginAttempts, refreshTokens);
  }

  @Test
  void returnsTokensForValidCredentials() {
    when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user(true)));
    when(refreshTokens.issue(any())).thenReturn("refresh");

    var response = service.login(login("Secret@123"));

    assertThat(response.getTokenType()).isEqualTo("Bearer");
    assertThat(response.getRefreshToken()).isEqualTo("refresh");
    verify(loginAttempts).forgetFailures(EMAIL);
    assertThat(response.getExpiresIn()).isEqualTo(900);
    assertThat(jwtService.validateAndParse(response.getAccessToken()).getSubject()).isEqualTo("5");
  }

  @Test
  void everyFailureLooksTheSame() {
    when(userRepository.findByEmail(EMAIL))
        .thenReturn(Optional.empty(), Optional.of(user(false)), Optional.of(user(true)));

    assertRejected("Secret@123"); // unknown email
    assertRejected("Secret@123"); // disabled account
    assertRejected("wrong");
    verify(loginAttempts, times(3)).recordFailure(EMAIL);
  }

  @Test
  void afterTooManyFailuresThePasswordIsNotEvenChecked() {
    doThrow(new TooManyRequestsException("wait")).when(loginAttempts).checkAllowed(EMAIL);

    assertThatThrownBy(() -> service.login(login("Secret@123")))
        .isInstanceOf(TooManyRequestsException.class);
    verifyNoInteractions(userRepository);
  }

  @Test
  void refreshGivesANewPairOfTokens() {
    var user = user(true);
    when(refreshTokens.use("old")).thenReturn(user);
    when(refreshTokens.issue(user)).thenReturn("new");

    var response = service.refresh("old");

    assertThat(response.getRefreshToken()).isEqualTo("new");
    assertThat(jwtService.isValid(response.getAccessToken())).isTrue();
  }

  @Test
  void logoutRevokesTheRefreshToken() {
    service.logout("token");

    verify(refreshTokens).revoke("token");
  }

  private void assertRejected(String password) {
    assertThatThrownBy(() -> service.login(login(password)))
        .isInstanceOf(BadCredentialsException.class)
        .hasMessage("Invalid credentials");
  }

  private User user(boolean enabled) {
    return User.builder()
        .id(5L)
        .email(EMAIL)
        .passwordHash(encoder.encode("Secret@123"))
        .enabled(enabled)
        .build();
  }

  private static LoginRequest login(String password) {
    var request = new LoginRequest();
    request.setEmail(EMAIL);
    request.setPassword(password);
    return request;
  }
}
