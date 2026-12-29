package uz.pdp.soliqDost.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * Profilni yangilash uchun HTML formadan yuborilgan ma'lumotlarni qabul qiladi va ularni dastlabki validatsiyadan o'tkazadi.
 *
 * Foydalanuvchi faqat ism-familiya, email, telefon va tilni o'zgartirishi mumkin. Username, rol va hisob identifikatori
 * ushbu forma orqali o'zgartirilmaydi.
 *
 * Aloqa ma'lumotlari o'zgartirilganda joriy parol service qatlamida qo'shimcha ravishda tekshiriladi.
 */


@Getter
@Setter
public class ProfileForm {

    @NotBlank(message = "To'liq ism kiritilishi shart")
    @Size(min = 3, max = 150, message = "To'liq ism 3 dan 150 gacha belgidan iborat bo'lishi kerak")
    private String fullName;

    @Email(message = "Email noto'g'ri formatda")
    @Size(max = 255, message = "Email juda uzun")
    private String email;

    @Size(max = PhoneNumberFormat.MAX_LENGTH, message = "Telefon raqami juda uzun")
    @Pattern(regexp = PhoneNumberFormat.REGEXP, message = "Telefon raqami noto'g'ri formatda")
    private String phone;

    @NotBlank(message = "Til tanlanishi shart")
    @Pattern(regexp = "uz|uz-Cyrl|ru", message = "Tanlangan til mavjud emas")
    private String locale;

    @Size(max = 72, message = "Parol juda uzun")
    private String currentPassword;
}