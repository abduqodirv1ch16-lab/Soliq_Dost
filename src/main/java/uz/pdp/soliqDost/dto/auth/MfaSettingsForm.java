package uz.pdp.soliqDost.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * Profil orqali 2FA'ni yoqish yoki o'chirish formasining ma'lumotlari.
 *
 * TotpForm'dan 6 raqamli kod validatsiyasini meros oladi va joriy parolni
 * majburiy qiladi. BCrypt'ning 72 bayt cheklovi hamda parolning to'g'riligi
 * avvalgidek service qatlamida tekshiriladi.
 *
 * HTML'dagi 'password' maydoni saqlanadi; parol va kod redirect yoki
 * model orqali foydalanuvchiga qayta chiqarilmasligi kerak.
 */
@Getter
@Setter
public class MfaSettingsForm extends TotpForm {

    @NotBlank(message = "Joriy parolni kiriting")
    @Size(max = 72, message = "Parol juda uzun")
    private String password;
}
