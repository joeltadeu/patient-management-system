package com.pms.performance.payload;

import net.datafaker.Faker;
import java.time.format.DateTimeFormatter;

public class PatientPayloadBuilder {

  private static final Faker faker = new Faker();
  private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
  private static final String INITIAL_PASSWORD = "Patient@1234!";

  public static String build() {
    String firstName = randomFirstName();
    String lastName = randomLastName();
    String email = buildEmail(firstName, lastName);
    String dateOfBirth = randomDateOfBirth();
    String address = randomAddress();

    return String.format(
        "{ \"firstName\": \"%s\", "
            + "\"lastName\": \"%s\", "
            + "\"email\": \"%s\", "
            + "\"address\": \"%s\", "
            + "\"dateOfBirth\": \"%s\", "
            + "\"initialPassword\": \"%s\" }",
        firstName, lastName, email, address, dateOfBirth, INITIAL_PASSWORD);
  }

  private static String randomFirstName() {
    return faker.name().firstName();
  }

  private static String randomLastName() {
    return faker.name().lastName();
  }

  private static String buildEmail(String firstName, String lastName) {
    return (firstName + "." + lastName + "." + faker.number().digits(4) + "@example.com")
        .toLowerCase();
  }

  private static String randomDateOfBirth() {
    return faker.timeAndDate().birthday(0, 90).format(DATE_FORMATTER);
  }

  private static String randomAddress() {
    return faker.address().fullAddress().replace("\"", "'");
  }
}
