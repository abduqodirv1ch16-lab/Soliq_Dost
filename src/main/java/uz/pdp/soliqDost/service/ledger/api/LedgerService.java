package uz.pdp.soliqDost.service.ledger.api;

import org.springframework.data.domain.Page;
import uz.pdp.soliqDost.dto.ledger.TransactionDto;
import uz.pdp.soliqDost.dto.ledger.TransactionFilterForm;
import uz.pdp.soliqDost.dto.ledger.TransactionForm;

public interface LedgerService {

    Page<TransactionDto> getTransactions(TransactionFilterForm filter);

    Long createTransaction(TransactionForm form);

    void softDeleteTransaction(Long businessId, Long transactionId);
}