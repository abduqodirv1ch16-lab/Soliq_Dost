package uz.pdp.soliqDost.service.ledger;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.pdp.soliqDost.domain.entity.ledger.Category;
import uz.pdp.soliqDost.domain.entity.ledger.Transaction;
import uz.pdp.soliqDost.domain.entity.ledger.TransactionType;
import uz.pdp.soliqDost.dto.ledger.TransactionDto;
import uz.pdp.soliqDost.dto.ledger.TransactionFilterForm;
import uz.pdp.soliqDost.dto.ledger.TransactionForm;
import uz.pdp.soliqDost.exception.BusinessRuleException;
import uz.pdp.soliqDost.exception.NotFoundException;
import uz.pdp.soliqDost.repository.ledger.CategoryRepository;
import uz.pdp.soliqDost.repository.ledger.TransactionRepository;
import uz.pdp.soliqDost.security.BusinessAccessChecker;
import uz.pdp.soliqDost.security.CurrentUser;
import uz.pdp.soliqDost.service.ledger.api.LedgerService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;

@Service
@Transactional(readOnly = true)
public class LedgerServiceImpl implements LedgerService {

    private static final int MAX_PAGE_SIZE = 100;

    private final TransactionRepository transactionRepository;
    private final CategoryRepository categoryRepository;
    private final BusinessAccessChecker businessAccessChecker;
    private final CurrentUser currentUser;

    public LedgerServiceImpl(TransactionRepository transactionRepository,
                             CategoryRepository categoryRepository,
                             BusinessAccessChecker businessAccessChecker,
                             CurrentUser currentUser) {
        this.transactionRepository = transactionRepository;
        this.categoryRepository = categoryRepository;
        this.businessAccessChecker = businessAccessChecker;
        this.currentUser = currentUser;
    }

    @Override
    public Page<TransactionDto> getTransactions(TransactionFilterForm filter) {
        Long businessId = requireBusinessId(filter.getBusinessId());
        Long userId = currentUser.requireId();
        businessAccessChecker.checkAccess(userId, businessId);

        int page = Math.max(0, filter.getPage());
        int size = filter.getSize() <= 0 ? 20 : Math.min(filter.getSize(), MAX_PAGE_SIZE);

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "date").and(Sort.by(Sort.Direction.DESC, "id"))
        );

        return transactionRepository.searchTransactions(
                        businessId,
                        filter.getFromDate(),
                        filter.getToDate(),
                        filter.getType(),
                        filter.getCategoryId(),
                        pageable
                )
                .map(this::toDto);
    }

    @Override
    @Transactional
    public Long createTransaction(TransactionForm form) {
        Long businessId = requireBusinessId(form.getBusinessId());
        Long userId = currentUser.requireId();
        businessAccessChecker.checkAccess(userId, businessId);

        Category category = categoryRepository.findAccessibleById(form.getCategoryId(), userId)
                .orElseThrow(() -> new NotFoundException("Kategoriya topilmadi: id=" + form.getCategoryId()));

        TransactionType type = form.getType() != null ? form.getType() : category.getType();
        if (category.getType() != type) {
            throw new BusinessRuleException("Tanlangan kategoriya turi yozuv turiga mos emas");
        }

        BigDecimal normalizedAmount = form.getAmount().setScale(2, RoundingMode.HALF_UP);
        LocalDate txDate = form.getDate() != null ? form.getDate() : LocalDate.now();
        String cleanNote = form.getNote() != null ? form.getNote().trim() : null;

        Transaction transaction = new Transaction();
        transaction.setBusinessId(businessId);
        transaction.setType(type);
        transaction.setAmount(normalizedAmount);
        transaction.setCategory(category);
        transaction.setDate(txDate);
        transaction.setNote((cleanNote == null || cleanNote.isEmpty()) ? null : cleanNote);

        return transactionRepository.save(transaction).getId();
    }

    @Override
    @Transactional
    public void softDeleteTransaction(Long businessId, Long transactionId) {
        Long checkedBusinessId = requireBusinessId(businessId);
        Long userId = currentUser.requireId();
        businessAccessChecker.checkAccess(userId, checkedBusinessId);

        Transaction transaction = transactionRepository
                .findByIdAndBusinessIdAndDeletedAtIsNull(transactionId, checkedBusinessId)
                .orElseThrow(() -> new NotFoundException("Tranzaksiya topilmadi: id=" + transactionId));

        transaction.setDeletedAt(Instant.now());
        transactionRepository.save(transaction);
    }

    private Long requireBusinessId(Long businessId) {
        if (businessId == null || businessId <= 0) {
            throw new BusinessRuleException("Biznes ID ko‘rsatilishi shart");
        }
        return businessId;
    }

    private TransactionDto toDto(Transaction t) {
        return new TransactionDto(
                t.getId(),
                t.getBusinessId(),
                t.getType(),
                t.getAmount(),
                t.getCategory().getId(),
                t.getCategory().getName(),
                t.getDate(),
                t.getNote()
        );
    }
}