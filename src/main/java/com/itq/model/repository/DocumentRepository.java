package com.itq.model.repository;

import com.itq.model.entity.Document;
import com.itq.model.entity.DocumentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface DocumentRepository {

    Document save(Document document);

    Optional<Document> findById(Long id);

    Optional<Document> findByIdWithHistory(Long id);

    Optional<Document> findByIdWithLock(Long id);

    List<Document> findAll();

    List<Document> findAllWithHistoryByIds(List<Long> ids);

    Page<Document> findAllWithHistoryByIds(List<Long> ids, Pageable pageable);

    List<Document> findByStatusWithLock(DocumentStatus status, Pageable pageable);

    List<Document> searchByFilters(DocumentStatus status, String author,
                                   LocalDateTime fromDate, LocalDateTime toDate);

    Page<Document> searchByFilters(DocumentStatus status, String author,
                                   LocalDateTime fromDate, LocalDateTime toDate,
                                   Pageable pageable);

    boolean existsById(Long id);

    void deleteAll();
}