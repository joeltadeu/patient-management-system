package com.jmanagement.database.auth;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Creates and seeds the auth schema: Flyway runs the migrations when this starts. */
@SpringBootApplication
public class AuthDatabaseApplication {

  public static void main(String[] args) {
    SpringApplication.run(AuthDatabaseApplication.class, args);
  }
}
