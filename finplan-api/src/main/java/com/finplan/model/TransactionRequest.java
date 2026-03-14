package com.finplan.model;

import lombok.Data;

/**
 * Payload sent from the React form for create and update operations.
 */
@Data
public class TransactionRequest {
    private String trDate;           // yyyy-MM-dd
    private String trCategory;
    private String trMode;
    private String trFromAccount;
    private String trFromCurrency;
    private Double trFromAmount;
    private Double trFromUnit;
    private Long trFromCheck;
    private String trToAccount;
    private String trToCurrency;
    private Double trToAmount;
    private Double trToUnit;
    private String trDescription;
    private String trGroup;
    // Split transaction fields
    private Boolean splitEnabled;    // true = create monthly instalments
    private Integer splitMonths;     // number of months to split across
}
