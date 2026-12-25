package com.jmanagement.database.doctor;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Creates and seeds the doctor schema: Flyway runs the migrations when this starts. */
@SpringBootApplication
public class DoctorDatabaseApplication {

  public static void main(String[] args) {
    SpringApplication.run(DoctorDatabaseApplication.class, args);
  }
}
