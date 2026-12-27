package com.pms.login.outbox;

import com.pms.login.message.LoginAction;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * A change of a login that is not done yet. It is saved together with the person, so that neither
 * can exist without the other. There is at most one for each person: the newest replaces the rest.
 */
@Entity
@Table(name = "login_outbox")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LoginRequest {

  /** Also the number of the message, so a newer request always has a higher one. */
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, unique = true)
  private Long personId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private LoginAction action;

  private String email;

  private String passwordHash;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private LoginRequestStatus status = LoginRequestStatus.PENDING;

  private String error;

  /** Empty until RabbitMQ has the message. */
  private LocalDateTime sentAt;

  LoginRequest(Long personId, LoginAction action, String email, String passwordHash) {
    this.personId = personId;
    this.action = action;
    this.email = email;
    this.passwordHash = passwordHash;
  }

  void fail(String reason) {
    status = LoginRequestStatus.FAILED;
    error = reason;
  }

  void tryAgain() {
    status = LoginRequestStatus.PENDING;
    error = null;
    sentAt = null;
  }
}
