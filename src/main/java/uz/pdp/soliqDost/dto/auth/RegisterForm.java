package uz.pdp.soliqDost.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RegisterForm {

    @NotBlank(message = "Username kiritilishi shart")
    @Size(min = 3, max = 100, message = "Username 3 dan 100 gacha belgidan iborat bo'lishi kerak")
    private String username;

    @NotBlank(message = "To'liq ism kiritilishi shart")
    @Size(min = 3, max = 150, message = "To'liq ism 3 dan 150 gacha belgidan iborat bo'lishi kerak")
    private String fullName;

    @Email(message = "Email noto'g'ri formatda")
    @Size(max = 255, message = "Email 255 belgidan oshmasligi kerak")
    private String email;

    @Size(max = 20, message = "Telefon raqami 20 belgidan oshmasligi kerak")
    private String phone;

    @NotBlank(message = "Parol kiritilishi shart")
    @Size(min = 10, max = 72, message = "Parol kamida 10 va ko'pi bilan 72 belgidan iborat bo'lishi kerak")
    private String password;
}