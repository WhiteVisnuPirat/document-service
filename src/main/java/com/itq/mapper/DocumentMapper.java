package com.itq.mapper;

import com.itq.model.dto.DocumentRequest;
import com.itq.model.dto.DocumentResponse;
import com.itq.model.dto.HistoryResponse;
import com.itq.model.entity.Document;
import com.itq.model.entity.DocumentStatus;
import com.itq.model.entity.History;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
public class DocumentMapper {

    public Document toEntity(DocumentRequest request) {
        if (request == null) {
            return null;
        }

        return Document.builder()
                .author(request.getAuthor())
                .title(request.getTitle())
                .status(DocumentStatus.DRAFT)
                .uniqueNumber(generateUniqueNumber())
                .build();
    }

    public DocumentResponse toResponse(Document document) {
        if (document == null) {
            return null;
        }

        return DocumentResponse.builder()
                .id(document.getId())
                .uniqueNumber(document.getUniqueNumber())
                .author(document.getAuthor())
                .title(document.getTitle())
                .status(document.getStatus())
                .createdAt(document.getCreatedAt())
                .updatedAt(document.getUpdatedAt())
                .history(mapHistory(document.getHistory())) // преобразуем историю
                .build();
    }

    public List<DocumentResponse> toResponseList(List<Document> documents) {
        if (documents == null) {
            return List.of();
        }

        return documents.stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    private HistoryResponse mapHistory(History history) {
        if (history == null) {
            return null;
        }

        return HistoryResponse.builder()
                .action(history.getAction())
                .initiator(history.getInitiator())
                .comment(history.getComment())
                .timestamp(history.getTimestamp())
                .build();
    }

    private List<HistoryResponse> mapHistory(List<History> historyList) {
        if (historyList == null) {
            return List.of();
        }

        return historyList.stream()
                .map(this::mapHistory)
                .collect(Collectors.toList());
    }

    private String generateUniqueNumber() {
        String datePart = java.time.LocalDate.now().toString().replace("-", "");
        String randomPart = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return "DOC-" + datePart + "-" + randomPart;
    }
}