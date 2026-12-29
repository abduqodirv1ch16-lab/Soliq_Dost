package uz.pdp.soliqDost.dto.accountant;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Tadbirkorning ruxsat berish formasi.
 * Biznes egasi so'rovdan olinmaydi: uni service CurrentUser orqali aniqlaydi.
 * Buxgalter aniq username bilan tanlanadi; boshqa hisoblarning ro'yxati ochilmaydi.
 */
public class GrantAccessForm {

    @NotNull(message = "Biznesni tanlang")
    @Positive(message = "Biznes noto'g'ri tanlangan")
    private Long businessId;

    @NotBlank(message = "Buxgalterning foydalanuvchi nomini kiriting")
    @Size(max = 100, message = "Foydalanuvchi nomi 100 belgidan oshmasligi kerak")
    private String accountantUsername;

    public Long getBusinessId() { return businessId; }
    public void setBusinessId(Long businessId) { this.businessId = businessId; }

    public String getAccountantUsername() { return accountantUsername; }
    public void setAccountantUsername(String accountantUsername) { this.accountantUsername = accountantUsername; }
}
