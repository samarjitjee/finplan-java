package com.finplan.service;

import com.finplan.model.*;
import com.finplan.repository.TransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class TransactionService {

    private final TransactionRepository repo;
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public TransactionService(TransactionRepository repo) {
        this.repo = repo;
    }

    // -------------------------------------------------------------------------
    // Read
    // -------------------------------------------------------------------------

    public PagedResult<Transaction> getTransactions(TransactionFilter filter) {
        long total = repo.countTransactions(filter);
        List<Transaction> data = repo.findTransactions(filter);
        return new PagedResult<>(data, filter.getPage(), filter.getSize(), total);
    }

    public List<ScheduledTransaction> getScheduledTransactions(int secureLevel) {
        return repo.findScheduledTransactions(secureLevel);
    }

    // -------------------------------------------------------------------------
    // Create
    // -------------------------------------------------------------------------

    @Transactional
    public void createTransaction(TransactionRequest req, String userId) {
        if (Boolean.TRUE.equals(req.getSplitEnabled()) && req.getSplitMonths() != null && req.getSplitMonths() > 1) {
            createSplitTransactions(req, userId);
        } else {
            Transaction t = mapRequestToTransaction(req, "Insert", null, userId);
            repo.insertTransaction(t);
            markCheckWrittenIfNeeded(t);
        }
    }

    /**
     * Splits a transaction into N monthly instalments.
     * Mirrors TRN_ProcessSplitTranDataEntered in the VB app.
     * Each instalment gets a 2-digit prefix (00, 01, …) in the description.
     * The last instalment absorbs any rounding remainder.
     */
    private void createSplitTransactions(TransactionRequest req, String userId) {
        int months = req.getSplitMonths();
        LocalDate startDate = LocalDate.parse(req.getTrDate(), DATE_FMT);

        BigDecimal totalFrom = req.getTrFromAmount() != null
            ? BigDecimal.valueOf(req.getTrFromAmount()) : BigDecimal.ZERO;
        BigDecimal totalTo = req.getTrToAmount() != null
            ? BigDecimal.valueOf(req.getTrToAmount()) : BigDecimal.ZERO;

        BigDecimal instFrom = totalFrom.divide(BigDecimal.valueOf(months), 2, RoundingMode.FLOOR);
        BigDecimal instTo   = totalTo.divide(BigDecimal.valueOf(months), 2, RoundingMode.FLOOR);

        BigDecimal usedFrom = BigDecimal.ZERO;
        BigDecimal usedTo   = BigDecimal.ZERO;

        String baseGroup = req.getTrGroup() != null ? req.getTrGroup() : "";

        for (int i = 0; i < months; i++) {
            String prefix = String.format("%02d", i);
            LocalDate instDate = startDate.plusMonths(i);

            // Last instalment absorbs remainder
            BigDecimal fromAmt = (i == months - 1) ? totalFrom.subtract(usedFrom) : instFrom;
            BigDecimal toAmt   = (i == months - 1) ? totalTo.subtract(usedTo)     : instTo;

            TransactionRequest instReq = new TransactionRequest();
            instReq.setTrDate(instDate.format(DATE_FMT));
            instReq.setTrCategory(req.getTrCategory());
            instReq.setTrMode(req.getTrMode());
            instReq.setTrFromAccount(req.getTrFromAccount());
            instReq.setTrFromCurrency(req.getTrFromCurrency());
            instReq.setTrFromAmount(fromAmt.doubleValue());
            instReq.setTrFromUnit(req.getTrFromUnit());
            instReq.setTrToAccount(req.getTrToAccount());
            instReq.setTrToCurrency(req.getTrToCurrency());
            instReq.setTrToAmount(toAmt.doubleValue());
            instReq.setTrToUnit(req.getTrToUnit());
            instReq.setTrDescription(prefix + " " + (req.getTrDescription() != null ? req.getTrDescription() : ""));
            instReq.setTrGroup(baseGroup.isBlank() ? prefix : baseGroup);

            Transaction t = mapRequestToTransaction(instReq, "Insert", null, userId);
            repo.insertTransaction(t);

            usedFrom = usedFrom.add(fromAmt);
            usedTo   = usedTo.add(toAmt);
        }
    }

    // -------------------------------------------------------------------------
    // Update  (soft: mark old as Delete, insert new with ref_key)
    // -------------------------------------------------------------------------

    @Transactional
    public void updateTransaction(Long key, TransactionRequest req, String userId) {
        // Reopen any check on the old record before marking it deleted
        String oldAccount = repo.getFromAccountOnTransaction(key);
        Long oldCheck = repo.getCheckOnTransaction(key);
        if (oldCheck != null && oldAccount != null) {
            repo.reopenCheck(oldAccount, oldCheck);
        }

        repo.softDeleteForUpdate(key, userId);

        Transaction t = mapRequestToTransaction(req, "Update", key, userId);
        repo.insertTransaction(t);
        markCheckWrittenIfNeeded(t);
    }

    // -------------------------------------------------------------------------
    // Delete
    // -------------------------------------------------------------------------

    @Transactional
    public void deleteTransaction(Long key, String userId) {
        String account = repo.getFromAccountOnTransaction(key);
        Long check = repo.getCheckOnTransaction(key);
        repo.deleteTransaction(key, userId);
        if (check != null && account != null) {
            repo.reopenCheck(account, check);
        }
    }

    // -------------------------------------------------------------------------
    // Scheduled
    // -------------------------------------------------------------------------

    @Transactional
    public void deleteScheduledTransaction(Integer sdKey) {
        repo.deleteScheduledTransaction(sdKey);
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private Transaction mapRequestToTransaction(TransactionRequest req, String status, Long refKey, String userId) {
        Transaction t = new Transaction();
        t.setTrRecStatus(status);
        t.setTrRefKey(refKey);
        t.setTrDate(req.getTrDate());
        t.setTrCategory(req.getTrCategory());
        t.setTrMode(req.getTrMode());
        t.setTrFromAccount(req.getTrFromAccount());
        t.setTrFromCurrency(req.getTrFromCurrency());
        t.setTrFromAmount(req.getTrFromAmount() != null ? req.getTrFromAmount() : 0.0);
        t.setTrFromUnit(req.getTrFromUnit() != null ? req.getTrFromUnit() : 0.0);
        t.setTrFromCheck(req.getTrFromCheck());
        t.setTrToAccount(req.getTrToAccount());
        t.setTrToCurrency(req.getTrToCurrency());
        t.setTrToAmount(req.getTrToAmount() != null ? req.getTrToAmount() : 0.0);
        t.setTrToUnit(req.getTrToUnit() != null ? req.getTrToUnit() : 0.0);
        t.setTrDescription(req.getTrDescription());
        t.setTrGroup(req.getTrGroup());
        t.setTrUid(userId);
        return t;
    }

    private void markCheckWrittenIfNeeded(Transaction t) {
        if (t.getTrFromAccount() != null && t.getTrFromCheck() != null && t.getTrFromCheck() > 0) {
            repo.markCheckWritten(t.getTrFromAccount(), t.getTrFromCheck());
        }
    }
}
