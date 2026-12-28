package uz.pdp.soliqDost.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import uz.pdp.soliqDost.dto.auth.ValidationOrder.Format;
import uz.pdp.soliqDost.dto.auth.ValidationOrder.Required;

@Getter
@Setter
public class RegisterForm {

    @NotBlank(groups = Required.class, message = "Username kiritilishi shart")
    @Size(min = 3, max = 100, groups = Format.class,
            message = "Username 3 dan 100 gacha belgidan iborat bo'lishi kerak")
    private String username;

    @NotBlank(groups = Required.class, message = "To'liq ism kiritilishi shart")
    @Size(min = 3, max = 150, groups = Format.class,
            message = "To'liq ism 3 dan 150 gacha belgidan iborat bo'lishi kerak")
    private String fullName;

    @Email(groups = Format.class, message = "Email noto'g'ri formatda")
    @Size(max = 255, groups = Format.class, message = "Email 255 belgidan oshmasligi kerak")
    private String email;

    @Size(max = PhoneNumberFormat.MAX_LENGTH, groups = Format.class, message = "Telefon raqami 20 belgidan oshmasligi kerak")
    @Pattern(regexp = PhoneNumberFormat.REGEXP, groups = Format.class, message = "Telefon raqami noto'g'ri formatda")
    private String phone;

    @NotBlank(groups = Required.class, message = "Parol kiritilishi shart")
    @Size(min = 10, max = 72, groups = Format.class,
            message = "Parol kamida 10 va ko'pi bilan 72 belgidan iborat bo'lishi kerak")
    private String password;
}