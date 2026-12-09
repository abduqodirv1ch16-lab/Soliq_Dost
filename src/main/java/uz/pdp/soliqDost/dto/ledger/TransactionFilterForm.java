package uz.pdp.soliqDost.dto.ledger;

import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;
import uz.pdp.soliqDost.domain.entity.ledger.TransactionType;

import java.time.LocalDate;

@Getter
@Setter
public class TransactionFilterForm {

    private Long businessId;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fromDate;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate toDate;

    private TransactionType type;

    private Long categoryId;

    private int page = 0;

    private int size = 20;
}