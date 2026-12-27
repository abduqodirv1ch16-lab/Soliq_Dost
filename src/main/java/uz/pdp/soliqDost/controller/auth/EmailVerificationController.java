package uz.pdp.soliqDost.controller.auth;

import uz.pdp.soliqDost.service.auth.AuthMessages;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import uz.pdp.soliqDost.exception.BusinessRuleException;
import uz.pdp.soliqDost.security.CurrentUser;
import uz.pdp.soliqDost.service.auth.api.EmailVerificationService;

/**
 * Email manzilini tasdiqlash bilan bog'liq HTTP so'rovlarni boshqaruvchi MVC Controller
 * Foydalanuvchining email holatini ko'rsatadi, tasdiqlash havolasini yuborish so'rovini qabul qiladi va token yordamida emailni tasdiqlashni boshqaradi
 * CurrentUser orqali tizimga kirgan foydalanuvchining ID sini aniqlaydi.
 * Biznes mantiqni service qatlamiga uzatadi va natijaga qarab Thymeleaf sahifalariniqaytaradi yoki redirect amalga oshiradi.
 */
@Controller
@RequestMapping("/profile/email")
public class EmailVerificationController {

    private final EmailVerificationService verificationService;

    private final CurrentUser currentUser;

    public EmailVerificationController(EmailVerificationService verificationService, CurrentUser currentUser) {
        this.verificationService = verificationService;
        this.currentUser = currentUser;
    }

    @GetMapping
    public String verificationPage(Model model) {
        Long userId = currentUser.requireId();
        model.addAttribute("verification", verificationService.getStatus(userId));
        return "auth/email-verification";
    }

    @PostMapping("/send")
    public String sendVerification(RedirectAttributes redirectAttributes) {

        Long userId = currentUser.requireId();

        try {verificationService.requestVerification(userId);
            redirectAttributes.addFlashAttribute("successMessage", AuthMessages.text("auth.success.email.request"));
        } catch (BusinessRuleException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }

        return "redirect:/profile/email";
    }

    @GetMapping("/verify/{token}")
    public String verifyPage(@PathVariable("token") String token, Model model, HttpServletResponse response) {
        protectPage(response);
        currentUser.requireId();
        model.addAttribute("token", token);

        return "auth/verify-email";
    }

    @PostMapping("/verify/{token}")
    public String verifyEmail(@PathVariable("token") String token, HttpServletRequest request, HttpServletResponse response, RedirectAttributes redirectAttributes) {

        protectPage(response);
        Long userId = currentUser.requireId();
        try {
            verificationService.verifyEmail(userId, token, request.getRemoteAddr());
            redirectAttributes.addFlashAttribute("successMessage", AuthMessages.text("auth.success.email.verified"));
        } catch (BusinessRuleException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }

        return "redirect:/profile/email";
    }

    private void protectPage(HttpServletResponse response) {
        response.setHeader("Referrer-Policy", "no-referrer");
        response.setHeader("Cache-Control", "no-store");
    }
}