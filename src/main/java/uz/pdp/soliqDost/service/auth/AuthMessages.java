package uz.pdp.soliqDost.service.auth;

import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

import java.util.ResourceBundle;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import java.util.ArrayList;
import java.util.List;

/**
 * Auth modulining matnlarini UTF-8 resurslardan oladi.
 * ResourceBundle uz-Cyrl script kodini ham tanlaydi; umumiy WebMvcConfig
 * o'zgarmaydi. Til topilmasa asosiy o'zbek lotin matni ishlatiladi.
 */
@Component
public class AuthMessages {

    public static String text(String code) {
        return bundle().getString(code);
    }

    private static ResourceBundle bundle() {
        return ResourceBundle.getBundle("messages.auth", LocaleContextHolder.getLocale(),
                ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES));
    }

    /**
     * Spring MVC BindingResult xato kodlarini auth resursidan o'qiydi.
     * Qaytarilgan noto'g'ri qiymat (masalan parol) hech qachon chiqarilmaydi.
     * Bu usul umumiy MessageSource'ning uz-Cyrl script bo'yicha cheklovidan
     * mustaqil ishlaydi va eski validatsiya qoidalarini saqlaydi.
     */
    public String fieldErrors(BindingResult result, String field) {
        if (result == null) return "";
        ResourceBundle messages = bundle();
        List<String> errors = new ArrayList<>();
        for (FieldError error : result.getFieldErrors(field)) {
            String message = error.isBindingFailure() ? text("auth.error.input.invalid") : error.getDefaultMessage();
            String[] codes = error.getCodes();
            if (codes != null) {
                for (String code : codes) {
                    if (messages.containsKey(code)) {
                        message = messages.getString(code);
                        break;
                    }
                }
            }
            errors.add(message == null ? "" : message);
        }
        return String.join(" ", errors);
    }

    /** Thymeleaf auth sahifalarida script-aware matn tanlash. */
    public String message(String code) {
        return text(code);
    }
}
