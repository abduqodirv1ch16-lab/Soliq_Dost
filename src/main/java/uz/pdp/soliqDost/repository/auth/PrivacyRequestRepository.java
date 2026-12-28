package uz.pdp.soliqDost.repository.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import uz.pdp.soliqDost.domain.entity.auth.PrivacyRequest;
import uz.pdp.soliqDost.domain.entity.auth.PrivacyRequestStatus;
import uz.pdp.soliqDost.domain.entity.auth.PrivacyRequestType;

import java.util.List;
import java.util.Optional;

/**
 * Maxfiylik so'rovlarini foydalanuvchi bo'yicha o'qiydi.
 * Bir xil turdagi ochiq so'rov mavjudligini tekshirish takroriy
 * POST so'rovlarda ortiqcha yozuv yaratmaslik uchun ishlatiladi.
 */
public interface PrivacyRequestRepository extends JpaRepository<PrivacyRequest, Long> {

    Optional<PrivacyRequest> findByUserIdAndTypeAndStatus(Long userId, PrivacyRequestType type, PrivacyRequestStatus status);

    List<PrivacyRequest> findTop20ByUserIdOrderByIdDesc(Long userId);
}
