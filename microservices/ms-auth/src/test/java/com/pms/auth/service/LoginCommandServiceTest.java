package com.pms.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.pms.auth.model.Role;
import com.pms.auth.model.User;
import com.pms.auth.repository.LoginCommandRepository;
import com.pms.auth.repository.RoleRepository;
import com.pms.auth.repository.UserRepository;
import com.pms.exception.BadRequestException;
import com.pms.login.message.LoginAction;
import com.pms.login.message.LoginCommand;
import com.pms.login.message.PersonRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** The messages with a real database. */
@DataJpaTest
@Import({LoginCommandService.class, UserService.class})
class LoginCommandServiceTest {

  private static final Long PERSON = 3L;

  @Autowired private LoginCommandService service;
  @Autowired private LoginCommandRepository commands;
  @Autowired private UserRepository users;
  @Autowired private RoleRepository roles;
  @MockitoBean private PasswordEncoder passwordEncoder;

  @BeforeEach
  void setUp() {
    for (var name : PersonRole.values()) {
      var role = new Role();
      role.setName(name.name());
      roles.save(role);
    }
  }

  @Test
  void createsChangesAndDisables() {
    service.apply(save(1L, PERSON, "ann@pms.ie", "hash"));
    assertThat(login().getPasswordHash()).isEqualTo("hash");

    service.apply(save(2L, PERSON, "new@pms.ie", null));
    assertThat(login().getEmail()).isEqualTo("new@pms.ie");
    assertThat(login().getPasswordHash()).isEqualTo("hash");

    service.apply(disable(3L));
    assertThat(users.findByDomainIdAndRoleName(PERSON, "ROLE_DOCTOR")).isEmpty();
    assertThat(users.findAll().getFirst().getEnabled()).isFalse();
  }

  @Test
  void theEmailOfADeletedPersonCanBeUsedAgain() {
    service.apply(save(1L, PERSON, "ann@pms.ie", "hash"));
    service.apply(disable(2L));

    service.apply(save(3L, 4L, "ann@pms.ie", "other"));

    assertThat(users.findByEmail("ann@pms.ie")).map(User::getDomainId).contains(4L);
    assertThat(users.count()).isEqualTo(2);
  }

  @Test
  void aRepeatedOrLateMessageChangesNothing() {
    service.apply(save(1L, PERSON, "old@pms.ie", "hash"));
    service.apply(save(2L, PERSON, "new@pms.ie", "hash"));
    service.apply(save(1L, PERSON, "old@pms.ie", "hash"));
    assertThat(login().getEmail()).isEqualTo("new@pms.ie");

    service.apply(disable(3L));
    service.apply(save(2L, PERSON, "new@pms.ie", "hash"));
    assertThat(users.findByDomainIdAndRoleName(PERSON, "ROLE_DOCTOR")).isEmpty();
  }

  /** So the same message can succeed later, for example when the other login is gone. */
  @Test
  void aFailedMessageIsNotCountedAsDone() {
    service.apply(save(1L, 4L, "ann@pms.ie", "hash"));

    assertThatThrownBy(() -> service.apply(save(2L, PERSON, "ann@pms.ie", "hash")))
        .isInstanceOf(BadRequestException.class)
        .hasFieldOrPropertyWithValue(
            "errorMessage", "Another login already uses the email 'ann@pms.ie'");
    assertThat(commands.count()).isEqualTo(1);
  }

  @Test
  void withoutALoginAndWithoutAPasswordThereIsNothingToChange() {
    service.apply(save(1L, PERSON, "ann@pms.ie", null));

    assertThat(users.count()).isZero();
  }

  private User login() {
    return users.findByDomainIdAndRoleName(PERSON, "ROLE_DOCTOR").orElseThrow();
  }

  private static LoginCommand save(Long id, Long person, String email, String hash) {
    return new LoginCommand(id, LoginAction.SAVE, PersonRole.ROLE_DOCTOR, person, email, hash);
  }

  private static LoginCommand disable(Long id) {
    return new LoginCommand(id, LoginAction.DISABLE, PersonRole.ROLE_DOCTOR, PERSON, null, null);
  }
}
