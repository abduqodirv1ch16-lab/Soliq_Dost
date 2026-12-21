package uz.pdp.soliqDost.controller.calendar;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import uz.pdp.soliqDost.dto.calendar.MonthDto;
import uz.pdp.soliqDost.service.calendar.api.CalendarService;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;

/**
 * /calendar sahifasi. Parametrlar: view=list|month, month=2027-01 (faqat month ko'rinishida), businessId (ixtiyoriy).
 * Noto'g'ri month berilsa, xato emas, joriy oy ko'rsatiladi.
 */
@Controller
public class CalendarController {

    private final CalendarService calendarService;

    public CalendarController(CalendarService calendarService) {
        this.calendarService = calendarService;
    }

    @GetMapping("/calendar")
    @PreAuthorize("isAuthenticated()")
    public String index(@RequestParam(name = "businessId", required = false) Long businessId,
                        @RequestParam(name = "view", defaultValue = "list") String view,
                        @RequestParam(name = "month", required = false) String month,
                        Model model) {
        model.addAttribute("businessId", businessId);
        if ("month".equals(view)) {
            MonthDto monthView = calendarService.month(businessId, parseMonth(month));
            model.addAttribute("view", "month");
            model.addAttribute("monthView", monthView);
            model.addAttribute("prevMonth", monthView.month().minusMonths(1).toString());
            model.addAttribute("nextMonth", monthView.month().plusMonths(1).toString());
        } else {
            model.addAttribute("view", "list");
            model.addAttribute("items", calendarService.upcoming(businessId));
        }
        return "calendar/index";
    }

    private static YearMonth parseMonth(String month) {
        try {
            return month == null ? null : YearMonth.parse(month);
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
