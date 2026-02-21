package com.itq.model.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ConcurrencyTestResponse {
    private int successfulAttempts;
    private int conflictAttempts;
    private int errorAttempts;
    private String finalDocumentStatus;
    private int registryEntriesCount;
}