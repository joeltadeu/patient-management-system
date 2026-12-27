package com.pms.login.outbox;

import com.pms.login.message.PersonRole;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Settings of the outbox.
 *
 * @param role whose logins this service asks for
 * @param resultsQueue where the authentication service answers
 * @param resendAfter how long to wait for an answer before the message is sent once more
 */
@ConfigurationProperties("pms.login")
public record LoginProperties(
    PersonRole role, String resultsQueue, @DefaultValue("10m") Duration resendAfter) {}
