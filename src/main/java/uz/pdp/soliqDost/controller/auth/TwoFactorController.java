package uz.pdp.soliqDost.controller.auth;

import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import uz.pdp.soliqDost.exception.BusinessRuleException;
import uz.pdp.soliqDost.security.CurrentUser;
import uz.pdp.soliqDost.service.auth.api.TwoFactorService;
import uz.pdp.soliqDost.service.auth.api.TwoFactorSettingsService;

@Controller
@RequestMapping("/profile/security/2fa")
public class TwoFactorController {

    private static final String PENDING_SECRET = "pendingMfaSecret";
    private static final String PAGE = "redirect:/profile/security/2fa";

    private final TwoFactorService twoFactorService;
    private final TwoFactorSettingsService settingsService;
    private final CurrentUser currentUser;

    public TwoFactorController(TwoFactorService twoFactorService,
                               TwoFactorSettingsService settingsService, CurrentUser currentUser) {
        this.twoFactorService = twoFactorService;
        this.settingsService = settingsService;
        this.currentUser = currentUser;
    }

    @GetMapping
    public String page(Authentication authentication, HttpSession session, Model model) {
        boolean enabled = settingsService.isEnabled(currentUser.requireId());
        model.addAttribute("enabled", enabled);

        if (!enabled) {
            String secret = (String) session.getAttribute(PENDING_SECRET);
            if (secret == null) {
                secret = twoFactorService.generateSecret();
                session.setAttribute(PENDING_SECRET, secret);
            }
            model.addAttribute("secret", secret);
            model.addAttribute("qrCode",
                    twoFactorService.qrCodeDataUri(authentication.getName(), secret));
        }
        return "auth/two-factor";
    }

    @PostMapping("/enable")
    public String enable(@RequestParam("code") String code,
                         HttpSession session,
                         RedirectAttributes redirectAttributes) {
        String secret = (String) session.getAttribute(PENDING_SECRET);
        if (secret == null) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Sessiya tugagan. Sahifani qayta oching");
            return PAGE;
        }
        try {
            settingsService.enable(currentUser.requireId(), secret, code.trim());
            session.removeAttribute(PENDING_SECRET);
            redirectAttributes.addFlashAttribute("successMessage", "2 bosqichli tasdiq yoqildi");
        } catch (BusinessRuleException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return PAGE;
    }

    @PostMapping("/disable")
    public String disable(@RequestParam("password") String password,
                          RedirectAttributes redirectAttributes) {
        try {
            settingsService.disable(currentUser.requireId(), password);
            redirectAttributes.addFlashAttribute("successMessage", "2 bosqichli tasdiq o'chirildi");
        } catch (BusinessRuleException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return PAGE;
    }
}