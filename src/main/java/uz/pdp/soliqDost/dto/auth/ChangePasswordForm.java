package uz.pdp.soliqDost.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * Foydalanuvchi profil orqali parolini almashtirishda
 * HTML formadan yuborgan ma'lumotlarni qabul qiluvchi DTO.
 *
 * Joriy parol foydalanuvchining hisob egasi ekanligini
 * qo'shimcha ravishda tasdiqlash uchun ishlatiladi.
 *
 * Yangi parol va uning takroriy qiymati dastlabki validatsiyadan
 * o'tkaziladi. Parollarning mosligi, joriy parolning to'g'riligi
 * va BCrypt talablariga muvofiqligi service qatlamida tekshiriladi.
 *
 * Ushbu DTO ma'lumotlar bazasiga saqlanmaydi.
 */
@Getter
@Setter
public class ChangePasswordForm {

    @NotBlank(message = "Joriy parolni kiriting")
    @Size(max = 72, message = "Parol juda uzun")
    private String currentPassword;

    @NotBlank(message = "Yangi parolni kiriting")
    @Size(min = 10, message = "Parol kamida 10 ta belgidan iborat bo'lishi kerak")
    @Size(max = 72, message = "Parol juda uzun")
    private String newPassword;

    @NotBlank(message = "Yangi parolni qayta kiriting")
    @Size(max = 72, message = "Parol juda uzun")
    private String confirmPassword;
}
