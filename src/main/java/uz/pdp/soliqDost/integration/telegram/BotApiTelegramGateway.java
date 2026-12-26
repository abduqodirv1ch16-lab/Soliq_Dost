package uz.pdp.soliqDost.integration.telegram;

import org.springframework.core.env.Environment;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

/**
 * Telegram Bot API ga sendMessage so'rovi yuboradi (Spring RestClient, aniq timeout bilan).
 *
 * <p>Sozlama: telegram.bot.token (BotFather beradi; faqat application.properties yoki TELEGRAM_BOT_TOKEN
 * muhit o'zgaruvchisida, kodga yozilmaydi).
 *
 * <p>NEGA form-urlencoded: loyihada Jackson (JSON kutubxonasi) yo'q va pom.xml ga tegmaymiz;
 * Telegram esa sendMessage ni oddiy forma ko'rinishida ham qabul qiladi.
 *
 * <p>DIQQAT (xavfsizlik): so'rov manzilida token bor (/bot&lt;TOKEN&gt;/...). RestClient xato xabarida shu manzil
 * chiqishi mumkin, shuning uchun xato matnini hech qachon logga yoki jurnalga yozmang; NotificationSenderImpl
 * faqat xato turini (klass nomini) yozadi.
 */
@Component
public class BotApiTelegramGateway implements TelegramGateway {

    private final String token;
    private final RestClient client;

    public BotApiTelegramGateway(Environment env) {
        this.token = env.getProperty("telegram.bot.token", "");
        HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(10));
        // SSRF himoyasi: host qat'iy belgilangan, foydalanuvchi kiritgan URL ishlatilmaydi.
        this.client = RestClient.builder().baseUrl("https://api.telegram.org").requestFactory(factory).build();
    }

    @Override
    public void send(Long chatId, String text) {
        if (token.isBlank()) {
            throw new IllegalStateException("telegram.bot.token sozlanmagan");
        }
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("chat_id", String.valueOf(chatId));
        form.add("text", text);
        client.post()
                .uri("/bot{token}/sendMessage", token)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .toBodilessEntity();
    }
}
