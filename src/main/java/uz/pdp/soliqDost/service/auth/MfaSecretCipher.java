package uz.pdp.soliqDost.service.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * TOTP maxfiy kalitlarini xavfsiz saqlash uchun shifrlash va shifrdan chiqarish operatsiyalarini bajaradi.

 * AES-GCM algoritmi yordamida secretni bazaga yozishdan oldin shifrlaydi. Har bir shifrlashda tasodifiy IV
 * ishlatiladi va shifrlangan qiymat foydalanuvchi ID siga
 * bog'lanadi.

 * Asosiy shifrlash kaliti muhit o'zgaruvchisidan olinadi. Kalit va shifrlanmagan secret Git repozitoriyga
 * yoki dastur loglariga yozilmasligi kerak.
 */


@Component
public class MfaSecretCipher {

    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final String VERSION = "v1:";
    private static final int IV_LENGTH = 12;
    private static final int TAG_BITS = 128;
    private final SecretKeySpec key;
    private final SecureRandom random = new SecureRandom();

    public MfaSecretCipher(@Value("${SOLIQDOST_MFA_KEY}") String base64Key) {

        byte[] keyBytes = Base64.getDecoder().decode(base64Key);

        if (keyBytes.length != 32) {throw new IllegalStateException(
                "MFA shifrlash kaliti noto'g'ri"
        );
        }

        this.key = new SecretKeySpec(keyBytes, "AES");
    }

    public String encrypt(Long userId, String secret) {

        try {
            byte[] iv = new byte[IV_LENGTH];

            random.nextBytes(iv);

            Cipher cipher = Cipher.getInstance(ALGORITHM);

            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));

            cipher.updateAAD(aad(userId));

            byte[] encrypted = cipher.doFinal(secret.getBytes(StandardCharsets.UTF_8));

            byte[] result = ByteBuffer
                    .allocate(iv.length + encrypted.length).put(iv).put(encrypted).array();

            return VERSION + Base64.getEncoder().encodeToString(result);

        } catch (GeneralSecurityException e) {

            throw new IllegalStateException("MFA secretni shifrlab bo'lmadi");
        }
    }

    public String decrypt(Long userId, String encryptedSecret) {
        if (encryptedSecret == null || !encryptedSecret.startsWith(VERSION)) {
            throw new IllegalStateException("MFA maxfiy kaliti yaroqsiz");
        }
        try {

            byte[] data = Base64.getDecoder().decode(encryptedSecret.substring(VERSION.length()));

            if (data.length <= IV_LENGTH + TAG_BITS / 8) {
                throw new IllegalArgumentException();
            }

            ByteBuffer buffer = ByteBuffer.wrap(data);

            byte[] iv = new byte[IV_LENGTH];
            buffer.get(iv);

            byte[] encrypted = new byte[buffer.remaining()];
            buffer.get(encrypted);

            Cipher cipher = Cipher.getInstance(ALGORITHM);

            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));

            cipher.updateAAD(aad(userId));
            return new String(cipher.doFinal(encrypted), StandardCharsets.UTF_8);

        } catch (GeneralSecurityException | IllegalArgumentException e) {

            throw new IllegalStateException("MFA secretni o'qib bo'lmadi");
        }
    }

    private byte[] aad(Long userId) {

        return ("soliqdost:mfa:" + userId).getBytes(StandardCharsets.UTF_8);
    }
}