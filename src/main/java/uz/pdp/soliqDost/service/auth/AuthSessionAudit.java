package uz.pdp.soliqDost.service.auth;

import lombok.RequiredArgsConstructor;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DataAccessException;
import org.springframework.security.authentication.event.LogoutSuccessEvent;
import org.springframework.stereotype.Component;
import uz.pdp.soliqDost.common.AuthenticatedUser;
import uz.pdp.soliqDost.security.AuditLogService;

/**
 * To'liq autentifikatsiya va odatiy logout hodisalarini auditga yozadi.
 * TOTP kutilayotgan login hali muvaffaqiyatli kirish hisoblanmaydi.
 * Audit yozuviga faqat hisob identifikatori, amal va mavjud IP uzatiladi.
 * Logout hodisasida joriy IP berilmasa, login IP'sini noto'g'ri qayta ishlatmaymiz.
 */
@Component
@RequiredArgsConstructor
public class AuthSessionAudit {

    private static final Log log = LogFactory.getLog(AuthSessionAudit.class);
    private final AuditLogService auditLogService;

    public void login(Long userId, String ip) {
        record(userId, "LOGIN", ip);
    }

    @EventListener
    public void onLogout(LogoutSuccessEvent event) {
        if (event.getAuthentication().getPrincipal() instanceof AuthenticatedUser user) {
            record(user.getId(), "LOGOUT", null);
        }
    }

    /**
     * Audit ombori vaqtincha ishlamasa, foydalanuvchi sessiyasini yopishga
     * to'sqinlik qilmaydi. Xato monitoringga maxfiy qiymatlarsiz uzatiladi.
     */
    private void record(Long userId, String action, String ip) {
        try {
            auditLogService.log(userId, action, "User", userId.toString(), ip);
        } catch (DataAccessException e) {
            log.error("Auth audit yozilmadi: " + action);
        }
    }
}
