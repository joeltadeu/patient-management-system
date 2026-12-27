package com.pms.auth.repository;

import com.pms.auth.model.User;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** Database access for login accounts. */
public interface UserRepository extends JpaRepository<User, Long> {

  Optional<User> findByEmail(String email);

  boolean existsByEmail(String email);

  boolean existsByEmailAndIdNot(String email, Long id);

  /** The login of a doctor or patient. Those that were disabled are left out. */
  @Query(
      """
      SELECT u FROM User u JOIN u.roles r
      WHERE u.domainId = :domainId AND r.name = :roleName AND u.enabled = true
      """)
  Optional<User> findByDomainIdAndRoleName(Long domainId, String roleName);
}
