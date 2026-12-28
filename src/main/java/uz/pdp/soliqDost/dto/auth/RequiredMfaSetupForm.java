package uz.pdp.soliqDost.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * Majburiy 2FA birinchi marta sozlanayotganida parol va Authenticator kodini
 * qabul qiladi. TOTP secret, foydalanuvchi ID va rol server sessiyasidan olinadi.
 */
@Getter
@Setter
public class RequiredMfaSetupForm {

    @NotBlank(message = "Joriy parolni kiriting")
    @Size(max = 72, message = "Parol juda uzun")
    private String currentPassword;

    @NotBlank(message = "Tasdiqlash kodini kiriting")
    @Pattern(regexp = "[0-9]{6}", message = "Kod 6 ta raqamdan iborat bo'lishi kerak")
    private String code;
}
