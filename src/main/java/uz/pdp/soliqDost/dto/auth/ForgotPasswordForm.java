package uz.pdp.soliqDost.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ForgotPasswordForm {

    @NotBlank(message = "Email kiritilishi shart")
    @Email(message = "Email noto'g'ri formatda")
    @Size(max = 255, message = "Email juda uzun")
    private String email;
}