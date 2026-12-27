package uz.pdp.soliqDost.controller.auth;

import uz.pdp.soliqDost.service.auth.AuthMessages;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import uz.pdp.soliqDost.dto.auth.RegisterForm;
import uz.pdp.soliqDost.dto.auth.ValidationOrder;
import uz.pdp.soliqDost.exception.BusinessRuleException;
import uz.pdp.soliqDost.service.auth.api.AuthService;

@Controller
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/register")
    public String registerPage(Model model) {
        model.addAttribute("form", new RegisterForm());
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(@Validated(ValidationOrder.Sequence.class) @ModelAttribute("form") RegisterForm form, BindingResult result, RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            form.setPassword(null);
            return "auth/register";
        }
        try {
                authService.register(form);
        }catch (BusinessRuleException b) {
            result.reject("register.failed", b.getMessage());
            form.setPassword(null);
            return "auth/register";
        }

        redirectAttributes.addFlashAttribute("successMessage", AuthMessages.text("auth.success.register"));
        return "redirect:/auth/login";
    }

    @GetMapping("/login")
    public String loginPage() {
        return "auth/login";
    }
}


