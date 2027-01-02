package com.admitflow.backend.enrolment.imports;

import java.util.UUID;
import org.springframework.security.core.Authentication;

/** Implement this with your login code: which institution does this user belong to? */
public interface CurrentInstitution {
    UUID id(Authentication user);
}
