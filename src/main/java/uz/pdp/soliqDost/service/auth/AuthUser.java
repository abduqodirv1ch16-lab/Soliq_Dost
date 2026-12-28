package uz.pdp.soliqDost.service.auth;

import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import uz.pdp.soliqDost.common.AuthenticatedUser;
import uz.pdp.soliqDost.common.Role;
import uz.pdp.soliqDost.domain.entity.auth.User;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;

public class AuthUser implements UserDetails, AuthenticatedUser {

    private final Long id;
    private final String username;
    private final String passwordHash;
    private final Role role;
    private final boolean enabled;
    private final OffsetDateTime lockedUntil;
    @Getter
    private final boolean mfaEnabled;
    @Getter
    private final String locale;

    public AuthUser(User user){
        this.id = user.getId();
        this.username = user.getUsername();
        this.passwordHash = user.getPasswordHash();
        this.role = user.getRole();
        this.enabled = user.isEnabled();
        this.lockedUntil = user.getLockedUntil();
        this.mfaEnabled = user.isMfaEnabled();
        this.locale = user.getLocale();
    }


    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public Long getId() {
        return id;
    }

    @Override
    public boolean isAccountNonLocked() {
        if (lockedUntil == null || lockedUntil.isBefore(OffsetDateTime.now())) {
            return true;
        }
        return false;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    public boolean isMfaRequired() {
        return role == Role.ADMIN || role == Role.ACCOUNTANT;
    }
}
