package uz.pdp.soliqDost.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * Shaxsiy ma'lumotlar bilan bog'liq sezgir amal uchun joriy parolni
 * qabul qiladi. Foydalanuvchi ID, so'rov turi va holati formadan
 * olinmaydi; ular server tomonidan aniqlanadi.
 */
@Getter
@Setter
public class PrivacyRequestForm {

    @NotBlank(message = "Joriy parolni kiriting")
    @Size(max = 72, message = "Parol juda uzun")
    private String currentPassword;
}
