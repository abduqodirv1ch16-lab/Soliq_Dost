package uz.pdp.soliqDost.integration.mail;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.core.env.Environment;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.stereotype.Component;

import java.util.Properties;

/**
 * SMTP orqali email yuboradi.
 *
 * <p>Sozlamalar (application.properties yoki muhit o'zgaruvchisi; parol gitga tushmaydi):
 * <pre>
 * mail.enabled=true            # false bo'lsa xat yuborilmaydi, faqat konsolga yoziladi (lokal ishlash uchun)
 * mail.host=smtp.gmail.com
 * mail.port=587
 * mail.username=...            # muhit o'zgaruvchisi MAIL_USERNAME ham ishlaydi
 * mail.password=...            # Gmail uchun "App Password"
 * mail.from=...                # jo'natuvchi manzil
 * </pre>
 *
 * <p>NEGA JavaMailSender shu yerda yaratiladi, alohida @Configuration da emas: RootConfig @Configuration
 * klasslarni skanerlamaydi, alohida config esa Lead'ning @Import ini talab qilardi. Bu yerda yaratilsa,
 * modul qo'shimcha sozlamasiz ishga tushadi.
 */
@Component
public class MailEmailGateway implements EmailGateway {

    private static final Log log = LogFactory.getLog(MailEmailGateway.class);

    private final Environment env;
    private final JavaMailSenderImpl sender;

    public MailEmailGateway(Environment env) {
        this.env = env;
        this.sender = new JavaMailSenderImpl();
        sender.setHost(env.getProperty("mail.host", "localhost"));
        sender.setPort(env.getProperty("mail.port", Integer.class, 587));
        sender.setUsername(env.getProperty("mail.username"));
        sender.setPassword(env.getProperty("mail.password"));
        sender.setDefaultEncoding("UTF-8");
        Properties p = sender.getJavaMailProperties();
        p.put("mail.smtp.auth", "true");
        p.put("mail.smtp.starttls.enable", "true");
        // DIQQAT: timeout'siz SMTP serveri javob bermasa job abadiy osilib qoladi (TZ: provayder xatosi ilovani to'xtatmasin).
        p.put("mail.smtp.connectiontimeout", "5000");
        p.put("mail.smtp.timeout", "5000");
        p.put("mail.smtp.writetimeout", "5000");
    }

    @Override
    public void send(String to, String subject, String text) {
        if (!env.getProperty("mail.enabled", Boolean.class, false)) {
            // Stub rejimi: B (parolni tiklash) lokalda havolani konsoldan ko'ra oladi. Productionda mail.enabled=true bo'lsin.
            log.info("[EMAIL STUB] to=" + to + " subject=" + subject + " text=" + text);
            return;
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(env.getRequiredProperty("mail.from"));
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);
        sender.send(message);
    }
}
