package com.itq.model.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class BatchResult {
    private Long id;
    private String status;
    private String message;
}