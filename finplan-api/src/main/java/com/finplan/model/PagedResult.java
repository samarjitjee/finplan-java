package com.finplan.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import java.util.List;

@Data
@AllArgsConstructor
public class PagedResult<T> {
    private List<T> data;
    private int page;
    private int size;
    private long totalCount;
}
