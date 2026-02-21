package com.itq.service.worker;

import com.itq.config.WorkerProperties;
import com.itq.model.dto.BatchResult;
import com.itq.model.entity.Document;
import com.itq.model.entity.DocumentStatus;
import com.itq.model.repository.DocumentRepository;
import com.itq.service.DocumentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
@Slf4j
@Profile("!test")
public class ApproveWorker {

    private final DocumentRepository documentRepository;
    private final DocumentService documentService;
    private final WorkerProperties properties;

    @Scheduled(fixedDelayString = "${worker.approve-interval-ms:60000}")
    @Transactional
    public void processSubmittedDocuments() {
        if (properties.getApproveIntervalMs() <= 0) {
            log.debug("ApproveWorker is disabled (interval={})", properties.getApproveIntervalMs());
            return;
        }

        log.info("=== APPROVE-WORKER: Starting processing of SUBMITTED documents ===");
        long startTime = System.currentTimeMillis();

        int page = 0;
        int totalProcessed = 0;
        boolean hasMore = true;

        while (hasMore) {
            Pageable pageable = PageRequest.of(page, properties.getBatchSize());
            List<Document> submittedDocuments = documentRepository.findByStatusWithLock(DocumentStatus.SUBMITTED, pageable);

            if (submittedDocuments.isEmpty()) {
                hasMore = false;
                log.info("APPROVE-WORKER: No more SUBMITTED documents to process");
                break;
            }

            List<Long> documentIds = submittedDocuments.stream()
                    .map(Document::getId)
                    .collect(Collectors.toList());

            log.info("APPROVE-WORKER: Processing batch of {} SUBMITTED documents (page {})",
                    documentIds.size(), page);

            long batchStartTime = System.currentTimeMillis();
            List<BatchResult> results = documentService.approveDocuments(documentIds, "SYSTEM_WORKER");
            long batchEndTime = System.currentTimeMillis();

            long successCount = results.stream()
                    .filter(r -> "SUCCESS".equals(r.getStatus()))
                    .count();

            totalProcessed += successCount;

            log.info("APPROVE-WORKER: Batch completed in {} ms. Success: {}, Failed: {}",
                    (batchEndTime - batchStartTime),
                    successCount,
                    results.size() - successCount);

            results.stream()
                    .filter(r -> !"SUCCESS".equals(r.getStatus()))
                    .forEach(r -> log.warn("APPROVE-WORKER: Failed to approve document {}: {}",
                            r.getId(), r.getMessage()));

            page++;
        }

        long endTime = System.currentTimeMillis();
        log.info("=== APPROVE-WORKER: Finished processing. Total documents approved: {}. Time taken: {} ms ===",
                totalProcessed, (endTime - startTime));
    }
}