package uz.pdp.soliqDost.integration.telegram;

/** Telegram Bot API chegarasi: bitta chatga matn yuborish. Xatoda RuntimeException tashlaydi. */
public interface TelegramGateway {
    void send(Long chatId, String text);
}
