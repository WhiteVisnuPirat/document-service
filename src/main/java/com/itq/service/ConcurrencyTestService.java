package com.itq.service;

import com.itq.exception.DocumentNotFoundException;
import com.itq.model.dto.BatchResult;
import com.itq.model.dto.ConcurrencyTestRequest;
import com.itq.model.dto.ConcurrencyTestResponse;
import com.itq.model.entity.Document;
import com.itq.model.entity.DocumentStatus;
import com.itq.model.entity.Registry;
import com.itq.model.repository.DocumentRepository;
import com.itq.model.repository.RegistryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

@Service
@RequiredArgsConstructor
@Slf4j
public class ConcurrencyTestService {

    private final DocumentRepository documentRepository;
    private final RegistryRepository registryRepository;
    private final DocumentService documentService;

    public ConcurrencyTestResponse testConcurrentApproval(ConcurrencyTestRequest request) {
        log.info("Starting concurrency test for document {} with {} threads and {} attempts each",
                request.getDocumentId(), request.getThreads(), request.getAttempts());

        Document document = documentRepository.findById(request.getDocumentId())
                .orElseThrow(() -> new DocumentNotFoundException(request.getDocumentId()));

        if (document.getStatus() != DocumentStatus.SUBMITTED) {
            throw new IllegalStateException("Document must be in SUBMITTED status for concurrency test");
        }

        AtomicInteger successfulAttempts = new AtomicInteger(0);
        AtomicInteger conflictAttempts = new AtomicInteger(0);
        AtomicInteger errorAttempts = new AtomicInteger(0);

        ExecutorService executorService = Executors.newFixedThreadPool(request.getThreads());
        CountDownLatch latch = new CountDownLatch(request.getThreads() * request.getAttempts());

        List<Long> documentIds = Collections.singletonList(request.getDocumentId());

        for (int i = 0; i < request.getThreads(); i++) {
            for (int j = 0; j < request.getAttempts(); j++) {
                executorService.submit(() -> {
                    try {
                        List<BatchResult> results = documentService.approveDocuments(
                                documentIds,
                                "CONCURRENCY_TEST_" + Thread.currentThread().getId()
                        );

                        BatchResult result = results.get(0);
                        switch (result.getStatus()) {
                            case "SUCCESS":
                                successfulAttempts.incrementAndGet();
                                break;
                            case "CONFLICT":
                                conflictAttempts.incrementAndGet();
                                break;
                            default:
                                errorAttempts.incrementAndGet();
                                break;
                        }

                        log.debug("Attempt result for document {}: {}", request.getDocumentId(), result.getStatus());

                    } catch (Exception e) {
                        errorAttempts.incrementAndGet();
                        log.error("Error in concurrency test attempt", e);
                    } finally {
                        latch.countDown();
                    }
                });
            }
        }

        try {
            latch.await();
            executorService.shutdown();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Concurrency test interrupted", e);
        }

        Document finalDocument = documentRepository.findById(request.getDocumentId()).orElseThrow();
        List<Registry> registryEntries = registryRepository.findAllByDocumentId(request.getDocumentId());

        ConcurrencyTestResponse response = ConcurrencyTestResponse.builder()
                .successfulAttempts(successfulAttempts.get())
                .conflictAttempts(conflictAttempts.get())
                .errorAttempts(errorAttempts.get())
                .finalDocumentStatus(finalDocument.getStatus().toString())
                .registryEntriesCount(registryEntries.size())
                .build();

        log.info("Concurrency test completed. Results: {}", response);
        return response;
    }
}