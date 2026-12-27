package uz.pdp.soliqDost.controller.auth;

import uz.pdp.soliqDost.service.auth.AuthMessages;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import uz.pdp.soliqDost.dto.auth.ChangePasswordForm;
import uz.pdp.soliqDost.dto.auth.ProfileDto;
import uz.pdp.soliqDost.dto.auth.ProfileForm;
import uz.pdp.soliqDost.exception.BusinessRuleException;
import uz.pdp.soliqDost.security.CurrentUser;
import uz.pdp.soliqDost.exception.IncorrectCurrentPasswordException;
import uz.pdp.soliqDost.service.auth.api.ProfileSecurityService;
import uz.pdp.soliqDost.service.auth.api.ProfileService;

import java.util.Locale;

/**
 * Foydalanuvchining profil sahifasi bilan bog'liq HTTP so'rovlarni qabul qilish va boshqarish uchun javobgar.
 *
 * GET so'rovida mavjud profil ma'lumotlarini HTML sahifasiga uzatadi. POST so'rovida forma ma'lumotlarini tekshiradi
 * va service qatlamiga yangilash uchun yuboradi.
 *
 * Foydalanuvchining ID si so'rov parametridan emas, CurrentUser orqali joriy autentifikatsiyadan olinadi.
 *
 * Tanlangan til muvaffaqiyatli saqlangandan keyin LocaleResolver orqali joriy sessiyaga o'rnatiladi.
 */

@Controller
@RequestMapping("/profile")
@RequiredArgsConstructor
public class ProfileController {

    private static final String PASSWORD_CHANGE_ATTEMPTS = "passwordChangeFailedAttempts";
    private static final int MAX_PASSWORD_CHANGE_ATTEMPTS = 5;

    private final ProfileService profileService;
    private final CurrentUser currentUser;
    private final LocaleResolver localeResolver;
    private final ProfileSecurityService profileSecurityService;

    @GetMapping
    public String profilePage(Model model) {

        Long userId = currentUser.requireId();

        ProfileDto profile = profileService.getProfile(userId);

        ProfileForm form = new ProfileForm();

        form.setFullName(profile.fullName());
        form.setEmail(profile.email());
        form.setPhone(profile.phone());
        form.setLocale(profile.locale());

        model.addAttribute("profile", profile);
        model.addAttribute("form", form);

        return "auth/profile";
    }

    @PostMapping
    public String updateProfile(@Valid @ModelAttribute("form") ProfileForm form, BindingResult result, Model model, HttpServletRequest request, HttpServletResponse response, RedirectAttributes redirectAttributes) {

        Long userId = currentUser.requireId();

        if (result.hasErrors()) {
            form.setCurrentPassword(null);
            model.addAttribute("profile", profileService.getProfile(userId));
            return "auth/profile";
        }

        try {

            ProfileDto updatedProfile = profileService.updateProfile(userId, form, request.getRemoteAddr());
            Locale selectedLocale = Locale.forLanguageTag(updatedProfile.locale());
            localeResolver.setLocale(request, response, selectedLocale);
            org.springframework.context.i18n.LocaleContextHolder.setLocale(selectedLocale);
        } catch (BusinessRuleException e) {

            result.reject("profile.update.failed", e.getMessage());
            form.setCurrentPassword(null);
            model.addAttribute("profile", profileService.getProfile(userId));
            return "auth/profile";
        }
        redirectAttributes.addFlashAttribute("successMessage", AuthMessages.text("auth.success.profile"));
        return "redirect:/profile";
    }

    /**
     * Foydalanuvchining hisob xavfsizligi sahifasini ochadi.
     *
     * Joriy profil ma'lumotlari, ikki bosqichli tasdiqlash holati
     * va parolni almashtirish uchun bo'sh forma modelga qo'shiladi.
     */
    @GetMapping("/security")
    public String securityPage(Model model, HttpServletResponse response) {

        response.setHeader("Cache-Control", "no-store");

        Long userId = currentUser.requireId();

        model.addAttribute("profile", profileService.getProfile(userId));
        model.addAttribute("passwordForm", new ChangePasswordForm());

        return "auth/profile-security";
    }

    /**
     * Profil orqali parolni almashtirish so'rovini qabul qiladi.
     *
     * Forma validatsiyadan o'tkaziladi va biznes qoidalarini
     * tekshirish ProfileSecurityService'ga topshiriladi.
     *
     * Parol muvaffaqiyatli almashtirilganda joriy autentifikatsiya
     * sessiyasi tugatiladi va foydalanuvchi yangi parol bilan
     * qayta tizimga kirishi talab qilinadi.
     */
    @PostMapping("/security")
    public String changePassword(@Valid @ModelAttribute("passwordForm") ChangePasswordForm form, BindingResult result, Model model, HttpServletRequest request, HttpServletResponse response, RedirectAttributes redirectAttributes) {

        response.setHeader("Cache-Control", "no-store");

        Long userId = currentUser.requireId();

        if (result.hasErrors()) {
            return securityFormWithErrors(userId, form, model);
        }

        try {
            profileSecurityService.changePassword(userId, form, request.getRemoteAddr());
        } catch (IncorrectCurrentPasswordException e) {
            HttpSession session = request.getSession();
            Integer attempts = (Integer) session.getAttribute(PASSWORD_CHANGE_ATTEMPTS);
            attempts = attempts == null ? 1 : attempts + 1;

            if (attempts >= MAX_PASSWORD_CHANGE_ATTEMPTS) {
                logoutCurrentSession(request, response);
                return "redirect:/auth/login?error";
            }

            session.setAttribute(PASSWORD_CHANGE_ATTEMPTS, attempts);
            result.rejectValue("currentPassword", "password.invalid", e.getMessage());
            return securityFormWithErrors(userId, form, model);
        } catch (BusinessRuleException e) {
            result.reject("password.change.failed", e.getMessage());
            return securityFormWithErrors(userId, form, model);
        }

        logoutCurrentSession(request, response);
        redirectAttributes.addFlashAttribute("successMessage",
                AuthMessages.text("auth.success.password.changed"));
        return "redirect:/auth/login";
    }

    /**
     * Validatsiya yoki biznes qoidalari bilan bog'liq xatolikdan
     * keyin hisob xavfsizligi sahifasini qayta ko'rsatadi.
     *
     * Kiritilgan parollar foydalanuvchiga HTML orqali qaytarilmasligi
     * uchun forma tarkibidagi parol qiymatlari tozalanadi.
     */
    private String securityFormWithErrors(Long userId, ChangePasswordForm form, Model model) {

        form.setCurrentPassword(null);
        form.setNewPassword(null);
        form.setConfirmPassword(null);

        model.addAttribute("profile", profileService.getProfile(userId));
        return "auth/profile-security";
    }

    /**
     * Spring Security yordamida foydalanuvchining joriy sessiyasini
     * tugatadi va autentifikatsiya kontekstini tozalaydi.
     */
    private void logoutCurrentSession(HttpServletRequest request, HttpServletResponse response) {
        new SecurityContextLogoutHandler().logout(request, response, SecurityContextHolder.getContext().getAuthentication());
    }
}