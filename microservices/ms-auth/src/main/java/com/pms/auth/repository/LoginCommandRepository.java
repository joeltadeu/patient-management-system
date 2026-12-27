package com.pms.auth.repository;

import com.pms.auth.model.LoginCommandRecord;
import org.springframework.data.jpa.repository.JpaRepository;

/** Database access for the messages that were carried out. */
public interface LoginCommandRepository
    extends JpaRepository<LoginCommandRecord, LoginCommandRecord.Person> {}
