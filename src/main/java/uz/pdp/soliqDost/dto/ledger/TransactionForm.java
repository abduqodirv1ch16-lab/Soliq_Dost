package uz.pdp.soliqDost.dto.ledger;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;
import uz.pdp.soliqDost.domain.entity.ledger.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
public class TransactionForm {

    @NotNull(message = "{ledger.validation.businessId.required}")
    private Long businessId;

    @NotNull(message = "{ledger.validation.type.required}")
    private TransactionType type = TransactionType.EXPENSE;

    @NotNull(message = "{ledger.validation.amount.required}")
    @DecimalMin(value = "0.01", message = "{ledger.validation.amount.min}")
    @Digits(integer = 16, fraction = 2, message = "{ledger.validation.amount.digits}")
    private BigDecimal amount;

    @NotNull(message = "{ledger.validation.category.required}")
    private Long categoryId;

    @NotNull(message = "{ledger.validation.date.required}")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate date = LocalDate.now();

    @Size(max = 500, message = "{ledger.validation.note.max}")
    private String note;
}