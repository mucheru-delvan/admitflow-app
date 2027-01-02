package com.admitflow.backend.enrolment.imports;

import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/** TODO: return the signed-in staff member's institution id. Until then every import is refused. */
@Component
public class PendingInstitution implements CurrentInstitution {
    @Override
    public UUID id(Authentication user) {
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Staff institution lookup not connected yet");
    }
}
