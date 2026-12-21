package uz.pdp.soliqDost.dto.calendar;

import java.time.LocalDate;
import java.util.List;

/** Oy jadvalidagi bitta katak: sana, shu oyga tegishlimi (qo'shni oy kunlari kulrang ko'rsatiladi) va shu kundagi muddatlar. */
public record DayCell(LocalDate date, boolean inMonth, List<DeadlineDto> items) {
}
