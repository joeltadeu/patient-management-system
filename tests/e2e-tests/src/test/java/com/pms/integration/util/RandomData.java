package com.pms.integration.util;

import java.util.UUID;
import net.datafaker.Faker;

public class RandomData {
  private static final Faker faker = new Faker();

  public static String randomFirstName() {
    return faker.name().firstName();
  }

  public static String randomLastName() {
    return faker.name().lastName();
  }

  /** Never used before: the email of someone who was deleted stays taken. */
  public static String randomEmail(String first, String last) {
    return (first + "." + last + "." + UUID.randomUUID() + "@example.com").toLowerCase();
  }
}
