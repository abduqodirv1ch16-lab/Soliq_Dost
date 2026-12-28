package uz.pdp.soliqDost.repository.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import uz.pdp.soliqDost.domain.entity.auth.EmailVerificationToken;

import java.util.List;
import java.util.Optional;

/**
 * Email tasdiqlash tokenlari bilan ma'lumotlar bazasida ishlash uchun mo'ljallangan repository.

 * Tokenlarni xesh va foydalanuvchi ID si orqali qidirish, oxirgi yaratilgan tokenni aniqlash hamda
 * ishlatilmagan tokenlarni topish imkonini beradi.

 * Ushbu metodlar EmailVerificationService tomonidan tokenlarni tekshirish va bekor qilishda ishlatiladi.
 */
public interface EmailVerificationTokenRepository extends JpaRepository<EmailVerificationToken, Long> {

    Optional<EmailVerificationToken> findByTokenHashAndUserId(String tokenHash, Long userId);

    List<EmailVerificationToken> findAllByUserIdAndUsedAtIsNull(Long userId);

    Optional<EmailVerificationToken> findFirstByUserIdOrderByIdDesc(Long userId);
}