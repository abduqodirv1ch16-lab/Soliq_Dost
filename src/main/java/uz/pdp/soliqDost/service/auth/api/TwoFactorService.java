package uz.pdp.soliqDost.service.auth.api;

import java.util.OptionalLong;

/**
 * Ikki bosqichli autentifikatsiya uchun maxfiy kalit yaratish, QR kod hosil qilish va TOTP kodlarini tekshirish shartnomasi.
 *
 * TOTP kodining qaysi vaqt oralig'iga tegishli ekanligini aniqlash orqali ishlatilgan koddan qayta foydalanishning oldi olinadi.
 */
public interface TwoFactorService {

    String generateSecret();

    String qrCodeDataUri(String username, String secret);

    OptionalLong findMatchingTimeStep(String secret, String code);

    default boolean verifyCode(String secret, String code) {
        return findMatchingTimeStep(secret, code).isPresent();
    }
}