package uz.pdp.soliqDost.dto.auth;

/**
 * Foydalanuvchining joriy email manzili va tasdiqlanganlik holatini Controller hamda View qatlamlariga uzatish uchun mo'ljallangan DTO.

 * User entity ichidagi parol va boshqa maxfiy ma'lumotlarni tashqi qatlamlarga uzatmaslikni ta'minlaydi.
 */
public record EmailVerificationStatusDto(
        String email,
        boolean verified
) {
}