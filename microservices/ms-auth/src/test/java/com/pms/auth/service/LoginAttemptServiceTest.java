package com.pms.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.pms.auth.config.LoginProperties;
import com.pms.auth.model.FailedLogin;
import com.pms.auth.repository.FailedLoginRepository;
import com.pms.exception.TooManyRequestsException;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

@DataJpaTest
@Import({LoginAttemptService.class, LoginProperties.class})
class LoginAttemptServiceTest {

  private static final String EMAIL = "ann@pms.ie";

  @Autowired private LoginAttemptService service;
  @Autowired private LoginProperties properties;
  @Autowired private FailedLoginRepository repository;

  @Test
  void anEmailWaitsAfterTooManyFailures() {
    fail(properties.getMaxFailures() - 1);
    assertThatNoException().isThrownBy(() -> service.checkAllowed(EMAIL));

    fail(1);
    assertThatThrownBy(() -> service.checkAllowed(EMAIL))
        .isInstanceOf(TooManyRequestsException.class)
        .hasMessageContaining("15 minutes");
    assertThatNoException().isThrownBy(() -> service.checkAllowed("bob@pms.ie"));
  }

  @Test
  void aGoodLoginStartsAgainFromZero() {
    fail(properties.getMaxFailures());

    service.forgetFailures(EMAIL);

    assertThatNoException().isThrownBy(() -> service.checkAllowed(EMAIL));
  }

  @Test
  void oldFailuresDoNotCountAndAreDeleted() {
    for (int i = 0; i < properties.getMaxFailures(); i++) {
      repository.save(new FailedLogin(EMAIL, LocalDateTime.now().minusMinutes(16)));
    }
    assertThatNoException().isThrownBy(() -> service.checkAllowed(EMAIL));

    fail(1);

    assertThat(repository.count()).isEqualTo(1);
  }

  private void fail(int times) {
    for (int i = 0; i < times; i++) {
      service.recordFailure(EMAIL);
    }
  }
}
