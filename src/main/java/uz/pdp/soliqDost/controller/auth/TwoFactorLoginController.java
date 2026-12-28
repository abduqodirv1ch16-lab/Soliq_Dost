package uz.pdp.soliqDost.controller.auth;

import uz.pdp.soliqDost.service.auth.AuthMessages;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.i18n.SessionLocaleResolver;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import uz.pdp.soliqDost.dto.auth.TotpForm;
import uz.pdp.soliqDost.service.auth.AuthSessionAudit;
import uz.pdp.soliqDost.service.auth.AuthUser;
import uz.pdp.soliqDost.service.auth.AuthUserDetailsService;
import uz.pdp.soliqDost.service.auth.LoginSuccessHandler;
import uz.pdp.soliqDost.service.auth.api.TwoFactorSettingsService;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;

/**
 * Login jarayonining ikkinchi bosqichini boshqaruvchi MVC Controller.
 *
 * Vaqtinchalik login sessiyasini tekshiradi, foydalanuvchi kiritgan TOTP kodini service qatlamiga uzatadi va
 * muvaffaqiyatli tekshiruvdan keyin to'liq Spring Security autentifikatsiyasini shakllantiradi.
 *
 * Tasdiqlash uchun ajratilgan vaqt va sessiyadagi xato urinishlar sonini nazorat qiladi. Besh marta noto'g'ri
 * kod kiritilganda vaqtinchalik login bekor qilinadi.
 */

@Controller
@RequestMapping("/auth/2fa")
@RequiredArgsConstructor
public class TwoFactorLoginController {

    private static final int MAX_ATTEMPTS = 5;

    private final TwoFactorSettingsService settingsService;
    private final AuthUserDetailsService userDetailsService;
    private final AuthSessionAudit authSessionAudit;
    private final HttpSessionSecurityContextRepository contextRepository = new HttpSessionSecurityContextRepository();

    private final HttpSessionRequestCache requestCache = new HttpSessionRequestCache();


    @GetMapping
    public String page(HttpServletRequest request, HttpServletResponse response, Model model) {

        response.setHeader("Cache-Control", "no-store");
        HttpSession session = request.getSession(false);
        LoginSuccessHandler.PendingLogin pending = getPending(session);
        if (pending == null) {
            return "redirect:/auth/login";
        }

        if (!pending.user().isMfaEnabled()) {
            return "redirect:/auth/2fa/setup";
        }
        model.addAttribute("totpForm", new TotpForm());
        return "auth/two-factor-login";
    }

    @PostMapping
    public String verify(@Valid @ModelAttribute("totpForm") TotpForm form, BindingResult result, HttpServletRequest request, HttpServletResponse response, RedirectAttributes redirectAttributes) {

        response.setHeader("Cache-Control", "no-store");

        HttpSession session = request.getSession(false);

        LoginSuccessHandler.PendingLogin pending = getPending(session);

        if (pending == null) {
            return "redirect:/auth/login";
        }

        if (!pending.user().isMfaEnabled()) {
            return "redirect:/auth/2fa/setup";
        }

        synchronized (pending) {
            if (getPending(session) != pending) {
                return "redirect:/auth/login";
            }

            // Noto'g'ri format ham mavjud urinishlar hisoblagichiga qo'shiladi.
            // @Valid xatosi bo'lsa TOTP service chaqirilmaydi.
            if (result.hasErrors()) {
                return handleFailure(session, redirectAttributes);
            }

            AuthUser user = pending.user();
            boolean valid = settingsService.verifyLoginCode(user.getId(), form.getCode(), user.getPassword());

            if (!valid) {
                return handleFailure(session, redirectAttributes);
            }

            AuthUser freshUser;

            try {
                freshUser = (AuthUser) userDetailsService.loadUserByUsername(user.getUsername());

            } catch (UsernameNotFoundException e) {

                session.invalidate();
                return "redirect:/auth/login?error";
            }

            if (!freshUser.isEnabled() || !freshUser.isAccountNonLocked() || !freshUser.isMfaEnabled() || !Objects.equals(freshUser.getId(), user.getId()) || !Objects.equals(freshUser.getPassword(), user.getPassword())) {
                session.invalidate();
                return "redirect:/auth/login?error";
            }

            session.removeAttribute(LoginSuccessHandler.PENDING_2FA);
            session.removeAttribute(LoginSuccessHandler.ATTEMPTS);
            request.changeSessionId();

            UsernamePasswordAuthenticationToken authentication =
                    UsernamePasswordAuthenticationToken.authenticated(
                            freshUser,
                            null,
                            freshUser.getAuthorities()
                    );

            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(authentication);
            SecurityContextHolder.setContext(context);

            contextRepository.saveContext(context, request, response);

            requestCache.removeRequest(request, response);
            request.getSession().setAttribute(SessionLocaleResolver.LOCALE_SESSION_ATTRIBUTE_NAME, Locale.forLanguageTag(freshUser.getLocale()));
            authSessionAudit.login(freshUser.getId(), request.getRemoteAddr());
            return "redirect:/";
        }
    }

    @PostMapping("/cancel")
    public String cancel(HttpServletRequest request) {

        HttpSession session = request.getSession(false);

        if (getPending(session) != null) {
            session.invalidate();
        }

        return "redirect:/auth/login";
    }

    private String handleFailure(HttpSession session, RedirectAttributes redirectAttributes) {

        Integer attempts = (Integer) session.getAttribute(LoginSuccessHandler.ATTEMPTS);

        attempts = attempts == null ? 1 : attempts + 1;

        if (attempts >= MAX_ATTEMPTS) {
            session.invalidate();
            return "redirect:/auth/login?error";
        }

        session.setAttribute(LoginSuccessHandler.ATTEMPTS, attempts);

        redirectAttributes.addFlashAttribute("errorMessage", AuthMessages.text("auth.error.mfa.code"));

        return "redirect:/auth/2fa";
    }

    private LoginSuccessHandler.PendingLogin getPending(HttpSession session) {

        if (session == null) {
            return null;
        }

        try {

            Object value = session.getAttribute(LoginSuccessHandler.PENDING_2FA
            );

            if (!(value instanceof LoginSuccessHandler.PendingLogin pending)) {
                return null;
            }

            if (!pending.expiresAt().isAfter(Instant.now())) {
                session.invalidate();
                return null;
            }

            return pending;
        } catch (IllegalStateException e) {

            return null;
        }
    }
}