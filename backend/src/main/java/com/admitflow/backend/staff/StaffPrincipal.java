package com.admitflow.backend.staff;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

public class StaffPrincipal implements UserDetails {

    private final UUID staffId;
    private final UUID institutionId;
    private final String email;
    private final String passwordHash;
    private final String role;

    public StaffPrincipal(Staff staff) {
        this.staffId = staff.getId();
        this.institutionId = staff.getInstitutionId();
        this.email = staff.getEmail();
        this.passwordHash = staff.getPasswordHash();
        this.role = staff.getRole();
    }

    public UUID getStaffId() { return staffId; }
    public UUID getInstitutionId() { return institutionId; }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Override public String getPassword() { return passwordHash; }
    @Override public String getUsername() { return email; }
}
