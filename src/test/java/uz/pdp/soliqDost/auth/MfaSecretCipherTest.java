package uz.pdp.soliqDost.auth;

import org.junit.jupiter.api.Test;
import uz.pdp.soliqDost.service.auth.MfaSecretCipher;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

/**
 * TOTP maxfiy kalitlarini shifrlash mexanizmining to'g'ri ishlashini tekshiruvchi unit testlar.
 *
 * Shifrlangan qiymatni asl holatiga qaytarish, tasodifiy IV ishlatilishini va boshqa foydalanuvchi
 * shifrlangan secretni ocholmasligini tekshiradi.
 */
class MfaSecretCipherTest {

    private final MfaSecretCipher cipher = new MfaSecretCipher(
            Base64.getEncoder()
                    .encodeToString(new byte[32])
    );

    @Test
    void shouldEncryptAndDecryptSecret() {

        String secret = "TESTSECRET123";
        String encrypted = cipher.encrypt(1L, secret);
        assertNotEquals(secret, encrypted);

        assertEquals(secret, cipher.decrypt(1L, encrypted));
    }

    @Test
    void shouldGenerateDifferentCiphertexts() {

        String secret = "TESTSECRET123";
        assertNotEquals(cipher.encrypt(1L, secret), cipher.encrypt(1L, secret));
    }

    @Test
    void anotherUserShouldNotDecryptSecret() {
        String encrypted = cipher.encrypt(1L, "TESTSECRET123");
        assertThrows(IllegalStateException.class, () -> cipher.decrypt(2L, encrypted));
    }
}