package com.finplan.model;

import lombok.Data;

@Data
public class Transaction {
    private Long trKey;
    private String trRecStatus;
    private Long trRefKey;
    private String trDate;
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
    private String trUid;
    // populated by query — not a DB column
    private Boolean attachExist;
}
