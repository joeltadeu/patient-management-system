package com.pms.auth.service;

import com.pms.auth.config.LoginProperties;
import com.pms.auth.model.FailedLogin;
import com.pms.auth.repository.FailedLoginRepository;
import com.pms.exception.TooManyRequestsException;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Stops the guessing of passwords: after too many failures, an email has to wait. */
@Service
@RequiredArgsConstructor
public class LoginAttemptService {

  private final FailedLoginRepository repository;
  private final LoginProperties properties;

  /** Counts for every email, with or without an account, so the answer does not show which exist. */
  public void checkAllowed(String email) {
    if (repository.countByEmailAndFailedAtAfter(email, startOfWindow())
        >= properties.getMaxFailures()) {
      throw new TooManyRequestsException(
          "Too many failed logins. Try again in %d minutes."
              .formatted(properties.getFailureWindow().toMinutes()));
    }
  }

  @Transactional
  public void recordFailure(String email) {
    repository.deleteOlderThan(startOfWindow());
    repository.save(new FailedLogin(email, LocalDateTime.now()));
  }

  @Transactional
  public void forgetFailures(String email) {
    repository.deleteByEmail(email);
  }

  private LocalDateTime startOfWindow() {
    return LocalDateTime.now().minus(properties.getFailureWindow());
  }
}
