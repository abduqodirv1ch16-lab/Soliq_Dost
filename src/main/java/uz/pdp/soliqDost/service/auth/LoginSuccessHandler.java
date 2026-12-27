package uz.pdp.soliqDost.service.auth;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.i18n.SessionLocaleResolver;
import java.util.Locale;

import java.io.IOException;
import java.io.Serializable;
import java.time.Instant;

/**
 * Foydalanuvchining login va paroli muvaffaqiyatli tekshirilgandan keyingi autentifikatsiya oqimini boshqaradi.
 *
 * 2FA yoqilmagan oddiy foydalanuvchilar standart autentifikatsiya jarayoni orqali tizimga kiradi.
 *
 * 2FA yoqilgan hisoblar uchun to'liq autentifikatsiya vaqtincha bekor qilinadi va foydalanuvchi TOTP kodini
 * kiritish sahifasiga yo'naltiriladi.
 *
 * TOTP tekshiruvi tugamaguncha himoyalangan sahifalarga kirish huquqi berilmaydi. Vaqtinchalik login jarayoni
 * 5 daqiqa davomida amal qiladi.
 */

@Component
public class LoginSuccessHandler
        implements AuthenticationSuccessHandler {

    public static final String PENDING_2FA = "pending2faAuthentication";
    public static final String REQUIRED_MFA_SECRET = "requiredMfaSetupSecret";
    public static final String ATTEMPTS = "pending2faAttempts";
    private final HttpSessionSecurityContextRepository contextRepository = new HttpSessionSecurityContextRepository();
    private final SavedRequestAwareAuthenticationSuccessHandler defaultHandler = new SavedRequestAwareAuthenticationSuccessHandler();
    private final AuthSessionAudit authSessionAudit;

    public LoginSuccessHandler(AuthSessionAudit authSessionAudit) {
        this.authSessionAudit = authSessionAudit;
        defaultHandler.setDefaultTargetUrl("/");
        defaultHandler.setAlwaysUseDefaultTargetUrl(false);
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication
    ) throws IOException, ServletException {

        AuthUser user = (AuthUser) authentication.getPrincipal();

        HttpSession session = request.getSession();
        session.removeAttribute(PENDING_2FA);
        session.removeAttribute(ATTEMPTS);
        session.removeAttribute(REQUIRED_MFA_SECRET);

        if (user.isMfaRequired() && !user.isMfaEnabled()) {
            // Imtiyozli hisob parolni tasdiqladi, ammo to'liq ruxsat hali berilmaydi.
            session.setAttribute(PENDING_2FA, new PendingLogin(user, Instant.now().plusSeconds(300)));
            clearAuthentication(request, response);
            response.sendRedirect(request.getContextPath() + "/auth/2fa/setup");
            return;
        }

        if (!user.isMfaEnabled()) {
            request.getSession().setAttribute(SessionLocaleResolver.LOCALE_SESSION_ATTRIBUTE_NAME, Locale.forLanguageTag(user.getLocale()));
            authSessionAudit.login(user.getId(), request.getRemoteAddr());
            defaultHandler.onAuthenticationSuccess(request, response, authentication);
            return;
        }

        session.setAttribute(PENDING_2FA, new PendingLogin(user, Instant.now().plusSeconds(300)));
        clearAuthentication(request, response);
        response.sendRedirect(request.getContextPath() + "/auth/2fa");
    }

    private void clearAuthentication(HttpServletRequest request, HttpServletResponse response) {
        SecurityContextHolder.clearContext();
        contextRepository.saveContext(SecurityContextHolder.createEmptyContext(), request, response);
    }

    /**
     * Parol muvaffaqiyatli tekshirilgan, ammo TOTP
     * tekshiruvi hali tugamagan login holatini ifodalaydi.
     */

    public record PendingLogin(AuthUser user, Instant expiresAt) implements Serializable {
        @Override
        public String toString() {
            return "PendingLogin";
        }
    }
}