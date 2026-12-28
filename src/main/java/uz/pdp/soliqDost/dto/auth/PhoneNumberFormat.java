package uz.pdp.soliqDost.dto.auth;

import java.util.regex.Pattern;

/**
 * Ro'yxatdan o'tish va profil formalarida telefon raqami uchun yagona format qoidasi.
 *
 * Telefon majburiy emas: email mavjud bo'lsa null yoki bo'sh qiymat yuborilishi mumkin.
 * Raqam 7-15 ta ASCII raqamdan iborat bo'ladi; xalqaro formatda boshida '+' belgisi
 * bo'lishi mumkin. Raqamlar orasidagi bitta bo'sh joy yoki defisga ruxsat beriladi.
 * Mavjud 20 belgilik DB cheklovi ham saqlanadi.
 *
 * Bu tekshiruv raqamning haqiqatan mavjudligini yoki foydalanuvchiga tegishliligini
 * tasdiqlamaydi. Eski yozuvlar va raqamlarni saqlash formati o'zgartirilmaydi.
 */
public final class PhoneNumberFormat {

    public static final String REGEXP = "[ \\t]*(?:(?:\\+[1-9]|[0-9])(?:[ -]?[0-9]){6,14})?[ \\t]*";
    public static final int MAX_LENGTH = 20;

    private static final Pattern PATTERN = Pattern.compile(REGEXP);

    private PhoneNumberFormat() {
    }

    /** Formadan tashqari chaqirilgan service metodlari uchun ham bir xil qoidani tekshiradi. */
    public static boolean isValid(String phone) {
        return phone == null || phone.length() <= MAX_LENGTH && PATTERN.matcher(phone).matches();
    }
}
