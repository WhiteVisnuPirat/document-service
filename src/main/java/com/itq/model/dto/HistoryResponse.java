package com.itq.model.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class HistoryResponse {
    private String action;
    private String initiator;
    private String comment;
    private LocalDateTime timestamp;
}