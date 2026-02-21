package com.itq.model.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ConcurrencyTestRequest {
    private Long documentId;
    private int threads;
    private int attempts;
    private String initiator;
}