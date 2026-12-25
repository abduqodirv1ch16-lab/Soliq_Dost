package uz.pdp.soliqDost.service.auth;

/**
 * Foydalanuvchi uchun email tasdiqlash tokeni yaratilganligini bildiruvchi Spring hodisasi.
 * EmailVerificationServiceImpl tomonidan chiqariladi va EmailVerificationEmailListener orqali qabul qilinadi.

 * Email yuborish uchun foydalanuvchining manzili hamda tokenning asl qiymatini vaqtincha uzatadi.

 * Maxfiy token logga chiqib ketmasligi uchun toString metodi alohida yozilgan.
 */
public record EmailVerificationRequestedEvent(String email, String rawToken) {
    @Override
    public String toString() {
        return "EmailVerificationRequestedEvent";
    }
}