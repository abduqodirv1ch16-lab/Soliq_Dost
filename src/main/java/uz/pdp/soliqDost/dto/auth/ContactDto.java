package uz.pdp.soliqDost.dto.auth;

public record ContactDto(
        Long userId,
        String email,
        String phone,
        String telegramChatId,
        String locale
) {}
