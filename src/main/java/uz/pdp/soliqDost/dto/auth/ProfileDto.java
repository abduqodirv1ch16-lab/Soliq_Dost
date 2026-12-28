package uz.pdp.soliqDost.dto.auth;

/**
 * Foydalanuvchining profil sahifasida ko'rsatiladigan ma'lumotlarni service qatlamidan controller qatlamiga uzatadi.
 *
 * Ism-familiya, aloqa ma'lumotlari, tanlangan til va hisobning xavfsizlik holati haqida ma'lumot beradi.
 *
 * Xavfsizlik sababli parol xeshi, TOTP secret va boshqa maxfiy qiymatlar ushbu DTO tarkibiga kiritilmaydi.
 */
public record ProfileDto(String username, String fullName, String email, String phone, String locale, boolean emailVerified, boolean mfaEnabled) { }