package uz.pdp.soliqDost.controller.accountant;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import uz.pdp.soliqDost.service.accountant.api.AccountantAccessService;

/**
 * Buxgalter panelining mijozlar ro'yxatini ko'rsatadi.
 *
 * Faqat ACCOUNTANT roli kiradi va joriy hisobning faol ruxsatlari service
 * orqali olinadi. Boshqa accountantId dan foydalanish imkoniyati yo'q.
 */
@Controller
@RequestMapping("/accountant")
@PreAuthorize("hasRole('ACCOUNTANT')")
public class AccountantController {

    private final AccountantAccessService accessService;

    public AccountantController(AccountantAccessService accessService) {
        this.accessService = accessService;
    }

    @GetMapping("/clients")
    public String clients(Model model, HttpServletRequest request, HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        response.setHeader("Referrer-Policy", "no-referrer");
        model.addAttribute("clients", accessService.getClients(request.getRemoteAddr()));
        return "accountant/clients";
    }
}
