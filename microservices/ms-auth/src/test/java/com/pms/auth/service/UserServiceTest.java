package com.pms.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.pms.auth.model.Role;
import com.pms.auth.model.User;
import com.pms.auth.repository.RoleRepository;
import com.pms.auth.repository.UserRepository;
import com.pms.exception.BadRequestException;
import com.pms.models.dto.auth.CreateUserRequest;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

  @Mock private UserRepository userRepository;
  @Mock private RoleRepository roleRepository;
  @Mock private PasswordEncoder passwordEncoder;
  @InjectMocks private UserService service;

  private final CreateUserRequest request =
      new CreateUserRequest("ann@pms.ie", "Secret@123", "ROLE_DOCTOR", 3L);

  @Test
  void changesTheLoginEmail() {
    var user = User.builder().id(1L).email("old@pms.ie").build();
    when(userRepository.findByDomainIdAndRoleName(3L, "ROLE_DOCTOR")).thenReturn(Optional.of(user));

    service.changeEmail(3L, "ROLE_DOCTOR", "new@pms.ie");

    assertThat(user.getEmail()).isEqualTo("new@pms.ie");
    verify(userRepository).save(user);
  }

  @Test
  void anEmailOfSomeoneElseIsRejected() {
    var user = User.builder().id(1L).email("old@pms.ie").build();
    when(userRepository.findByDomainIdAndRoleName(3L, "ROLE_DOCTOR")).thenReturn(Optional.of(user));
    when(userRepository.existsByEmailAndIdNot("new@pms.ie", 1L)).thenReturn(true);

    assertThatThrownBy(() -> service.changeEmail(3L, "ROLE_DOCTOR", "new@pms.ie"))
        .isInstanceOf(BadRequestException.class);
    verify(userRepository, never()).save(any());
  }

  @Test
  void theSameEmailOrNoAccountChangesNothing() {
    var user = User.builder().id(1L).email("old@pms.ie").build();
    when(userRepository.findByDomainIdAndRoleName(3L, "ROLE_DOCTOR"))
        .thenReturn(Optional.of(user), Optional.empty());

    service.changeEmail(3L, "ROLE_DOCTOR", "old@pms.ie");
    service.changeEmail(3L, "ROLE_DOCTOR", "new@pms.ie");

    verify(userRepository, never()).save(any());
  }

  @Test
  void createsAnEnabledAccountWithAHashedPassword() {
    var role = new Role();
    role.setName("ROLE_DOCTOR");
    when(roleRepository.findByName("ROLE_DOCTOR")).thenReturn(Optional.of(role));
    when(passwordEncoder.encode("Secret@123")).thenReturn("hash");

    var response = service.create(request);

    var saved = ArgumentCaptor.forClass(User.class);
    verify(userRepository).save(saved.capture());
    assertThat(saved.getValue().getPasswordHash()).isEqualTo("hash");
    assertThat(saved.getValue().getEnabled()).isTrue();
    assertThat(response.getRole()).isEqualTo("ROLE_DOCTOR");
    assertThat(response.getDomainId()).isEqualTo(3L);
  }

  @Test
  void rejectsDuplicateEmailAndUnknownRole() {
    when(userRepository.existsByEmail("ann@pms.ie")).thenReturn(true, false);
    when(roleRepository.findByName("ROLE_DOCTOR")).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.create(request)).isInstanceOf(BadRequestException.class);
    assertThatThrownBy(() -> service.create(request)).isInstanceOf(BadRequestException.class);
    verify(userRepository, never()).save(any());
  }

  @Test
  void disablesTheAccountButKeepsIt() {
    var user = User.builder().id(1L).build();
    when(userRepository.findByDomainIdAndRoleName(3L, "ROLE_DOCTOR")).thenReturn(Optional.of(user));

    service.disableByDomainId(3L, "ROLE_DOCTOR");

    assertThat(user.getEnabled()).isFalse();
    verify(userRepository).save(user);
  }

  @Test
  void disablingAnUnknownAccountDoesNothing() {
    when(userRepository.findByDomainIdAndRoleName(3L, "ROLE_DOCTOR")).thenReturn(Optional.empty());

    service.disableByDomainId(3L, "ROLE_DOCTOR");

    verify(userRepository, never()).save(any());
  }
}
