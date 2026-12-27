package uz.pdp.soliqDost.controller.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import uz.pdp.soliqDost.dto.auth.RequiredMfaSetupForm;
import uz.pdp.soliqDost.exception.BusinessRuleException;
import uz.pdp.soliqDost.service.auth.AuthUser;
import uz.pdp.soliqDost.service.auth.AuthUserDetailsService;
import uz.pdp.soliqDost.service.auth.LoginSuccessHandler;
import uz.pdp.soliqDost.service.auth.api.TwoFactorService;
import uz.pdp.soliqDost.service.auth.api.TwoFactorSettingsService;

import java.time.Instant;
import java.util.Objects;

/**
 * ADMIN yoki ACCOUNTANT hisobida 2FA hali yoqilmagan bo'lsa, login jarayonining
 * cheklangan sessiyasidan foydalanib dastlabki TOTP sozlamasini bajaradi.
 *
 * Bu sahifa to'liq autentifikatsiyani yaratmaydi va faqat joriy parol
 * tasdiqlangan, muddati o'tmagan PendingLogin bilan ochiladi. Secret serverda
 * yaratiladi; POST'dan userId yoki secret olinmaydi. Sozlama saqlangach
 * sessiya tugaydi; foydalanuvchi yangi TOTP kodi bilan to'liq login qiladi.
 */
@Controller
@RequestMapping("/auth/2fa/setup")
@RequiredArgsConstructor
public class RequiredMfaSetupController {

    private static final String SETUP_SECRET = LoginSuccessHandler.REQUIRED_MFA_SECRET;
    private static final int MAX_ATTEMPTS = 5;
    private static final String REDIRECT = "redirect:/auth/2fa/setup";

    private final TwoFactorService twoFactorService;
    private final TwoFactorSettingsService settingsService;
    private final AuthUserDetailsService userDetailsService;

    @GetMapping
    public String page(HttpServletRequest request, HttpServletResponse response, Model model) {
        protect(response);
        HttpSession session = request.getSession(false);
        LoginSuccessHandler.PendingLogin pending = pending(session);
        if (pending == null) {
            return "redirect:/auth/login";
        }

        synchronized (pending) {
            if (pending(session) != pending) {
                return "redirect:/auth/login";
            }
            if (!stillEligible(pending)) {
                session.invalidate();
                return "redirect:/auth/login";
            }

            String secret = (String) session.getAttribute(SETUP_SECRET);
            if (secret == null) {
                secret = twoFactorService.generateSecret();
                session.setAttribute(SETUP_SECRET, secret);
            }

            model.addAttribute("secret", secret);
            model.addAttribute("qrCode", twoFactorService.qrCodeDataUri(pending.user().getUsername(), secret));
            model.addAttribute("setupForm", new RequiredMfaSetupForm());
            return "auth/required-mfa-setup";
        }
    }

    @PostMapping
    public String setup(@Valid @ModelAttribute("setupForm") RequiredMfaSetupForm form, BindingResult result,
                        HttpServletRequest request, HttpServletResponse response, RedirectAttributes redirectAttributes) {
        protect(response);
        HttpSession session = request.getSession(false);
        LoginSuccessHandler.PendingLogin pending = pending(session);
        if (pending == null) {
            return "redirect:/auth/login";
        }

        synchronized (pending) {
            if (pending(session) != pending) {
                return "redirect:/auth/login";
            }
            if (!stillEligible(pending)) {
                session.invalidate();
                return "redirect:/auth/login";
            }

            String secret = (String) session.getAttribute(SETUP_SECRET);
            if (secret == null || result.hasErrors()) {
                redirectAttributes.addFlashAttribute("errorCode", "auth.mfa.setup.invalid");
                return REDIRECT;
            }

            try {
                settingsService.enable(pending.user().getId(), secret, form.getCode(), form.getCurrentPassword());
            } catch (BusinessRuleException e) {
                Integer previous = (Integer) session.getAttribute(LoginSuccessHandler.ATTEMPTS);
                int attempts = previous == null ? 1 : previous + 1;
                if (attempts >= MAX_ATTEMPTS) {
                    session.invalidate();
                    return "redirect:/auth/login?error";
                }
                session.setAttribute(LoginSuccessHandler.ATTEMPTS, attempts);
                redirectAttributes.addFlashAttribute("errorCode", "auth.mfa.setup.invalid");
                return REDIRECT;
            }

            // Yoqish vaqtida ishlatilgan TOTP qayta ishlatilmaydi.
            session.invalidate();
            redirectAttributes.addFlashAttribute("successMessageCode", "auth.mfa.setup.success");
            return "redirect:/auth/login";
        }
    }

    private LoginSuccessHandler.PendingLogin pending(HttpSession session) {
        if (session == null) return null;

        try {
            Object value = session.getAttribute(LoginSuccessHandler.PENDING_2FA);
            if (!(value instanceof LoginSuccessHandler.PendingLogin pending)) return null;
            if (!pending.expiresAt().isAfter(Instant.now())) {
                session.invalidate();
                return null;
            }
            return pending.user().isMfaRequired() && !pending.user().isMfaEnabled() ? pending : null;
        } catch (IllegalStateException e) {
            return null;
        }
    }

    private boolean stillEligible(LoginSuccessHandler.PendingLogin pending) {
        try {
            AuthUser fresh = (AuthUser) userDetailsService.loadUserByUsername(pending.user().getUsername());
            return fresh.isEnabled() && fresh.isAccountNonLocked() && fresh.isMfaRequired() && !fresh.isMfaEnabled()
                    && Objects.equals(fresh.getId(), pending.user().getId())
                    && Objects.equals(fresh.getPassword(), pending.user().getPassword());
        } catch (UsernameNotFoundException e) {
            return false;
        }
    }

    private void protect(HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        response.setHeader("Referrer-Policy", "no-referrer");
    }
}
