package uz.pdp.soliqDost.controller.accountant;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import uz.pdp.soliqDost.dto.accountant.AccountantAccessPageDto;
import uz.pdp.soliqDost.dto.accountant.GrantAccessForm;
import uz.pdp.soliqDost.exception.BusinessRuleException;
import uz.pdp.soliqDost.service.accountant.api.AccountantAccessService;
import uz.pdp.soliqDost.service.auth.AuthMessages;

/**
 * Tadbirkorning buxgalterga ruxsat berish va bekor qilish sahifasi.
 *
 * Faqat USER roli kiradi. Formadagi ID biznes egasini aniqlamaydi:
 * service joriy autentifikatsiya va bazadagi egalikni mustaqil tekshiradi.
 * POST so'rovlar CSRF himoyasida; muvaffaqiyatdan keyin PRG orqali qaytiladi.
 */
@Controller
@RequestMapping("/accountant/access")
@PreAuthorize("hasRole('USER')")
public class AccountantAccessController {

    private static final String VIEW = "accountant/access";
    private static final String REDIRECT = "redirect:/accountant/access";
    private final AccountantAccessService accessService;

    public AccountantAccessController(AccountantAccessService accessService) {
        this.accessService = accessService;
    }

    @GetMapping
    public String page(Model model, HttpServletRequest request, HttpServletResponse response) {
        protect(response);
        model.addAttribute("grantForm", new GrantAccessForm());
        populate(model, request.getRemoteAddr());
        return VIEW;
    }

    @PostMapping("/grant")
    public String grant(@Valid @ModelAttribute("grantForm") GrantAccessForm form, BindingResult result,
                        Model model, HttpServletRequest request, HttpServletResponse response,
                        RedirectAttributes redirectAttributes) {
        protect(response);
        if (result.hasErrors()) {
            AuthMessages messages = new AuthMessages();
            model.addAttribute("businessError", messages.fieldErrors(result, "businessId"));
            model.addAttribute("accountantError", messages.fieldErrors(result, "accountantUsername"));
            populate(model, request.getRemoteAddr());
            return VIEW;
        }

        try {
            accessService.grant(form.getBusinessId(), form.getAccountantUsername(), request.getRemoteAddr());
        } catch (BusinessRuleException e) {
            model.addAttribute("errorMessage", e.getMessage());
            populate(model, request.getRemoteAddr());
            return VIEW;
        }
        redirectAttributes.addFlashAttribute("successMessage", AuthMessages.text("auth.accountant.granted"));
        return REDIRECT;
    }

    @PostMapping("/{id}/revoke")
    public String revoke(@PathVariable("id") Long id, HttpServletRequest request, HttpServletResponse response,
                         RedirectAttributes redirectAttributes) {
        protect(response);
        boolean changed = accessService.revoke(id, request.getRemoteAddr());
        redirectAttributes.addFlashAttribute("successMessage", AuthMessages.text(
                changed ? "auth.accountant.revoked" : "auth.accountant.already.revoked"));
        return REDIRECT;
    }

    private void populate(Model model, String ip) {
        AccountantAccessPageDto page = accessService.getAccessPage(ip);
        model.addAttribute("businesses", page.businesses());
        model.addAttribute("accesses", page.accesses());
    }

    private void protect(HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        response.setHeader("Referrer-Policy", "no-referrer");
    }
}
