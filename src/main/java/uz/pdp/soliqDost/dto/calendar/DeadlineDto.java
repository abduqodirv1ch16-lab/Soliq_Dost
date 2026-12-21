package uz.pdp.soliqDost.dto.calendar;

import java.time.LocalDate;

/** Muddatning sahifaga beriladigan ko'rinishi. Entity controllerga chiqmaydi (U1 qoidasi), shuning uchun DTO. */
public record DeadlineDto(Long id, String title, LocalDate dueDate, String regime) {
}
