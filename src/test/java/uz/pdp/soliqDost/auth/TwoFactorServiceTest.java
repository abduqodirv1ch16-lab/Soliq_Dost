package uz.pdp.soliqDost.auth;

import dev.samstevens.totp.code.DefaultCodeGenerator;
import dev.samstevens.totp.time.SystemTimeProvider;
import org.junit.jupiter.api.Test;
import uz.pdp.soliqDost.service.auth.TwoFactorServiceImpl;
import uz.pdp.soliqDost.service.auth.api.TwoFactorService;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TwoFactorServiceTest {

    private final TwoFactorService service = new TwoFactorServiceImpl();

    // Authenticator ilovasi qiladigan ishni o'zimiz qilamiz: kalitdan hozirgi 6 xonali kodni hisoblaymiz
    private String currentCode(String secret, long bucketShift) throws Exception {
        long bucket = Math.floorDiv(new SystemTimeProvider().getTime(), 30) + bucketShift;
        return new DefaultCodeGenerator().generate(secret, bucket);
    }

    @Test
    void generatedSecretsAreDifferent() {
        assertNotEquals(service.generateSecret(), service.generateSecret());
    }

    @Test
    void currentCodeIsAccepted() throws Exception {
        String secret = service.generateSecret();
        assertTrue(service.verifyCode(secret, currentCode(secret, 0)));
    }

    @Test
    void codeFromFarFutureIsRejected() throws Exception {
        String secret = service.generateSecret();
        assertFalse(service.verifyCode(secret, currentCode(secret, 100)));
    }

    @Test
    void codeOfAnotherSecretIsRejected() throws Exception {
        String secret = service.generateSecret();
        String otherSecret = service.generateSecret();
        assertFalse(service.verifyCode(secret, currentCode(otherSecret, 0)));
    }

    @Test
    void qrCodeIsPngDataUri() {
        String uri = service.qrCodeDataUri("ali123", service.generateSecret());
        assertTrue(uri.startsWith("data:image/png;base64,"));
    }
}