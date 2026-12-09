package uz.pdp.soliqDost.service.ledger;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.pdp.soliqDost.domain.entity.ledger.TransactionType;
import uz.pdp.soliqDost.dto.ledger.LedgerTotalsDto;
import uz.pdp.soliqDost.exception.BusinessRuleException;
import uz.pdp.soliqDost.repository.ledger.TransactionRepository;
import uz.pdp.soliqDost.security.BusinessAccessChecker;
import uz.pdp.soliqDost.security.CurrentUser;
import uz.pdp.soliqDost.service.ledger.api.LedgerQueryService;

import java.math.BigDecimal;
import java.time.LocalDate;

@Service
@Transactional(readOnly = true)
public class LedgerQueryServiceImpl implements LedgerQueryService {

    private final TransactionRepository transactionRepository;
    private final BusinessAccessChecker businessAccessChecker;
    private final CurrentUser currentUser;

    public LedgerQueryServiceImpl(TransactionRepository transactionRepository,
                                  BusinessAccessChecker businessAccessChecker,
                                  CurrentUser currentUser) {
        this.transactionRepository = transactionRepository;
        this.businessAccessChecker = businessAccessChecker;
        this.currentUser = currentUser;
    }

    @Override
    public LedgerTotalsDto getTotals(Long businessId, LocalDate from, LocalDate to) {
        if (businessId == null || businessId <= 0) {
            throw new BusinessRuleException("Biznes ID ko‘rsatilishi shart");
        }
        businessAccessChecker.checkAccess(currentUser.requireId(), businessId);

        LocalDate effectiveFrom = from != null ? from : LocalDate.MIN;
        LocalDate effectiveTo = to != null ? to : LocalDate.MAX;

        BigDecimal income = transactionRepository.sumByBusinessAndTypeAndPeriod(
                businessId, TransactionType.INCOME, effectiveFrom, effectiveTo
        );
        BigDecimal expense = transactionRepository.sumByBusinessAndTypeAndPeriod(
                businessId, TransactionType.EXPENSE, effectiveFrom, effectiveTo
        );

        BigDecimal safeIncome = income != null ? income : BigDecimal.ZERO;
        BigDecimal safeExpense = expense != null ? expense : BigDecimal.ZERO;
        BigDecimal net = safeIncome.subtract(safeExpense);

        return new LedgerTotalsDto(businessId, from, to, safeIncome, safeExpense, net);
    }
}