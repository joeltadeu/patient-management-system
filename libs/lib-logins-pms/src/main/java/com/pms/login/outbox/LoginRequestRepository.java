package com.pms.login.outbox;

import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

/** Database access for the login changes that are not done yet. */
public interface LoginRequestRepository extends JpaRepository<LoginRequest, Long> {

  Optional<LoginRequest> findByPersonId(Long personId);

  /** To change it. The answer of the authentication service can arrive at the same moment. */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  Optional<LoginRequest> findLockedByPersonId(Long personId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  Optional<LoginRequest> findLockedById(Long id);

  /** Those never sent, and those sent before the given time that got no answer. Oldest first. */
  @Query(
      """
      SELECT r FROM LoginRequest r
      WHERE r.status = com.pms.login.outbox.LoginRequestStatus.PENDING
        AND (r.sentAt IS NULL OR r.sentAt < :unansweredSince)
      ORDER BY r.id
      """)
  List<LoginRequest> findDue(LocalDateTime unansweredSince, Limit limit);

  @Transactional
  @Modifying
  @Query("UPDATE LoginRequest r SET r.sentAt = :time WHERE r.id = :id")
  void markSent(Long id, LocalDateTime time);
}
