package uz.pdp.soliqDost.dto.calendar;

import java.time.YearMonth;
import java.util.List;

/** Oy ko'rinishi: haftalar ro'yxati, har hafta 7 ta katak (dushanbadan yakshanbagacha). */
public record MonthDto(YearMonth month, List<List<DayCell>> weeks) {
}
