package com.itq.service;

import com.itq.exception.DocumentNotFoundException;
import com.itq.mapper.DocumentMapper;
import com.itq.model.dto.*;
import com.itq.model.entity.Document;
import com.itq.model.entity.DocumentStatus;
import com.itq.model.entity.History;
import com.itq.model.entity.Registry;
import com.itq.model.repository.DocumentRepository;
import com.itq.model.repository.RegistryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final RegistryRepository registryRepository;
    private final DocumentMapper documentMapper;

    @Transactional
    public DocumentResponse createDocument(DocumentCreateRequest request) {
        log.info("Creating new document by initiator: {}", request.getInitiator());

        Document document = Document.builder()
                .author(request.getAuthor())
                .title(request.getTitle())
                .status(DocumentStatus.DRAFT)
                .uniqueNumber(generateUniqueNumber())
                .build();

        History history = History.builder()
                .document(document)
                .action("CREATE")
                .initiator(request.getInitiator())
                .comment("Document created in DRAFT status")
                .build();

        document.addHistory(history);
        Document savedDocument = documentRepository.save(document);

        log.info("Document created successfully with id: {}, uniqueNumber: {}",
                savedDocument.getId(), savedDocument.getUniqueNumber());

        return documentMapper.toResponse(savedDocument);
    }

    public DocumentResponse getDocumentById(Long id) {
        log.info("Fetching document with id: {}", id);

        Document document = documentRepository.findByIdWithHistory(id)
                .orElseThrow(() -> new DocumentNotFoundException(id));

        return documentMapper.toResponse(document);
    }

    public DocumentPageResponse getDocumentsByIds(List<Long> ids, int page, int size, String sortBy, String sortDirection) {
        log.info("Fetching documents by ids: {}, page: {}, size: {}", ids, page, size);

        if (ids.isEmpty()) {
            return DocumentPageResponse.builder()
                    .content(Collections.emptyList())
                    .page(page)
                    .size(size)
                    .totalElements(0)
                    .totalPages(0)
                    .last(true)
                    .build();
        }

        Sort.Direction direction = Sort.Direction.fromString(sortDirection);
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortBy));

        Page<Document> documentsPage = documentRepository.findAllWithHistoryByIds(ids, pageable);

        List<DocumentResponse> content = documentsPage.getContent().stream()
                .map(documentMapper::toResponse)
                .collect(Collectors.toList());

        log.info("Found {} documents on page {}", content.size(), page);

        return DocumentPageResponse.builder()
                .content(content)
                .page(documentsPage.getNumber())
                .size(documentsPage.getSize())
                .totalElements(documentsPage.getTotalElements())
                .totalPages(documentsPage.getTotalPages())
                .last(documentsPage.isLast())
                .build();
    }

    public BatchResult submitDocument(Long id, String initiator) {
        try {
            Document document = documentRepository.findByIdWithLock(id)
                    .orElseThrow(() -> new DocumentNotFoundException(id));

            if (document.getStatus() != DocumentStatus.DRAFT) {
                return BatchResult.builder()
                        .id(id)
                        .status("CONFLICT")
                        .message("Document is not in DRAFT status")
                        .build();
            }

            document.setStatus(DocumentStatus.SUBMITTED);

            History history = History.builder()
                    .document(document)
                    .action("SUBMIT")
                    .initiator(initiator)
                    .comment("Submitted for approval")
                    .build();

            document.addHistory(history);
            documentRepository.save(document);

            log.info("Document {} submitted successfully by {}", id, initiator);

            return BatchResult.builder()
                    .id(id)
                    .status("SUCCESS")
                    .message("Document submitted successfully")
                    .build();

        } catch (DocumentNotFoundException e) {
            return BatchResult.builder()
                    .id(id)
                    .status("NOT_FOUND")
                    .message("Document not found")
                    .build();
        } catch (Exception e) {
            log.error("Error submitting document {}: {}", id, e.getMessage());
            return BatchResult.builder()
                    .id(id)
                    .status("ERROR")
                    .message("Internal error: " + e.getMessage())
                    .build();
        }
    }

    public List<BatchResult> submitDocuments(List<Long> ids, String initiator) {
        log.info("Submitting {} documents for approval by {}", ids.size(), initiator);

        return ids.stream()
                .map(id -> submitDocument(id, initiator))
                .collect(Collectors.toList());
    }

    public BatchResult approveDocument(Long id, String initiator) {
        try {
            Document document = documentRepository.findByIdWithLock(id)
                    .orElseThrow(() -> new DocumentNotFoundException(id));

            if (document.getStatus() != DocumentStatus.SUBMITTED) {
                return BatchResult.builder()
                        .id(id)
                        .status("CONFLICT")
                        .message("Document is not in SUBMITTED status")
                        .build();
            }

            try {
                Registry registry = Registry.builder()
                        .documentId(document.getId())
                        .approvedBy(initiator)
                        .registryNumber(generateRegistryNumber())
                        .build();

                registryRepository.save(registry);

            } catch (Exception e) {
                log.error("Failed to create registry entry for document {}: {}", id, e.getMessage());
                return BatchResult.builder()
                        .id(id)
                        .status("ERROR")
                        .message("Failed to create registry entry: " + e.getMessage())
                        .build();
            }

            document.setStatus(DocumentStatus.APPROVED);

            History history = History.builder()
                    .document(document)
                    .action("APPROVE")
                    .initiator(initiator)
                    .comment("Approved")
                    .build();

            document.addHistory(history);
            documentRepository.save(document);

            log.info("Document {} approved successfully by {}", id, initiator);

            return BatchResult.builder()
                    .id(id)
                    .status("SUCCESS")
                    .message("Document approved successfully")
                    .build();

        } catch (DocumentNotFoundException e) {
            return BatchResult.builder()
                    .id(id)
                    .status("NOT_FOUND")
                    .message("Document not found")
                    .build();
        } catch (Exception e) {
            log.error("Error approving document {}: {}", id, e.getMessage());
            return BatchResult.builder()
                    .id(id)
                    .status("ERROR")
                    .message("Internal error: " + e.getMessage())
                    .build();
        }
    }

    public List<BatchResult> approveDocuments(List<Long> ids, String initiator) {
        log.info("Approving {} documents by {}", ids.size(), initiator);

        return ids.stream()
                .map(id -> approveDocument(id, initiator))
                .collect(Collectors.toList());
    }

    public DocumentPageResponse searchDocuments(DocumentStatus status, String author,
                                                LocalDateTime fromDate, LocalDateTime toDate,
                                                int page, int size, String sortBy, String sortDirection) {
        log.info("Searching documents with filters - status: {}, author: {}, fromDate: {}, toDate: {}, page: {}, size: {}",
                status, author, fromDate, toDate, page, size);

        Sort.Direction direction = Sort.Direction.fromString(sortDirection);
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortBy));

        Page<Document> documentsPage = documentRepository.searchByFilters(status, author, fromDate, toDate, pageable);

        List<DocumentResponse> content = documentsPage.getContent().stream()
                .map(documentMapper::toResponse)
                .collect(Collectors.toList());

        log.info("Found {} documents on page {}", content.size(), page);

        return DocumentPageResponse.builder()
                .content(content)
                .page(documentsPage.getNumber())
                .size(documentsPage.getSize())
                .totalElements(documentsPage.getTotalElements())
                .totalPages(documentsPage.getTotalPages())
                .last(documentsPage.isLast())
                .build();
    }

    private String generateUniqueNumber() {
        String datePart = java.time.LocalDate.now().toString().replace("-", "");
        String randomPart = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return "DOC-" + datePart + "-" + randomPart;
    }

    private String generateRegistryNumber() {
        return "REG-" + System.currentTimeMillis() + "-" +
                UUID.randomUUID().toString().substring(0, 4).toUpperCase();
    }
}