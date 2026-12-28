package uz.pdp.soliqDost.domain.entity.auth;

/**
 * So'rovning bajarilish holati. PENDING — ko'rib chiqish kutilmoqda.
 * COMPLETED va REJECTED holatlarini vakolatli operator boshqaradi;
 * foydalanuvchi o'z so'rovi holatini mustaqil o'zgartira olmaydi.
 */
public enum PrivacyRequestStatus {
    PENDING,
    COMPLETED,
    REJECTED
}
