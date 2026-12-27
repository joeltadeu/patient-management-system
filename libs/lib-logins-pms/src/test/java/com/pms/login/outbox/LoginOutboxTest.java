package com.pms.login.outbox;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.pms.exception.ConflictException;
import com.pms.login.message.LoginAction;
import com.pms.login.message.LoginCommand;
import com.pms.login.message.LoginMessagingAutoConfiguration;
import com.pms.login.message.LoginQueues;
import com.pms.login.message.LoginResult;
import com.pms.login.message.PersonRole;
import com.pms.models.dto.auth.LoginState;
import com.pms.models.dto.auth.LoginStatusResponse;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.AmqpIOException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.rabbit.core.RabbitOperations;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.security.crypto.bcrypt.BCrypt;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** The outbox with a real database, and RabbitMQ replaced. */
@DataJpaTest(properties = "pms.login.publish-interval=1h")
@ImportAutoConfiguration({
  LoginOutboxAutoConfiguration.class,
  LoginMessagingAutoConfiguration.class
})
class LoginOutboxTest {

  private static final Long PERSON = 7L;
  private static final LoginStatusResponse PENDING =
      new LoginStatusResponse(LoginState.PENDING, null);
  private static final LoginStatusResponse UP_TO_DATE =
      new LoginStatusResponse(LoginState.UP_TO_DATE, null);

  @SpringBootConfiguration
  @EnableAutoConfiguration
  static class Application {}

  @Autowired private LoginOutbox outbox;
  @Autowired private LoginPublisher publisher;
  @Autowired private LoginResultListener results;
  @Autowired private LoginRequestRepository requests;
  @MockitoBean private RabbitOperations rabbit;

  @BeforeEach
  void theChannelIsRabbitItself() {
    when(rabbit.invoke(any()))
        .thenAnswer(
            call ->
                call.<RabbitOperations.OperationsCallback<?>>getArgument(0).doInRabbit(rabbit));
  }

  @Test
  void aNewPersonGetsALoginWithAHashedPassword() {
    outbox.create(PERSON, "ann@pms.ie", "Secret@123");
    publisher.publish();

    var command = sent(1).getFirst();
    assertThat(command.action()).isEqualTo(LoginAction.SAVE);
    assertThat(command.role()).isEqualTo(PersonRole.ROLE_DOCTOR);
    assertThat(command.personId()).isEqualTo(PERSON);
    assertThat(command.email()).isEqualTo("ann@pms.ie");
    assertThat(BCrypt.checkpw("Secret@123", command.passwordHash())).isTrue();
    assertThat(outbox.status(PERSON)).isEqualTo(PENDING);
  }

  @Test
  void theMessageSaysWhereToAnswer() {
    outbox.disable(PERSON);
    publisher.publish();

    var processor = ArgumentCaptor.forClass(MessagePostProcessor.class);
    verify(rabbit)
        .convertAndSend(eq(""), eq(LoginQueues.COMMANDS), any(Object.class), processor.capture());
    var message = processor.getValue().postProcessMessage(new Message(new byte[0]));
    assertThat(message.getMessageProperties().getReplyTo()).isEqualTo("results");
  }

  @Test
  void aMessageIsSentOnceAndForgottenWhenItIsDone() {
    outbox.create(PERSON, "ann@pms.ie", "Secret@123");
    publisher.publish();
    publisher.publish();

    results.receive(new LoginResult(sent(1).getFirst().id(), null));

    assertThat(outbox.status(PERSON)).isEqualTo(UP_TO_DATE);
    assertThat(requests.count()).isZero();
  }

  @Test
  void withoutAnAnswerItIsSentAgain() {
    outbox.disable(PERSON);
    publisher.publish();
    var id = sent(1).getFirst().id();
    requests.markSent(id, LocalDateTime.now().minusMinutes(11));

    publisher.publish();

    assertThat(sent(2)).extracting(LoginCommand::id).containsExactly(id, id);
  }

  @Test
  void whenRabbitMqIsDownTheMessageWaits() {
    outbox.disable(PERSON);
    doThrow(new AmqpIOException(new IOException("down")))
        .doNothing()
        .when(rabbit)
        .waitForConfirmsOrDie(anyLong());

    publisher.publish();
    assertThat(requests.findAll().getFirst().getSentAt()).isNull();
    publisher.publish();

    assertThat(sent(2)).hasSize(2);
    verify(rabbit, times(2)).waitForConfirmsOrDie(anyLong());
  }

  @Test
  void aFailureIsShownAndCanBeTriedAgain() {
    outbox.create(PERSON, "taken@pms.ie", "Secret@123");
    publisher.publish();
    var id = sent(1).getFirst().id();

    results.receive(new LoginResult(id, "The email is taken"));
    assertThat(outbox.status(PERSON))
        .isEqualTo(new LoginStatusResponse(LoginState.FAILED, "The email is taken"));
    publisher.publish(); // a failed one is not sent by itself
    sent(1);

    outbox.retry(PERSON);
    assertThat(outbox.status(PERSON)).isEqualTo(PENDING);
    publisher.publish();
    assertThat(sent(2)).extracting(LoginCommand::id).containsExactly(id, id);
  }

  @Test
  void onlyAFailedChangeCanBeTriedAgain() {
    assertThatThrownBy(() -> outbox.retry(PERSON)).isInstanceOf(ConflictException.class);
    outbox.disable(PERSON);
    assertThatThrownBy(() -> outbox.retry(PERSON)).isInstanceOf(ConflictException.class);
  }

  @Test
  void aCorrectedEmailKeepsThePasswordAndReplacesTheOldMessage() {
    outbox.create(PERSON, "taken@pms.ie", "Secret@123");
    publisher.publish();
    var old = sent(1).getFirst();
    results.receive(new LoginResult(old.id(), "The email is taken"));

    outbox.changeEmail(PERSON, "free@pms.ie");
    publisher.publish();

    var corrected = sent(2).getLast();
    assertThat(corrected.id()).isGreaterThan(old.id());
    assertThat(corrected.email()).isEqualTo("free@pms.ie");
    assertThat(corrected.passwordHash()).isEqualTo(old.passwordHash());
    results.receive(new LoginResult(old.id(), null)); // too late
    assertThat(outbox.status(PERSON)).isEqualTo(PENDING);
  }

  @Test
  void theEmailOfAnExistingLoginChangesWithoutAPassword() {
    outbox.changeEmail(PERSON, "new@pms.ie");
    publisher.publish();

    assertThat(sent(1).getFirst().passwordHash()).isNull();
  }

  /** Otherwise someone who was deleted could keep a login that works. */
  @Test
  void disablingIsNeverGivenUp() {
    outbox.disable(PERSON);
    publisher.publish();
    var id = sent(1).getFirst().id();

    results.receive(new LoginResult(id, "The database is away"));
    requests.markSent(id, LocalDateTime.now().minusMinutes(11));
    publisher.publish();

    assertThat(sent(2)).hasSize(2);
  }

  /** A note without the person, or the other way round, is what the outbox prevents. */
  @Test
  @Transactional(propagation = Propagation.NOT_SUPPORTED)
  void aChangeNeedsTheTransactionOfThePerson() {
    assertThatThrownBy(() -> outbox.create(PERSON, "ann@pms.ie", "Secret@123"))
        .isInstanceOf(IllegalTransactionStateException.class);
  }

  private List<LoginCommand> sent(int times) {
    var command = ArgumentCaptor.forClass(Object.class);
    verify(rabbit, times(times))
        .convertAndSend(anyString(), anyString(), command.capture(), any(MessagePostProcessor.class));
    return command.getAllValues().stream().map(LoginCommand.class::cast).toList();
  }
}
