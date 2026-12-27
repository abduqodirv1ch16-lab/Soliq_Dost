package uz.pdp.soliqDost.controller.auth;

import uz.pdp.soliqDost.service.auth.AuthMessages;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import uz.pdp.soliqDost.dto.auth.ForgotPasswordForm;
import uz.pdp.soliqDost.dto.auth.ResetPasswordForm;
import uz.pdp.soliqDost.exception.BusinessRuleException;
import uz.pdp.soliqDost.service.auth.api.PasswordResetService;

@Controller
@RequestMapping("/auth")
public class PasswordResetController {

    private final PasswordResetService passwordResetService;

    public PasswordResetController(PasswordResetService passwordResetService) {
        this.passwordResetService = passwordResetService;
    }

    @GetMapping("/forgot")
    public String forgotPage(Model model) {
        model.addAttribute("form", new ForgotPasswordForm());
        return "auth/forgot";
    }

    @PostMapping("/forgot")
    public String forgotPassword(@Valid @ModelAttribute("form") ForgotPasswordForm form, BindingResult result, RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) return "auth/forgot";

        passwordResetService.requestReset(form.getEmail());

        redirectAttributes.addFlashAttribute("successMessage",
                AuthMessages.text("auth.success.password.request")
        );

        return "redirect:/auth/forgot";
    }

    @GetMapping("/reset/{token}")
    public String resetPage(@PathVariable("token") String token, Model model, HttpServletResponse response) {

        protectResetPage(response);
        model.addAttribute("token", token);
        model.addAttribute("form", new ResetPasswordForm());

        return "auth/reset";
    }

    @PostMapping("/reset/{token}")
    public String resetPassword(@PathVariable("token") String token, @Valid @ModelAttribute("form") ResetPasswordForm form, BindingResult result, Model model, RedirectAttributes redirectAttributes, HttpServletRequest request, HttpServletResponse response) {

        protectResetPage(response);

        model.addAttribute("token", token);

        if (result.hasErrors()) {
            form.setPassword(null);
            form.setConfirmPassword(null);
            return "auth/reset";
        }

        try {
            passwordResetService.resetPassword(token, form, request.getRemoteAddr());
        } catch (BusinessRuleException e) {
            result.reject("reset.failed", e.getMessage());
            form.setPassword(null);
            form.setConfirmPassword(null);
            return "auth/reset";
        }

        redirectAttributes.addFlashAttribute("successMessage", AuthMessages.text("auth.success.password.reset"));
        return "redirect:/auth/login";
    }

    private void protectResetPage(HttpServletResponse response) {
        response.setHeader("Referrer-Policy", "no-referrer");
        response.setHeader("Cache-Control", "no-store");
    }
}