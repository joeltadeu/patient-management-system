package com.pms.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/** The demo logins documented in the database script must really work. */
class SeedUsersTest {

  private static final Path SCRIPT = Path.of("../../databases/scripts/pms-management.sql");

  @ParameterizedTest
  @CsvSource({
    "admin@pms.ie, Admin@1234!",
    "dr.smith@pms.ie, Doctor@1234!",
    "john.doe@pms.ie, Patient@1234!"
  })
  void documentedPasswordMatchesTheSeededHash(String email, String password) throws Exception {
    var hash =
        Pattern.compile("VALUES \\('" + Pattern.quote(email) + "',\\s+'([^']+)'")
            .matcher(Files.readString(SCRIPT));

    assertThat(hash.find()).isTrue();
    assertThat(new BCryptPasswordEncoder().matches(password, hash.group(1))).isTrue();
  }
}
