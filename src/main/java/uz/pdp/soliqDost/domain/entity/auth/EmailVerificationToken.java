package uz.pdp.soliqDost.domain.entity.auth;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import uz.pdp.soliqDost.domain.entity.BaseEntity;

import java.time.OffsetDateTime;

/**
 * Foydalanuvchining email manzilini tasdiqlash uchun yaratilgan token haqidagi ma'lumotlarni saqlovchi entity.
 * Xavfsizlik maqsadida bazada tokenning asl qiymati emas, uning SHA-256 orqali hisoblangan xeshi saqlanadi.

 * Token aniq foydalanuvchi va email manziliga bog'lanadi,cheklangan muddat davomida amal qiladi hamda faqat
 * bir marta ishlatilishi mumkin.
 */
@Entity
@Table(name = "email_verification_tokens")
@Getter
@Setter
@NoArgsConstructor
public class EmailVerificationToken extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false, length = 255)
    private String email;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(name = "expires_at", nullable = false)
    private OffsetDateTime expiresAt;

    @Column(name = "used_at")
    private OffsetDateTime usedAt;

    /**
     * Token ishlatilmagan va amal qilish muddati
     * tugamagan bo'lsa, true qaytaradi.
     */

    public boolean isValidAt(OffsetDateTime now) {
        return usedAt == null && expiresAt.isAfter(now);
    }
}