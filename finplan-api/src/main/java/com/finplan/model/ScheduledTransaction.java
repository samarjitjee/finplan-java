package com.finplan.model;

import lombok.Data;

@Data
public class ScheduledTransaction {
    private Integer sdKey;
    private String sdDate;
    private String sdCategory;
    private String sdFromAccount;
    private String sdFromCurrency;
    private Double sdFromAmount;
    private String sdToAccount;
    private String sdToCurrency;
    private Double sdToAmount;
    private String sdName;
}
