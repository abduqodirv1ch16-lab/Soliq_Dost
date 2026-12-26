package uz.pdp.soliqDost.service.reminder;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.stereotype.Service;
import uz.pdp.soliqDost.dto.reminder.SendResult;
import uz.pdp.soliqDost.integration.mail.EmailGateway;
import uz.pdp.soliqDost.integration.sms.SmsGateway;
import uz.pdp.soliqDost.integration.telegram.TelegramGateway;
import uz.pdp.soliqDost.service.reminder.api.NotificationSender;

/**
 * Email, SMS va Telegram uchun yagona kirish nuqtasi. Boshqa modullar (masalan, B parolni tiklash uchun)
 * faqat NotificationSender interfeysini chaqiradi.
 *
 * <p>Asosiy qoida: tashqi provayder xatosi bu yerdan tashqariga chiqmaydi. Har bir kanal safely() ichida
 * ishlaydi: xato bo'lsa SendResult.failed qaytadi va ilovaning qolgan qismi ishlashda davom etadi.
 */
@Service
public class NotificationSenderImpl implements NotificationSender {

    private static final Log log = LogFactory.getLog(NotificationSenderImpl.class);

    private final EmailGateway email;
    private final SmsGateway sms;
    private final TelegramGateway telegram;

    public NotificationSenderImpl(EmailGateway email, SmsGateway sms, TelegramGateway telegram) {
        this.email = email;
        this.sms = sms;
        this.telegram = telegram;
    }

    @Override
    public SendResult sendEmail(String to, String subject, String text) {
        return safely("email", () -> email.send(to, subject, text));
    }

    @Override
    public SendResult sendSms(String phone, String text) {
        return safely("sms", () -> sms.send(phone, text));
    }

    @Override
    public SendResult sendTelegram(Long chatId, String text) {
        return safely("telegram", () -> telegram.send(chatId, text));
    }

    private SendResult safely(String channel, Runnable action) {
        try {
            action.run();
            return SendResult.ok();
        } catch (RuntimeException e) {
            // DIQQAT: e.getMessage() ni yozmang. Telegram xatosida bot tokeni, email xatosida manzil bo'lishi mumkin.
            String type = e.getClass().getSimpleName();
            log.warn(channel + " yuborilmadi: " + type);
            return SendResult.failed(type);
        }
    }
}
