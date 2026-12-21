package uz.pdp.soliqDost.service.reminder.api;

import uz.pdp.soliqDost.dto.reminder.SendResult;

/**
 * Xabar yuborish shartnomasi. B (parolni tiklash) va E ning o'zi shu interfeys orqali xabar yuboradi.
 * Metodlar hech qachon exception tashlamaydi: natija SendResult da (muvaffaqiyat yoki xato turi).
 * Chaqiruvchi SendResult.success() ni tekshirishi shart, aks holda xato e'tiborsiz qoladi.
 */
public interface NotificationSender {

    SendResult sendEmail(String to, String subject, String text);

    SendResult sendSms(String phone, String text);

    SendResult sendTelegram(Long chatId, String text);
}
