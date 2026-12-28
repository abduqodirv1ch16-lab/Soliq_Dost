package uz.pdp.soliqDost.domain.entity.auth;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import uz.pdp.soliqDost.domain.entity.BaseEntity;

/**
 * Hisobni o'chirish yoki shaxsiy ma'lumotlarni to'liq eksport qilish
 * haqidagi murojaatni saqlaydi. So'rov hisobni darhol o'chirmaydi:
 * moliyaviy yozuvlar va boshqa modullar bilan bog'lanishlar vakolatli
 * operator tomonidan ko'rib chiqilishi kerak.
 *
 * So'rovda parol, token yoki eksport qilinadigan ma'lumotlarning nusxasi
 * saqlanmaydi. Egasi, turi, holati va BaseEntity vaqt maydonlari yetarli.
 */
@Entity
@Table(name = "auth_privacy_requests")
@Getter
@NoArgsConstructor(access = lombok.AccessLevel.PROTECTED)
public class PrivacyRequest extends BaseEntity {

    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "request_type", nullable = false, updatable = false, length = 30)
    private PrivacyRequestType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PrivacyRequestStatus status = PrivacyRequestStatus.PENDING;

    public PrivacyRequest(Long userId, PrivacyRequestType type) {
        this.userId = java.util.Objects.requireNonNull(userId);
        this.type = java.util.Objects.requireNonNull(type);
    }
}
