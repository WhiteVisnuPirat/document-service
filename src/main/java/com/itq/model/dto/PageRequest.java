package com.itq.model.dto;

import lombok.Builder;
import lombok.Data;
import org.springframework.data.domain.Sort;

@Data
@Builder
public class PageRequest {
    private int page;
    private int size;
    private String sortBy;
    private Sort.Direction sortDirection;
}