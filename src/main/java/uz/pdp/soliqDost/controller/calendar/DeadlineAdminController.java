package uz.pdp.soliqDost.controller.calendar;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import uz.pdp.soliqDost.dto.calendar.DeadlineForm;
import uz.pdp.soliqDost.service.calendar.api.CalendarService;

/**
 * Admin sahifalari: muddatlar ro'yxati va yangi muddat kiritish. Sinf darajasidagi @PreAuthorize butun controllerni
 * ADMIN ga yopadi (SecurityConfig dagi /admin/** qoidasi bilan ikki qatlamli himoya).
 * Muvaffaqiyatli saqlangach redirect qilinadi (POST/redirect/GET), xatoda shu forma qayta ko'rsatiladi.
 */
@Controller
@RequestMapping("/admin/deadlines")
@PreAuthorize("hasRole('ADMIN')")
public class DeadlineAdminController {

    private final CalendarService calendarService;

    public DeadlineAdminController(CalendarService calendarService) {
        this.calendarService = calendarService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("items", calendarService.all());
        return "calendar/admin-deadlines";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("form", new DeadlineForm());
        return "calendar/deadline-form";
    }

    @PostMapping("/new")
    public String create(@Valid @ModelAttribute("form") DeadlineForm form,
                         BindingResult bindingResult,
                         HttpServletRequest request,
                         RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            return "calendar/deadline-form";
        }
        calendarService.create(form, request.getRemoteAddr());
        redirectAttributes.addFlashAttribute("flash", "calendar.admin.saved");
        return "redirect:/admin/deadlines";
    }
}
