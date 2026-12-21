package uz.pdp.soliqDost.calendar;

import org.junit.jupiter.api.Test;
import uz.pdp.soliqDost.dto.calendar.DayCell;
import uz.pdp.soliqDost.dto.calendar.DeadlineDto;
import uz.pdp.soliqDost.dto.calendar.MonthDto;
import uz.pdp.soliqDost.service.calendar.MonthGrid;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MonthGridTest {

    @Test
    void weeksStartOnMondayAndHaveSevenDays() {
        MonthDto grid = MonthGrid.build(YearMonth.of(2027, 1), List.of());
        assertTrue(grid.weeks().stream().allMatch(w -> w.size() == 7));
        assertEquals(DayOfWeek.MONDAY, grid.weeks().get(0).get(0).date().getDayOfWeek());
    }

    @Test
    void deadlineLandsOnItsDay() {
        LocalDate due = LocalDate.of(2027, 1, 20);
        var deadline = new DeadlineDto(1L, "QQS hisoboti", due, "UMUMIY");
        MonthDto grid = MonthGrid.build(YearMonth.of(2027, 1), List.of(deadline));

        DayCell cell = grid.weeks().stream().flatMap(List::stream)
                .filter(c -> c.date().equals(due)).findFirst().orElseThrow();
        assertTrue(cell.inMonth());
        assertEquals(1, cell.items().size());
    }

    @Test
    void daysOutsideMonthAreMarked() {
        MonthDto grid = MonthGrid.build(YearMonth.of(2027, 1), List.of());
        // 2027-01-01 juma: haftaning boshi oldingi oy kunlari bilan to'ladi
        assertFalse(grid.weeks().get(0).get(0).inMonth());
    }
}
