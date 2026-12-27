package com.pms.auth.model;

import com.pms.login.message.PersonRole;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** The last message about a person that was carried out. */
@Entity
@Table(name = "login_commands")
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class LoginCommandRecord {

  @EmbeddedId private Person person;

  @Column(nullable = false)
  private Long commandId;

  /** A doctor and a patient can have the same number. */
  @Embeddable
  public record Person(@Enumerated(EnumType.STRING) PersonRole role, Long personId)
      implements Serializable {}
}
