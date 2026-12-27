package com.pms.login.outbox;

import com.pms.exception.ConflictException;
import com.pms.login.message.LoginAction;
import com.pms.login.message.LoginResult;
import com.pms.models.dto.auth.LoginState;
import com.pms.models.dto.auth.LoginStatusResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Notes what must change in the logins. {@link LoginPublisher} sends the notes to RabbitMQ, so the
 * service works without the authentication service.
 */
@Slf4j
@RequiredArgsConstructor
public class LoginOutbox {

  private final LoginRequestRepository requests;
  private final PasswordEncoder passwordEncoder;

  /** Must be in the transaction that saves the person. */
  @Transactional(propagation = Propagation.MANDATORY)
  public void create(Long personId, String email, String password) {
    replace(new LoginRequest(personId, LoginAction.SAVE, email, passwordEncoder.encode(password)));
  }

  /** A login that does not exist yet keeps the password it was going to get. */
  @Transactional(propagation = Propagation.MANDATORY)
  public void changeEmail(Long personId, String email) {
    var passwordHash =
        requests.findLockedByPersonId(personId).map(LoginRequest::getPasswordHash).orElse(null);
    replace(new LoginRequest(personId, LoginAction.SAVE, email, passwordHash));
  }

  @Transactional(propagation = Propagation.MANDATORY)
  public void disable(Long personId) {
    replace(new LoginRequest(personId, LoginAction.DISABLE, null, null));
  }

  private void replace(LoginRequest request) {
    requests.findLockedByPersonId(request.getPersonId()).ifPresent(requests::delete);
    requests.flush(); // before the insert, because a person has one row
    requests.save(request);
  }

  @Transactional(readOnly = true)
  public LoginStatusResponse status(Long personId) {
    return requests
        .findByPersonId(personId)
        .map(
            request ->
                new LoginStatusResponse(
                    LoginState.valueOf(request.getStatus().name()), request.getError()))
        .orElseGet(() -> new LoginStatusResponse(LoginState.UP_TO_DATE, null));
  }

  /** Sends a change that failed once more. */
  @Transactional
  public void retry(Long personId) {
    requests
        .findLockedByPersonId(personId)
        .filter(request -> request.getStatus() == LoginRequestStatus.FAILED)
        .orElseThrow(() -> new ConflictException("The login has no failed change to try again"))
        .tryAgain();
  }

  /** The answer to a request that was replaced in the meantime changes nothing. */
  @Transactional
  public void finish(LoginResult result) {
    requests.findLockedById(result.commandId()).ifPresent(request -> finish(request, result.error()));
  }

  private void finish(LoginRequest request, String error) {
    if (error == null) {
      requests.delete(request);
      return;
    }
    log.warn("Login request {} failed: {}", request.getId(), error);
    // Nobody sees a deleted person, so nobody would press "try again": it is sent again by itself
    if (request.getAction() != LoginAction.DISABLE) {
      request.fail(error);
    }
  }
}
