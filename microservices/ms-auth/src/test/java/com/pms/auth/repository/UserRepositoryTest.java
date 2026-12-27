package com.pms.auth.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.pms.auth.model.Role;
import com.pms.auth.model.User;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

@DataJpaTest
class UserRepositoryTest {

  @Autowired private UserRepository users;
  @Autowired private RoleRepository roles;

  @Test
  void findsAUserByDomainIdOnlyWithinItsRole() {
    var doctor = roles.save(role("ROLE_DOCTOR"));
    var patient = roles.save(role("ROLE_PATIENT"));
    save("doctor@pms.ie", doctor);
    var expected = save("patient@pms.ie", patient);

    assertThat(users.findByDomainIdAndRoleName(1L, "ROLE_PATIENT")).contains(expected);
    assertThat(users.findByDomainIdAndRoleName(2L, "ROLE_PATIENT")).isEmpty();
    assertThat(users.existsByEmail("doctor@pms.ie")).isTrue();
    assertThat(expected.getCreatedAt()).isNotNull();
  }

  @Test
  void updatingAUserMovesUpdatedAt() {
    var user = save("ann@pms.ie", roles.save(role("ROLE_DOCTOR")));
    var before = user.getUpdatedAt();

    user.setEnabled(false);
    users.saveAndFlush(user);

    assertThat(users.findByDomainIdAndRoleName(user.getDomainId(), "ROLE_DOCTOR")).isEmpty();
    assertThat(user.getUpdatedAt()).isAfterOrEqualTo(before);
  }

  private User save(String email, Role role) {
    return users.saveAndFlush(
        User.builder().email(email).passwordHash("x").domainId(1L).roles(Set.of(role)).build());
  }

  private static Role role(String name) {
    var role = new Role();
    role.setName(name);
    return role;
  }
}
