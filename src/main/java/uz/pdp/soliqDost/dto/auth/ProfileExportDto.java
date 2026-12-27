package uz.pdp.soliqDost.dto.auth;

/**
 * Yuklab olinadigan profil ma'lumotlarining aniq ruxsat etilgan maydonlari.
 * User entity'ni to'liq serializatsiya qilish taqiqlanadi: parol xeshi,
 * TOTP secret, tiklash tokenlari va boshqa foydalanuvchilarning ma'lumotlari
 * ushbu DTO tarkibiga kiritilmaydi. Vaqtlar ISO-8601 matni sifatida uzatiladi.
 */
public record ProfileExportDto(Long id, String username, String fullName, String email, String phone, String locale,
                               String role, boolean emailVerified, boolean mfaEnabled, String createdAt, String updatedAt) { }
