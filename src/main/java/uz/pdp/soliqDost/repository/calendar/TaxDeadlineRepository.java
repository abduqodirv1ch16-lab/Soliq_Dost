package uz.pdp.soliqDost.repository.calendar;

import org.springframework.data.jpa.repository.JpaRepository;
import uz.pdp.soliqDost.domain.entity.calendar.TaxDeadline;

import java.time.LocalDate;
import java.util.List;

/**
 * Muddatlar bazasi. Metod nomlaridan Spring Data o'zi SQL yasaydi (masalan findByDueDateBetween... = "due_date oralig'ida").
 * Between chegaralarni o'z ichiga oladi (ikkala sana ham kiradi).
 */
public interface TaxDeadlineRepository extends JpaRepository<TaxDeadline, Long> {

    List<TaxDeadline> findByDueDate(LocalDate date);

    List<TaxDeadline> findByDueDateBetweenOrderByDueDate(LocalDate from, LocalDate to);

    List<TaxDeadline> findByRegimeAndDueDateBetweenOrderByDueDate(String regime, LocalDate from, LocalDate to);

    List<TaxDeadline> findAllByOrderByDueDateDesc();
}
