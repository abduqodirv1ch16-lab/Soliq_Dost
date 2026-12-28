package uz.pdp.soliqDost.auth;

import org.junit.jupiter.api.Test;
import uz.pdp.soliqDost.domain.entity.auth.EmailVerificationToken;

import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Email tasdiqlash tokenining amal qilish muddati
 * va ishlatilganlik holatini tekshiruvchi unit testlar.
 */
class EmailVerificationTokenTest {

    @Test
    void validTokenShouldReturnTrue() {

        OffsetDateTime now = OffsetDateTime.now();

        EmailVerificationToken token = new EmailVerificationToken();
        token.setExpiresAt(now.plusMinutes(30));
        assertTrue(token.isValidAt(now));
    }

    @Test
    void expiredTokenShouldReturnFalse() {

        OffsetDateTime now = OffsetDateTime.now();
        EmailVerificationToken token = new EmailVerificationToken();
        token.setExpiresAt(now.minusMinutes(1));
        assertFalse(token.isValidAt(now));
    }

    @Test
    void usedTokenShouldReturnFalse() {

        OffsetDateTime now = OffsetDateTime.now();
        EmailVerificationToken token = new EmailVerificationToken();
        token.setExpiresAt(now.plusMinutes(30));
        token.setUsedAt(now);

        assertFalse(token.isValidAt(now));
    }

    @Test
    void tokenAtExpirationTimeShouldReturnFalse() {

        OffsetDateTime now = OffsetDateTime.now();
        EmailVerificationToken token = new EmailVerificationToken();
        token.setExpiresAt(now);
        assertFalse(token.isValidAt(now));
    }
}