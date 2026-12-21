package uz.pdp.soliqDost.reminder;

import org.junit.jupiter.api.Test;
import uz.pdp.soliqDost.service.reminder.NotificationSenderImpl;

import static org.junit.jupiter.api.Assertions.*;

/** Asosiy xususiyat: provayder xato bersa, exception tashqariga chiqmaydi va xato turi qaytariladi. */
class NotificationSenderImplTest {

    @Test
    void emailSuccessReturnsOk() {
        var sender = new NotificationSenderImpl((to, s, t) -> {}, (p, t) -> {}, (c, t) -> {});
        assertTrue(sender.sendEmail("a@b.uz", "Mavzu", "Matn").success());
    }

    @Test
    void providerErrorIsNotThrown() {
        var sender = new NotificationSenderImpl(
                (to, s, t) -> { throw new IllegalStateException("down"); },
                (p, t) -> { throw new IllegalStateException("not configured"); },
                (c, t) -> { throw new IllegalStateException("down"); });

        var email = sender.sendEmail("a@b.uz", "Mavzu", "Matn");
        assertFalse(email.success());
        assertEquals("IllegalStateException", email.error());
        assertFalse(sender.sendSms("+998900000000", "x").success());
        assertFalse(sender.sendTelegram(1L, "x").success());
    }
}
