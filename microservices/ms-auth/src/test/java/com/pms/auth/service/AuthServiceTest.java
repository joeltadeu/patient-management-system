package com.pms.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.pms.auth.dto.LoginRequest;
import com.pms.auth.model.User;
import com.pms.auth.repository.UserRepository;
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

  private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
  private final JwtService jwtService =
      new JwtService("a-test-secret-that-is-at-least-32-bytes", 15);
  private AuthService service;

  @BeforeEach
  void setUp() {
    service = new AuthService(userRepository, jwtService, encoder);
  }

  @Test
  void returnsATokenForValidCredentials() {
    when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user(true)));

    var response = service.login(login("Secret@123"));

    assertThat(response.getTokenType()).isEqualTo("Bearer");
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
