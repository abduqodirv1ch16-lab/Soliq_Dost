package uz.pdp.soliqDost.controller.ledger;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import uz.pdp.soliqDost.domain.entity.ledger.TransactionType;
import uz.pdp.soliqDost.dto.ledger.TransactionDto;
import uz.pdp.soliqDost.dto.ledger.TransactionFilterForm;
import uz.pdp.soliqDost.dto.ledger.TransactionForm;
import uz.pdp.soliqDost.repository.ledger.CategoryRepository;
import uz.pdp.soliqDost.security.CurrentUser;
import uz.pdp.soliqDost.service.ledger.api.LedgerService;

import java.time.LocalDate;

@Controller
@RequestMapping("/ledger")
public class LedgerController {

    private final LedgerService ledgerService;
    private final CategoryRepository categoryRepository;
    private final CurrentUser currentUser;

    public LedgerController(LedgerService ledgerService,
                            CategoryRepository categoryRepository,
                            CurrentUser currentUser) {
        this.ledgerService = ledgerService;
        this.categoryRepository = categoryRepository;
        this.currentUser = currentUser;
    }

    @GetMapping
    public String list(@ModelAttribute("filter") TransactionFilterForm filter,
                       @RequestParam(name = "businessId", required = false) Long businessId,
                       @RequestParam(name = "page", defaultValue = "0") int page,
                       @RequestParam(name = "size", defaultValue = "20") int size,
                       Model model) {
        if (businessId != null) {
            filter.setBusinessId(businessId);
        }
        filter.setPage(page);
        filter.setSize(size);

        Page<TransactionDto> transactionsPage = ledgerService.getTransactions(filter);
        Long userId = currentUser.requireId();

        model.addAttribute("transactionsPage", transactionsPage);
        model.addAttribute("categories", categoryRepository.findAvailableForUser(userId, filter.getType()));
        model.addAttribute("entryTypes", TransactionType.values());
        return "ledger/list";
    }

    @GetMapping("/new")
    public String newForm(@RequestParam(name = "businessId") Long businessId,
                          Model model) {
        TransactionForm form = new TransactionForm();
        form.setBusinessId(businessId);
        form.setDate(LocalDate.now());
        form.setType(TransactionType.EXPENSE);

        populateFormModel(model, form);
        return "ledger/form";
    }

    @PostMapping("/new")
    public String create(@Valid @ModelAttribute("form") TransactionForm form,
                         BindingResult bindingResult,
                         RedirectAttributes redirectAttributes,
                         Model model) {
        if (bindingResult.hasErrors()) {
            populateFormModel(model, form);
            return "ledger/form";
        }

        ledgerService.createTransaction(form);
        redirectAttributes.addFlashAttribute("successMessage", "Yozuv muvaffaqiyatli saqlandi");
        return "redirect:/ledger?businessId=" + form.getBusinessId();
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable("id") Long id,
                         @RequestParam(name = "businessId") Long businessId,
                         RedirectAttributes redirectAttributes) {
        ledgerService.softDeleteTransaction(businessId, id);
        redirectAttributes.addFlashAttribute("successMessage", "Yozuv o‘chirildi");
        return "redirect:/ledger?businessId=" + businessId;
    }

    private void populateFormModel(Model model, TransactionForm form) {
        Long userId = currentUser.requireId();
        model.addAttribute("form", form);
        model.addAttribute("categories", categoryRepository.findAvailableForUser(userId, null));
        model.addAttribute("entryTypes", TransactionType.values());
    }
}