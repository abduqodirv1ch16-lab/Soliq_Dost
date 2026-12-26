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
 * Foydalanuvchining email manzilini tasdiqlash uchun yaratilgan
 * hodisani qabul qiladi va tasdiqlash havolasini email orqali yuboradi.
 *
 * Tasdiqlash tokeni bazaga muvaffaqiyatli saqlangandan keyin
 * NotificationSender yordamida xabar yuboriladi.
 *
 * Email orqali yuborilgan havola foydalanuvchiga o'z email
 * manziliga egalik qilishini tasdiqlash imkonini beradi.
 *
 * Yuborishdagi xatoliklar maxfiy token yoki shaxsiy ma'lumotlarni
 * oshkor qilmasdan logga yoziladi.
 */
@Component
public class EmailVerificationEmailListener {

    private static final Log log = LogFactory.getLog(EmailVerificationEmailListener.class);

    private final NotificationSender notificationSender;
    private final String publicBaseUrl;

    public EmailVerificationEmailListener(NotificationSender notificationSender, @Value("${app.public-base-url:}") String publicBaseUrl) {
        this.notificationSender = notificationSender;
        this.publicBaseUrl = publicBaseUrl.trim().replaceAll("/+$", "");

        if (this.publicBaseUrl.isBlank()) {
            throw new IllegalStateException("app.public-base-url sozlanmagan");
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onEmailVerificationRequested(EmailVerificationRequestedEvent event) {

        String link = publicBaseUrl + "/profile/email/verify/" + event.rawToken();

        String subject = "SoliqDost - Email manzilini tasdiqlash";

        String text = "Assalomu alaykum!\n\n"
                + "Email manzilingizni tasdiqlash uchun quyidagi havoladan foydalaning:\n\n"
                + link + "\n\n"
                + "Havola 30 daqiqa davomida amal qiladi.\n"
                + "Agar ushbu so'rovni siz yubormagan bo'lsangiz, xatni e'tiborsiz qoldiring.";

        SendResult result = notificationSender.sendEmail(event.email(), subject, text);

        if (!result.success()) {
            log.warn("Email tasdiqlash xabarini yuborib bo'lmadi");
        }
    }
}