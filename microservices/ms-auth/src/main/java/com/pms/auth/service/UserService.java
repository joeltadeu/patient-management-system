package com.pms.auth.service;

import com.pms.auth.model.User;
import com.pms.auth.repository.RoleRepository;
import com.pms.auth.repository.UserRepository;
import com.pms.exception.BadRequestException;
import com.pms.models.dto.auth.CreateUserRequest;
import com.pms.models.dto.auth.CreateUserResponse;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Creates and disables login accounts. */
@Service
@Slf4j
@RequiredArgsConstructor
public class UserService {

  /** Takes the place of the real one. No address can end in .invalid, so nobody ever has it. */
  private static final String FREED_EMAIL = "deleted-%d@deleted.invalid";

  private final UserRepository userRepository;
  private final RoleRepository roleRepository;
  private final PasswordEncoder passwordEncoder;

  /** An administrator adds a login by hand. */
  @Transactional
  public CreateUserResponse create(CreateUserRequest request) {
    if (request.getDomainId() != null
        && userRepository
            .findByDomainIdAndRoleName(request.getDomainId(), request.getRole())
            .isPresent()) {
      throw new BadRequestException("This person already has a login. Disable it first");
    }
    var user =
        add(
            request.getDomainId(),
            request.getRole(),
            request.getEmail(),
            passwordEncoder.encode(request.getPassword()));

    return CreateUserResponse.builder()
        .id(user.getId())
        .email(user.getEmail())
        .role(request.getRole())
        .domainId(user.getDomainId())
        .build();
  }

  /**
   * Gives a doctor or patient this email to log in with. Someone without a login gets one, unless
   * there is no password for it.
   */
  @Transactional
  public void saveLogin(Long domainId, String role, String email, String passwordHash) {
    var user = userRepository.findByDomainIdAndRoleName(domainId, role);
    if (user.isPresent()) {
      changeEmail(user.get(), email);
    } else if (passwordHash != null) {
      add(domainId, role, email, passwordHash);
    }
  }

  private void changeEmail(User user, String email) {
    if (user.getEmail().equals(email)) {
      return;
    }
    if (userRepository.existsByEmailAndIdNot(email, user.getId())) {
      throw emailTaken(email);
    }
    user.setEmail(email);
    userRepository.save(user);
    log.info("Email of auth user id={} changed", user.getId());
  }

  private User add(Long domainId, String roleName, String email, String passwordHash) {
    if (userRepository.existsByEmail(email)) {
      throw emailTaken(email);
    }
    var role =
        roleRepository
            .findByName(roleName)
            .orElseThrow(
                () ->
                    new BadRequestException(
                        "Unknown role '%s'. Accepted: ROLE_DOCTOR, ROLE_PATIENT, ROLE_HEALTHCARE_ADMIN"
                            .formatted(roleName)));
    var user =
        userRepository.save(
            User.builder()
                .email(email)
                .passwordHash(passwordHash)
                .domainId(domainId)
                .enabled(true)
                .roles(Set.of(role))
                .build());
    log.info("Auth user created with id={}, role={}, domainId={}", user.getId(), roleName, domainId);
    return user;
  }

  private static BadRequestException emailTaken(String email) {
    return new BadRequestException("Another login already uses the email '%s'".formatted(email));
  }

  /** Disables the login but keeps it, to know later what it did. Its email can be used again. */
  @Transactional
  public void disableByDomainId(Long domainId, String role) {
    log.info("Disabling auth user for domainId={}, role={}", domainId, role);
    userRepository
        .findByDomainIdAndRoleName(domainId, role)
        .ifPresent(
            user -> {
              user.setEnabled(false);
              user.setEmail(FREED_EMAIL.formatted(user.getId()));
              userRepository.save(user);
              log.info("Auth user id={} disabled", user.getId());
            });
  }
}
