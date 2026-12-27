package com.pms.auth.repository;

import com.pms.auth.model.RefreshToken;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

/** Database access for refresh tokens. */
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

  Optional<RefreshToken> findByTokenHash(String tokenHash);

  /** Returns 1 for the first caller and 0 for any other, so a token cannot be used twice at once. */
  @Modifying
  @Query("UPDATE RefreshToken t SET t.revoked = true WHERE t.tokenHash = :hash AND t.revoked = false")
  int revoke(String hash);

  @Modifying
  @Query("UPDATE RefreshToken t SET t.revoked = true WHERE t.user.id = :userId")
  void revokeAllOf(Long userId);

  @Modifying
  @Query("DELETE FROM RefreshToken t WHERE t.user.id = :userId AND t.expiresAt < :time")
  void deleteExpired(Long userId, LocalDateTime time);
}
