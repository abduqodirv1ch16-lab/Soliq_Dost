package uz.pdp.soliqDost.auth;

import org.junit.jupiter.api.Test;
import uz.pdp.soliqDost.service.auth.PasswordResetTokenGenerator;

import static org.junit.jupiter.api.Assertions.*;

class PasswordResetTokenGeneratorTest {

    private final PasswordResetTokenGenerator generator =
            new PasswordResetTokenGenerator();

    @Test
    void shouldGenerateToken() {

        String token = generator.generateToken();

        assertEquals(43, token.length());
        assertTrue(token.matches("[A-Za-z0-9_-]{43}"));
    }

    @Test
    void shouldGenerateDifferentTokens() {

        String first = generator.generateToken();
        String second = generator.generateToken();

        assertNotEquals(first, second);
    }

    @Test
    void shouldHashToken() {

        String rawToken = generator.generateToken();

        String hash = generator.hashToken(rawToken);

        assertEquals(64, hash.length());
        assertNotEquals(rawToken, hash);
    }

    @Test
    void sameTokenShouldHaveSameHash() {

        String rawToken = generator.generateToken();

        assertEquals(
                generator.hashToken(rawToken),
                generator.hashToken(rawToken)
        );
    }
}