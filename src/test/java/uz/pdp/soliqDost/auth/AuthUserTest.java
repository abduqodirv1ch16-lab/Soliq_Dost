package uz.pdp.soliqDost.auth;

import org.junit.jupiter.api.Test;
import uz.pdp.soliqDost.common.Role;
import uz.pdp.soliqDost.domain.entity.auth.User;
import uz.pdp.soliqDost.service.auth.AuthUser;

import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthUserTest {

    private User userLockedUntil(OffsetDateTime lockedUntil) {
        User user = new User();
        user.setUsername("ali123");
        user.setPasswordHash("hash");
        user.setLockedUntil(lockedUntil);
        return user;
    }

    @Test
    void accountIsNotLockedWhenLockedUntilIsNull() {
        assertTrue(new AuthUser(userLockedUntil(null)).isAccountNonLocked());
    }

    @Test
    void accountIsLockedWhenLockedUntilIsInFuture() {
        AuthUser authUser = new AuthUser(userLockedUntil(OffsetDateTime.now().plusMinutes(15)));
        assertFalse(authUser.isAccountNonLocked());
    }

    @Test
    void accountIsUnlockedWhenLockedUntilIsInPast() {
        AuthUser authUser = new AuthUser(userLockedUntil(OffsetDateTime.now().minusMinutes(1)));
        assertTrue(authUser.isAccountNonLocked());
    }

    @Test
    void roleBecomesAuthorityWithRolePrefix() {
        User user = userLockedUntil(null);
        user.setRole(Role.ACCOUNTANT);
        AuthUser authUser = new AuthUser(user);
        assertEquals("ROLE_ACCOUNTANT", authUser.getAuthorities().iterator().next().getAuthority());
    }
}