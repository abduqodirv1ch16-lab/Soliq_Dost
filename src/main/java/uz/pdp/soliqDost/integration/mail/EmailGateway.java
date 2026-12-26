package uz.pdp.soliqDost.integration.mail;

/**
 * Email yuborishning tashqi tizim chegarasi. Servislar SMTP ni bilmaydi, faqat shu interfeysni biladi,
 * shuning uchun provayderni almashtirish yoki testda soxtalashtirish oson (TZ 5.1).
 * Xato bo'lsa RuntimeException tashlaydi; uni NotificationSenderImpl ushlaydi.
 */
public interface EmailGateway {
    void send(String to, String subject, String text);
}
