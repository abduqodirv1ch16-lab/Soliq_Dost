package uz.pdp.soliqDost.service.calendar;

import uz.pdp.soliqDost.dto.calendar.DayCell;
import uz.pdp.soliqDost.dto.calendar.DeadlineDto;
import uz.pdp.soliqDost.dto.calendar.MonthDto;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Oy ko'rinishi uchun haftalar jadvali (dushanbadan yakshanbagacha). */
/**
 * Oy jadvalini yasaydi. Mantiq alohida klassda, chunki bazasiz sinash mumkin (MonthGridTest).
 * Jadval doim to'liq haftalardan iborat: oyning 1-kuni dushanba bo'lmasa, oldingi oyning oxirgi kunlari bilan to'ldiriladi.
 */
public final class MonthGrid {

    private MonthGrid() {
    }

    public static MonthDto build(YearMonth month, List<DeadlineDto> items) {
        Map<LocalDate, List<DeadlineDto>> byDay = items.stream()
                .collect(Collectors.groupingBy(DeadlineDto::dueDate));
        LocalDate day = month.atDay(1).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate end = month.atEndOfMonth().with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));

        List<List<DayCell>> weeks = new ArrayList<>();
        while (!day.isAfter(end)) {
            List<DayCell> week = new ArrayList<>();
            for (int i = 0; i < 7; i++) {
                week.add(new DayCell(day, YearMonth.from(day).equals(month), byDay.getOrDefault(day, List.of())));
                day = day.plusDays(1);
            }
            weeks.add(week);
        }
        return new MonthDto(month, weeks);
    }
}
