package uz.pdp.soliqDost.controller.auth;

import uz.pdp.soliqDost.service.auth.AuthMessages;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import uz.pdp.soliqDost.dto.auth.MfaSettingsForm;
import uz.pdp.soliqDost.exception.BusinessRuleException;
import uz.pdp.soliqDost.security.CurrentUser;
import uz.pdp.soliqDost.service.auth.api.TwoFactorService;
import uz.pdp.soliqDost.service.auth.api.TwoFactorSettingsService;

import java.io.Serializable;
import java.time.Instant;

/**
 * Foydalanuvchining ikki bosqichli autentifikatsiya sozlamalari bilan bog'liq HTTP so'rovlarni boshqaradi.
 * <p>
 * Joriy 2FA holatini ko'rsatadi, Authenticator ilovasi uchun QR kod tayyorlaydi hamda 2FA funksiyasini
 * yoqish va o'chirish so'rovlarini qabul qiladi.
 * <p>
 * Tasdiqlanmagan secret vaqtincha foydalanuvchi sessiyasida cheklangan muddat davomida saqlanadi.
 * Biznes qoidalarini tekshirish service qatlamiga topshiriladi.
 */

@Controller
@RequestMapping("/profile/security/2fa")
@RequiredArgsConstructor
public class TwoFactorController {

    private static final String PENDING_SECRET = "pendingMfaSecret";

    private static final String SETTINGS_ATTEMPTS = "mfaSettingsAttempts";

    private static final String PAGE = "redirect:/profile/security/2fa";

    private static final int MAX_ATTEMPTS = 5;

    private final TwoFactorService twoFactorService;

    private final TwoFactorSettingsService settingsService;

    private final CurrentUser currentUser;

    @GetMapping
    public String page(Authentication authentication, HttpSession session, Model model, HttpServletResponse response) {

        response.setHeader("Cache-Control", "no-store");
        response.setHeader("Referrer-Policy", "no-referrer");

        Long userId = currentUser.requireId();

        boolean enabled = settingsService.isEnabled(userId);

        model.addAttribute("mfaForm", new MfaSettingsForm());
        model.addAttribute("enabled", enabled);
        model.addAttribute("required", settingsService.isRequired(userId));

        if (!enabled) {
            PendingSetup setup = getSetup(session, userId);
            if (setup == null) {

                setup = new PendingSetup(userId, twoFactorService.generateSecret(), Instant.now().plusSeconds(300));
                session.setAttribute(PENDING_SECRET, setup);
            }

            model.addAttribute("secret", setup.secret());
            model.addAttribute("qrCode", twoFactorService.qrCodeDataUri(
                    authentication.getName(), setup.secret()));
        } else {
            session.removeAttribute(PENDING_SECRET);
        }

        return "auth/two-factor";
    }

    @PostMapping("/enable")
    public String enable(@Valid @ModelAttribute("mfaForm") MfaSettingsForm form, BindingResult result, HttpSession session, RedirectAttributes redirectAttributes) {

        Long userId = currentUser.requireId();
        PendingSetup setup = getSetup(session, userId);

        if (setup == null) {
            redirectAttributes.addFlashAttribute("errorMessage", AuthMessages.text("auth.error.mfa.expired"));

            return PAGE;
        }

        // Noto'g'ri formatdagi forma service'ga uzatilmaydi, ammo urinish hisoblanadi.
        if (result.hasErrors()) {
            return handleFailure(session, redirectAttributes, AuthMessages.text("auth.mfa.setup.invalid"));
        }

        try {

            settingsService.enable(userId, setup.secret(), form.getCode(), form.getPassword());

            session.removeAttribute(PENDING_SECRET);
            session.removeAttribute(SETTINGS_ATTEMPTS);

            redirectAttributes.addFlashAttribute("successMessage", AuthMessages.text("auth.success.mfa.enabled"));

        } catch (BusinessRuleException e) {

            return handleFailure(session, redirectAttributes, e.getMessage());
        }

        return PAGE;
    }

    @PostMapping("/disable")
    public String disable(@Valid @ModelAttribute("mfaForm") MfaSettingsForm form, BindingResult result, HttpSession session, RedirectAttributes redirectAttributes) {

        if (result.hasErrors()) {
            return handleFailure(session, redirectAttributes, AuthMessages.text("auth.mfa.setup.invalid"));
        }

        try {
            settingsService.disable(currentUser.requireId(), form.getPassword(), form.getCode());

            session.removeAttribute(SETTINGS_ATTEMPTS);

            redirectAttributes.addFlashAttribute("successMessage", AuthMessages.text("auth.success.mfa.disabled"));

        } catch (BusinessRuleException e) {

            return handleFailure(session, redirectAttributes, e.getMessage());
        }

        return PAGE;
    }

    private String handleFailure(HttpSession session, RedirectAttributes redirectAttributes, String message) {

        Integer attempts = (Integer) session.getAttribute(SETTINGS_ATTEMPTS);

        attempts = attempts == null ? 1 : attempts + 1;

        if (attempts >= MAX_ATTEMPTS) {
            session.invalidate();
            SecurityContextHolder.clearContext();
            return "redirect:/auth/login?error";
        }
        session.setAttribute(SETTINGS_ATTEMPTS, attempts);

        redirectAttributes.addFlashAttribute("errorMessage", message);

        return PAGE;
    }

    private PendingSetup getSetup(HttpSession session, Long userId) {

        Object value = session.getAttribute(PENDING_SECRET);
        if (!(value instanceof PendingSetup setup)) {
            return null;
        }
        if (!setup.userId().equals(userId) || !setup.expiresAt().isAfter(Instant.now())) {

            session.removeAttribute(PENDING_SECRET);
            return null;
        }

        return setup;
    }

    /**
     * 2FA hali yoqilmagan paytda vaqtinchalik secret
     * va uning amal qilish muddatini sessiyada saqlaydi.
     */

    private record PendingSetup(Long userId, String secret, Instant expiresAt) implements Serializable {
        @Override
        public String toString() {
            return "PendingSetup";
        }
    }
}