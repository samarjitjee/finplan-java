package com.finplan.model;

import lombok.Data;
import java.util.List;

/**
 * All filter criteria passed as query params to GET /api/transactions.
 * Mirrors the TransactionFilterForm fields from the VB app.
 */
@Data
public class TransactionFilter {
    private String fromDate;
    private String toDate;
    private List<String> accounts;
    private List<String> categories;
    private List<String> currencies;
    private List<String> modes;
    private Double amountLow;
    private Double amountHigh;
    private Long checkLow;
    private Long checkHigh;
    private Boolean checksNa;        // include transactions with no check number
    private String group;            // LIKE pattern, default "%"
    private String description;      // LIKE pattern, default "%"
    private Boolean attachmentOnly;
    private int secureLevel;
    private int page;
    private int size;
}
