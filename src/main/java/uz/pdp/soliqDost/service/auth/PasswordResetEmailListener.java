package uz.pdp.soliqDost.service.auth;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import uz.pdp.soliqDost.dto.reminder.SendResult;
import uz.pdp.soliqDost.service.reminder.api.NotificationSender;

/**
 * Parolni tiklash so'rovi muvaffaqiyatli bajarilgandan keyin
 * foydalanuvchiga email orqali tiklash havolasini yuboradi.
 *
 * PasswordResetServiceImpl tomonidan chiqarilgan hodisani qabul qiladi.
 * Token ma'lumotlar bazasiga muvaffaqiyatli saqlangandan va tranzaksiya
 * yakunlangandan keyingina email yuborish jarayoni boshlanadi.
 *
 * Email yuborish E modulining NotificationSender interfeysi orqali
 * amalga oshiriladi. Yuborishda xatolik yuz bersa, maxfiy token va
 * foydalanuvchining email manzili logga yozilmaydi.
 */
@Component
public class PasswordResetEmailListener {

    private static final Log log = LogFactory.getLog(PasswordResetEmailListener.class);

    private final NotificationSender notificationSender;
    private final String publicBaseUrl;

    public PasswordResetEmailListener(NotificationSender notificationSender, @Value("${app.public-base-url:}") String publicBaseUrl) {
        this.notificationSender = notificationSender;
        this.publicBaseUrl = publicBaseUrl.trim().replaceAll("/+$", "");

        if (this.publicBaseUrl.isBlank()) {
            throw new IllegalStateException("app.public-base-url sozlanmagan");
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPasswordResetRequested(PasswordResetRequestedEvent event) {

        String link = publicBaseUrl + "/auth/reset/" + event.rawToken();

        String subject = "SoliqDost - Parolni tiklash";

        String text = "Assalomu alaykum!\n\n"
                + "Siz parolingizni tiklash uchun so'rov yubordingiz.\n"
                + "Yangi parol o'rnatish uchun quyidagi havoladan foydalaning:\n\n"
                + link + "\n\n"
                + "Havola 30 daqiqa davomida amal qiladi.\n"
                + "Agar ushbu so'rovni siz yubormagan bo'lsangiz, xatni e'tiborsiz qoldiring.";

        SendResult result = notificationSender.sendEmail(event.email(), subject, text);

        if (!result.success()) {
            log.warn("Parolni tiklash emailini yuborib bo'lmadi");
        }
    }
}