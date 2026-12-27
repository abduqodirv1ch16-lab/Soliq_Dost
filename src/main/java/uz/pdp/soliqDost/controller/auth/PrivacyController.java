package uz.pdp.soliqDost.controller.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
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
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import uz.pdp.soliqDost.dto.auth.PrivacyRequestForm;
import uz.pdp.soliqDost.dto.auth.ProfileExportDto;
import uz.pdp.soliqDost.exception.BusinessRuleException;
import uz.pdp.soliqDost.security.CurrentUser;
import uz.pdp.soliqDost.exception.IncorrectCurrentPasswordException;
import uz.pdp.soliqDost.service.auth.api.PrivacyRequestService;

import java.io.IOException;

/**
 * Profil egasining maxfiylik so'rovlarini va profil JSON eksportini boshqaradi.
 *
 * Har bir POST amali joriy parol bilan tasdiqlanadi. Foydalanuvchi ID
 * faqat CurrentUser orqali olinadi; HTTP so'rov orqali boshqa hisob ID
 * sini uzatib, uning ma'lumotlarini o'qish yoki o'chirish mumkin emas.
 *
 * Parol maydoni xatolikdan keyin HTML'ga qaytarilmaydi. Besh xato
 * parol urinishidan keyin joriy sessiya tugatiladi. Hisobni o'chirish
 * so'rovi DB'ga saqlanadi, lekin shu zahoti hisob o'chirilmaydi.
 */
@Controller
@RequestMapping("/profile/privacy")
@RequiredArgsConstructor
public class PrivacyController {

    private static final String VIEW = "auth/privacy";
    private static final String REDIRECT = "redirect:/profile/privacy";
    // ProfileController bilan bir xil sessiya hisoblagichi ishlatiladi.
    private static final String ATTEMPTS = "passwordChangeFailedAttempts";
    private static final int MAX_ATTEMPTS = 5;

    private final PrivacyRequestService privacyRequestService;
    private final CurrentUser currentUser;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @GetMapping
    public String page(Model model, HttpServletResponse response) {
        protect(response);
        model.addAttribute("privacyForm", new PrivacyRequestForm());
        model.addAttribute("requests", privacyRequestService.getRequests(currentUser.requireId()));
        return VIEW;
    }

    @PostMapping
    public String submit(@Valid @ModelAttribute("privacyForm") PrivacyRequestForm form, BindingResult result,
                         @RequestParam(value = "action", required = false) String action, Model model,
                         HttpServletRequest request, HttpServletResponse response,
                         RedirectAttributes redirectAttributes) throws IOException {
        protect(response);
        Long userId = currentUser.requireId();

        if (result.hasErrors()) {
            return withErrors(userId, form, model);
        }

        try {
            String ip = request.getRemoteAddr();
            if ("delete".equals(action)) {
                boolean created = privacyRequestService.requestDeletion(userId, form.getCurrentPassword(), ip);
                redirectAttributes.addFlashAttribute("successCode", created ? "auth.privacy.delete.accepted" : "auth.privacy.already.pending");
            } else if ("request-export".equals(action)) {
                boolean created = privacyRequestService.requestExport(userId, form.getCurrentPassword(), ip);
                redirectAttributes.addFlashAttribute("successCode", created ? "auth.privacy.export.accepted" : "auth.privacy.already.pending");
            } else if ("download-profile".equals(action)) {
                ProfileExportDto data = privacyRequestService.exportProfile(userId, form.getCurrentPassword(), ip);
                byte[] json = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(data);
                response.setContentType("application/json");
                response.setCharacterEncoding("UTF-8");
                response.setHeader("Content-Disposition", "attachment; filename=\"soliqdost-profile.json\"");
                response.setHeader("X-Content-Type-Options", "nosniff");
                response.setContentLength(json.length);
                response.getOutputStream().write(json);
                return null;
            } else {
                result.reject("auth.privacy.invalid.action", "Noto'g'ri amal tanlandi");
                return withErrors(userId, form, model);
            }
        } catch (IncorrectCurrentPasswordException e) {
            HttpSession session = request.getSession();
            synchronized (session) {
                Integer previous = (Integer) session.getAttribute(ATTEMPTS);
                int attempts = previous == null ? 1 : previous + 1;
                if (attempts >= MAX_ATTEMPTS) {
                    new SecurityContextLogoutHandler().logout(request, response, SecurityContextHolder.getContext().getAuthentication());
                    return "redirect:/auth/login?error";
                }
                session.setAttribute(ATTEMPTS, attempts);
            }
            result.rejectValue("currentPassword", "password.invalid", e.getMessage());
            return withErrors(userId, form, model);
        } catch (BusinessRuleException e) {
            result.reject("auth.privacy.failed", e.getMessage());
            return withErrors(userId, form, model);
        }
        return REDIRECT;
    }

    private String withErrors(Long userId, PrivacyRequestForm form, Model model) {
        form.setCurrentPassword(null);
        model.addAttribute("requests", privacyRequestService.getRequests(userId));
        return VIEW;
    }

    private void protect(HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        response.setHeader("Referrer-Policy", "no-referrer");
    }
}
