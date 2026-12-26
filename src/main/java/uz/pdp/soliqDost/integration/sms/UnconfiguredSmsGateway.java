package uz.pdp.soliqDost.integration.sms;

import org.springframework.stereotype.Component;

/**
 * Provayder tanlanmaguncha turadigan o'rin. U "yuborildi" deb yolg'on aytmaydi, balki xato tashlaydi,
 * shunda NotificationSenderImpl buni FAILED natija sifatida qaytaradi.
 * Haqiqiy SmsGateway qo'shilganda bu klassni o'chiring (ikkita bean bo'lsa ilova ishga tushmaydi).
 */
@Component
public class UnconfiguredSmsGateway implements SmsGateway {

    @Override
    public void send(String phone, String text) {
        throw new IllegalStateException("SMS provayder hali sozlanmagan");
    }
}
