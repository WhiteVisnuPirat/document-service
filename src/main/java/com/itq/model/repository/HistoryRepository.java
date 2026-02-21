package com.itq.model.repository;

import com.itq.model.entity.History;

import java.util.List;

public interface HistoryRepository {

    List<History> findByDocumentIdOrderByTimestampAsc(Long documentId);

    void deleteByDocumentId(Long documentId);
}
