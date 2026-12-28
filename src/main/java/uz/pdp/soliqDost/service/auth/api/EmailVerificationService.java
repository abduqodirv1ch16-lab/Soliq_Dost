package uz.pdp.soliqDost.service.auth.api;

import uz.pdp.soliqDost.dto.auth.EmailVerificationStatusDto;

/**
 * Foydalanuvchining email manzilini tasdiqlash operatsiyalari uchun service shartnomasi.
 * Email holatini olish, tasdiqlash havolasini so'rash va yuborilgan token orqali emailni tasdiqlash imkoniyatlarini taqdim etadi.

 * Controller ushbu interfeys orqali ishlaydi va service implementation ichidagi biznes mantiqqa
 * bevosita bog'lanmaydi.
 */
public interface EmailVerificationService {

    /**
     * Foydalanuvchining joriy email manzili va tasdiqlanganlik holatini qaytaradi.
     */
    EmailVerificationStatusDto getStatus(Long userId);

    /**
     * Yangi tasdiqlash tokenini yaratadi va email yuborish jarayonini boshlaydi.
     */
    void requestVerification(Long userId);

    /**
     * Tokenni tekshiradi va muvaffaqiyatli bo'lsa, foydalanuvchining email manzilini tasdiqlaydi.
     */
    void verifyEmail(Long userId, String rawToken, String ip
    );
}