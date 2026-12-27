package com.pms.auth.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** One login that failed. The email may belong to nobody. */
@Entity
@Table(name = "failed_logins")
@Getter
@NoArgsConstructor
public class FailedLogin {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private String email;

  @Column(name = "failed_at", nullable = false)
  private LocalDateTime failedAt;

  public FailedLogin(String email, LocalDateTime failedAt) {
    this.email = email;
    this.failedAt = failedAt;
  }
}
