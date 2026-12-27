package com.pms.auth.repository;

import com.pms.auth.model.FailedLogin;
import java.time.LocalDateTime;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

/** Database access for failed logins. */
public interface FailedLoginRepository extends JpaRepository<FailedLogin, Long> {

  long countByEmailAndFailedAtAfter(String email, LocalDateTime time);

  @Modifying
  @Query("DELETE FROM FailedLogin f WHERE f.email = :email")
  void deleteByEmail(String email);

  @Modifying
  @Query("DELETE FROM FailedLogin f WHERE f.failedAt < :time")
  void deleteOlderThan(LocalDateTime time);
}
