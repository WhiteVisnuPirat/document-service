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
public class SubmitWorker {

    private final DocumentRepository documentRepository;
    private final DocumentService documentService;
    private final WorkerProperties properties;

    @Scheduled(fixedDelayString = "${worker.submit-interval-ms:60000}")
    @Transactional
    public void processDraftDocuments() {
        if (properties.getSubmitIntervalMs() <= 0) {
            log.debug("SubmitWorker is disabled (interval={})", properties.getSubmitIntervalMs());
            return;
        }

        log.info("=== SUBMIT-WORKER: Starting processing of DRAFT documents ===");
        long startTime = System.currentTimeMillis();

        int page = 0;
        int totalProcessed = 0;
        boolean hasMore = true;

        while (hasMore) {
            Pageable pageable = PageRequest.of(page, properties.getBatchSize());
            List<Document> draftDocuments = documentRepository.findByStatusWithLock(DocumentStatus.DRAFT, pageable);

            if (draftDocuments.isEmpty()) {
                hasMore = false;
                log.info("SUBMIT-WORKER: No more DRAFT documents to process");
                break;
            }

            List<Long> documentIds = draftDocuments.stream()
                    .map(Document::getId)
                    .collect(Collectors.toList());

            log.info("SUBMIT-WORKER: Processing batch of {} DRAFT documents (page {})",
                    documentIds.size(), page);

            long batchStartTime = System.currentTimeMillis();
            List<BatchResult> results = documentService.submitDocuments(documentIds, "SYSTEM_WORKER");
            long batchEndTime = System.currentTimeMillis();

            long successCount = results.stream()
                    .filter(r -> "SUCCESS".equals(r.getStatus()))
                    .count();

            totalProcessed += successCount;

            log.info("SUBMIT-WORKER: Batch completed in {} ms. Success: {}, Failed: {}",
                    (batchEndTime - batchStartTime),
                    successCount,
                    results.size() - successCount);

            results.stream()
                    .filter(r -> !"SUCCESS".equals(r.getStatus()))
                    .forEach(r -> log.warn("SUBMIT-WORKER: Failed to submit document {}: {}",
                            r.getId(), r.getMessage()));

            page++;
        }

        long endTime = System.currentTimeMillis();
        log.info("=== SUBMIT-WORKER: Finished processing. Total documents submitted: {}. Time taken: {} ms ===",
                totalProcessed, (endTime - startTime));
    }
}