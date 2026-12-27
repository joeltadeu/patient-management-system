package com.pms.auth.service;

import com.pms.auth.model.LoginCommandRecord;
import com.pms.auth.model.LoginCommandRecord.Person;
import com.pms.auth.repository.LoginCommandRepository;
import com.pms.login.message.LoginCommand;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Carries out each message once, although RabbitMQ can deliver it more than once. */
@Service
@Slf4j
@RequiredArgsConstructor
public class LoginCommandService {

  private final LoginCommandRepository commands;
  private final UserService users;

  /** The change and the note that it is done are saved together. */
  @Transactional
  public void apply(LoginCommand command) {
    var person = new Person(command.role(), command.personId());
    long last = commands.findById(person).map(LoginCommandRecord::getCommandId).orElse(0L);
    if (command.id() <= last) {
      log.info("{} was already done, or a newer one was", command);
      return;
    }
    switch (command.action()) {
      case SAVE ->
          users.saveLogin(
              command.personId(), command.role().name(), command.email(), command.passwordHash());
      case DISABLE -> users.disableByDomainId(command.personId(), command.role().name());
    }
    commands.save(new LoginCommandRecord(person, command.id()));
  }
}
