package uz.pdp.soliqDost.service.auth.api;

/**
 * Foydalanuvchining ikki bosqichli autentifikatsiya sozlamalarini boshqarish uchun service shartnomasi.
 *
 * TOTP orqali 2FA funksiyasini yoqish, o'chirish, uning joriy holatini aniqlash va login jarayonida foydalanuvchi kiritgan kodni tekshirish imkonini beradi.
 *
 * Majburiy 2FA talab qilinadigan rollarni aniqlaydi.
 * Implementation qatlamida secretni shifrlash va ishlatilgan kodlarni qayta qabul qilmaslik kabi xavfsizlik qoidalari bajariladi.
 */

public interface TwoFactorSettingsService {

    void enable(Long userId, String secret, String code, String currentPassword);

    void disable(Long userId, String currentPassword, String code);

    boolean isEnabled(Long userId);

    boolean isRequired(Long userId);

    boolean verifyLoginCode(Long userId, String code, String expectedPasswordHash);
}