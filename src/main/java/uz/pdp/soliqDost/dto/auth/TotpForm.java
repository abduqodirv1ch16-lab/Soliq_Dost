package uz.pdp.soliqDost.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

/**
 * Tizimga kirishning ikkinchi bosqichida yuborilgan Authenticator kodini qabul qiladi.
 *
 * Kod 6 ta raqamdan iborat bo'lishi kerak. String turi ishlatiladi: boshida nol
 * bo'lgan kod ham to'liq saqlanadi. @Valid noto'g'ri formatni service'ga uzatmaydi;
 * kodning haqiqiyligi, muddati va qayta ishlatilmaganligi esa service'da tekshiriladi.
 *
 * Bu formaga userId, TOTP secret yoki rol kiritilmaydi.
 */
@Getter
@Setter
public class TotpForm {

    @NotBlank(message = "Tasdiqlash kodini kiriting")
    @Pattern(regexp = "[0-9]{6}", message = "Kod 6 ta raqamdan iborat bo'lishi kerak")
    private String code;
}
