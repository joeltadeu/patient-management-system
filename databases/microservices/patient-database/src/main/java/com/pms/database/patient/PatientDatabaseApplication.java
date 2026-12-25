package com.jmanagement.database.patient;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Creates and seeds the patient schema: Flyway runs the migrations when this starts. */
@SpringBootApplication
public class PatientDatabaseApplication {

  public static void main(String[] args) {
    SpringApplication.run(PatientDatabaseApplication.class, args);
  }
}
