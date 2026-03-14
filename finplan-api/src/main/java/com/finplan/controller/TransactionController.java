package com.finplan.controller;

import com.finplan.model.*;
import com.finplan.service.TransactionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    private final TransactionService svc;

    // Placeholder until session/auth is wired up — Phase 1 hardcodes user
    private static final String DEV_USER = "dev";
    private static final int    DEV_SECURE = 1;

    public TransactionController(TransactionService svc) {
        this.svc = svc;
    }

    // -------------------------------------------------------------------------
    // Transaction list
    // -------------------------------------------------------------------------

    @GetMapping
    public PagedResult<Transaction> getTransactions(
            @RequestParam(defaultValue = "0")           int    page,
            @RequestParam(defaultValue = "50")          int    size,
            @RequestParam(defaultValue = "0")           int    secureLevel,
            @RequestParam(required = false)             String fromDate,
            @RequestParam(required = false)             String toDate,
            @RequestParam(required = false)             List<String> accounts,
            @RequestParam(required = false)             List<String> categories,
            @RequestParam(required = false)             List<String> currencies,
            @RequestParam(required = false)             List<String> modes,
            @RequestParam(required = false)             Double amountLow,
            @RequestParam(required = false)             Double amountHigh,
            @RequestParam(required = false)             Long   checkLow,
            @RequestParam(required = false)             Long   checkHigh,
            @RequestParam(defaultValue = "true")        boolean checksNa,
            @RequestParam(defaultValue = "%")           String group,
            @RequestParam(defaultValue = "%")           String description,
            @RequestParam(defaultValue = "false")       boolean attachmentOnly) {

        TransactionFilter filter = new TransactionFilter();
        filter.setPage(page);
        filter.setSize(size);
        filter.setSecureLevel(secureLevel);
        filter.setFromDate(fromDate);
        filter.setToDate(toDate);
        filter.setAccounts(accounts);
        filter.setCategories(categories);
        filter.setCurrencies(currencies);
        filter.setModes(modes);
        filter.setAmountLow(amountLow);
        filter.setAmountHigh(amountHigh);
        filter.setCheckLow(checkLow);
        filter.setCheckHigh(checkHigh);
        filter.setChecksNa(checksNa);
        filter.setGroup(group);
        filter.setDescription(description);
        filter.setAttachmentOnly(attachmentOnly);

        return svc.getTransactions(filter);
    }

    // -------------------------------------------------------------------------
    // CRUD
    // -------------------------------------------------------------------------

    @PostMapping
    public ResponseEntity<Void> createTransaction(@RequestBody TransactionRequest req) {
        svc.createTransaction(req, DEV_USER);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/{key}")
    public ResponseEntity<Void> updateTransaction(
            @PathVariable Long key,
            @RequestBody TransactionRequest req) {
        svc.updateTransaction(key, req, DEV_USER);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{key}")
    public ResponseEntity<Void> deleteTransaction(@PathVariable Long key) {
        svc.deleteTransaction(key, DEV_USER);
        return ResponseEntity.ok().build();
    }

    // -------------------------------------------------------------------------
    // Scheduled transactions
    // -------------------------------------------------------------------------

    @GetMapping("/scheduled")
    public List<ScheduledTransaction> getScheduled(
            @RequestParam(defaultValue = "0") int secureLevel) {
        return svc.getScheduledTransactions(secureLevel);
    }

    @DeleteMapping("/scheduled/{key}")
    public ResponseEntity<Void> deleteScheduled(@PathVariable Integer key) {
        svc.deleteScheduledTransaction(key);
        return ResponseEntity.ok().build();
    }
}
