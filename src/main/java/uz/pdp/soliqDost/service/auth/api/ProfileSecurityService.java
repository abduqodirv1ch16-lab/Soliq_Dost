package uz.pdp.soliqDost.service.auth.api;

import uz.pdp.soliqDost.dto.auth.ChangePasswordForm;

/**
 * Foydalanuvchi hisobining xavfsizlik sozlamalarini boshqarish
 * uchun service qatlamining shartnomasi.
 *
 * Profil orqali parolni almashtirish imkoniyatini taqdim etadi.
 * Joriy parolni tekshirish, yangi parolni xeshlash,
 * eski tiklash tokenlarini bekor qilish va audit jurnaliga
 * yozish kabi biznes qoidalari ushbu interfeysning
 * implementation classida amalga oshiriladi.
 *
 * Controller biznes qoidalarini bilmasdan ushbu interfeys
 * orqali service qatlamiga murojaat qiladi.
 */
public interface ProfileSecurityService {

    void changePassword(Long userId, ChangePasswordForm form, String ip);
}
