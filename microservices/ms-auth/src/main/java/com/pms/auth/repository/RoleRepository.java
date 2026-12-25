package com.pms.auth.repository;

import com.pms.auth.model.Role;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Database access for roles. */
public interface RoleRepository extends JpaRepository<Role, Long> {
  Optional<Role> findByName(String name);
}
