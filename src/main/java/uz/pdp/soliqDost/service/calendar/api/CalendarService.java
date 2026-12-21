package uz.pdp.soliqDost.service.calendar.api;

import uz.pdp.soliqDost.dto.calendar.DeadlineDto;
import uz.pdp.soliqDost.dto.calendar.DeadlineForm;
import uz.pdp.soliqDost.dto.calendar.MonthDto;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/** Kalendar moduli shartnomasi: boshqa modullar va controller faqat shu interfeysga bog'lanadi. */
public interface CalendarService {

    /** Bugundan boshlab bir yillik muddatlar. businessId berilsa, shu biznes rejimi bo'yicha filtrlanadi. */
    List<DeadlineDto> upcoming(Long businessId);

    /** month == null bo'lsa joriy oy (Asia/Tashkent). */
    MonthDto month(Long businessId, YearMonth month);

    /** ReminderJob (ertangi ish) uchun. */
    List<DeadlineDto> dueOn(LocalDate date);

    List<DeadlineDto> all();

    void create(DeadlineForm form, String ip);
}
