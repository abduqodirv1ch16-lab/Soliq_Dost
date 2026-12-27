package uz.pdp.soliqDost.controller.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import uz.pdp.soliqDost.dto.auth.ProfileDto;
import uz.pdp.soliqDost.dto.auth.ProfileForm;
import uz.pdp.soliqDost.exception.BusinessRuleException;
import uz.pdp.soliqDost.security.CurrentUser;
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

    private final ProfileService profileService;
    private final CurrentUser currentUser;
    private final LocaleResolver localeResolver;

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
            localeResolver.setLocale(request, response, Locale.forLanguageTag(updatedProfile.locale()));
        } catch (BusinessRuleException e) {

            result.reject("profile.update.failed", e.getMessage());
            form.setCurrentPassword(null);
            model.addAttribute("profile", profileService.getProfile(userId));
            return "auth/profile";
        }
        redirectAttributes.addFlashAttribute("successMessage", "Profil ma'lumotlari muvaffaqiyatli yangilandi");
        return "redirect:/profile";
    }
}