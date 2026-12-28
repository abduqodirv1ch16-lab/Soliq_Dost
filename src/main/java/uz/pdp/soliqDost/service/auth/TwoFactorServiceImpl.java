package uz.pdp.soliqDost.service.auth;

import dev.samstevens.totp.code.CodeVerifier;
import dev.samstevens.totp.code.DefaultCodeGenerator;
import dev.samstevens.totp.code.DefaultCodeVerifier;
import dev.samstevens.totp.exceptions.QrGenerationException;
import dev.samstevens.totp.qr.QrData;
import dev.samstevens.totp.qr.ZxingPngQrGenerator;
import dev.samstevens.totp.secret.DefaultSecretGenerator;
import dev.samstevens.totp.secret.SecretGenerator;
import dev.samstevens.totp.time.SystemTimeProvider;
import dev.samstevens.totp.util.Utils;
import org.springframework.stereotype.Service;
import uz.pdp.soliqDost.service.auth.api.TwoFactorService;
import dev.samstevens.totp.code.CodeGenerator;
import dev.samstevens.totp.code.DefaultCodeGenerator;
import dev.samstevens.totp.exceptions.CodeGenerationException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.OptionalLong;


@Service
public class TwoFactorServiceImpl implements TwoFactorService {

    private static final String ISSUER = "SoliqDost";

    private final SecretGenerator secretGenerator = new DefaultSecretGenerator();
    private final CodeVerifier codeVerifier = new DefaultCodeVerifier(new DefaultCodeGenerator(), new SystemTimeProvider());
    private static final int TIME_PERIOD = 30;
    private final CodeGenerator codeGenerator = new DefaultCodeGenerator();

    @Override
    public String generateSecret() {
        return secretGenerator.generate();
    }

    @Override
    public String qrCodeDataUri(String username, String secret) {
        QrData data = new QrData.Builder()
                .label(username)
                .secret(secret)
                .issuer(ISSUER)
                .build();
        try {
            byte[] png = new ZxingPngQrGenerator().generate(data);
            return Utils.getDataUriForImage(png, "image/png");
        } catch (QrGenerationException e) {
            throw new IllegalStateException("QR kod yaratib bo'lmadi", e);
        }
    }

    /**
     * Foydalanuvchi kiritgan TOTP kodini joriy vaqt oralig'i hamda undan oldingi va keyingi vaqt oraliqlari bilan solishtiradi.
     *
     * Kod mos kelgan taqdirda uning vaqt oralig'ini qaytaradi. Bu qiymat koddan takroriy foydalanishni aniqlash uchun ishlatiladi.
     *
     * Kod noto'g'ri yoki eskirgan bo'lsa, OptionalLong.empty() qaytariladi.
     */

    @Override
    public OptionalLong findMatchingTimeStep(String secret, String code) {

        if (secret == null || secret.isBlank() || code == null || !code.matches("[0-9]{6}")) {
            return OptionalLong.empty();
        }
        long currentStep = Instant.now().getEpochSecond() / TIME_PERIOD;
        try {
            for (long step = currentStep + 1; step >= currentStep - 1; step--) {
                String expectedCode = codeGenerator.generate(secret, step);
                if (MessageDigest.isEqual(expectedCode.getBytes(StandardCharsets.US_ASCII), code.getBytes(StandardCharsets.US_ASCII))) {
                    return OptionalLong.of(step);
                }
            }

        } catch (CodeGenerationException e) {
            return OptionalLong.empty();
        }
        return OptionalLong.empty();
    }
}