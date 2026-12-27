package uz.pdp.soliqDost.exception;

import uz.pdp.soliqDost.service.auth.AuthMessages;

/**
 * Profil orqali parol almashtirilayotganda foydalanuvchi
 * joriy parolini noto'g'ri kiritgan holatni ifodalaydi.
 *
 * Ushbu exception orqali controller joriy paroldagi xatoni
 * yangi parollarning mos kelmasligi yoki boshqa validatsiya
 * xatolaridan ajrata oladi.
 *
 * Bu noto'g'ri joriy parol urinishlarini alohida hisoblash
 * va takroriy urinishlarni cheklash imkonini beradi.
 */
public class IncorrectCurrentPasswordException extends BusinessRuleException {

    public IncorrectCurrentPasswordException() {
        super(AuthMessages.text("auth.error.password.invalid"));
    }
}
