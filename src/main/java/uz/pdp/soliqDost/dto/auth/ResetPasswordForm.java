package uz.pdp.soliqDost.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ResetPasswordForm {

    @NotBlank(message = "Yangi parolni kiriting")
    @Size(min = 10, message = "Parol kamida 10 ta belgidan iborat bo'lishi kerak")
    @Size(max = 72, message = "Parol juda uzun")
    private String password;

    @NotBlank(message = "Parolni qayta kiriting")
    @Size(max = 72, message = "Parol juda uzun")
    private String confirmPassword;
}