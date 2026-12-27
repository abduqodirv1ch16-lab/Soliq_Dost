package uz.pdp.soliqDost.auth;

import org.junit.jupiter.api.Test;
import uz.pdp.soliqDost.domain.entity.auth.PasswordResetToken;

import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.*;

/** Tiklash tokeni faqat amal qilish muddati ichida va bir marta ishlatilishini tekshiradi. */
class PasswordResetTokenTest {

    @Test
    void expiresExactlyAtDeadline() {
        OffsetDateTime now = OffsetDateTime.now();
        PasswordResetToken token = new PasswordResetToken();
        token.setExpiresAt(now.plusMinutes(30));
        assertTrue(token.isValidAt(now));
        assertFalse(token.isValidAt(now.plusMinutes(30)));
    }

    @Test
    void usedTokenCannotBeReused() {
        OffsetDateTime now = OffsetDateTime.now();
        PasswordResetToken token = new PasswordResetToken();
        token.setExpiresAt(now.plusMinutes(30));
        token.setUsedAt(now);
        assertFalse(token.isValidAt(now));
    }
}
