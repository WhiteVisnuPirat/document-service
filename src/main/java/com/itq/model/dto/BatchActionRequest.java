package com.itq.model.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class BatchActionRequest {
    private List<Long> ids;
    private String initiator;
}