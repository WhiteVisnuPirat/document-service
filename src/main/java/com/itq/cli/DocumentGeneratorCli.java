package com.itq.cli;

import com.itq.model.dto.DocumentCreateRequest;
import com.itq.model.dto.DocumentResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicInteger;

@Component
@Order(1)
@Slf4j
public class DocumentGeneratorCli implements CommandLineRunner {

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${generator.file-path:documents.txt}")
    private String filePath;

    @Value("${generator.service-url:http://localhost:8080}")
    private String serviceUrl;

    @Override
    public void run(String... args) throws Exception {
        String runMode = System.getProperty("run.mode");
        if (!"generator".equalsIgnoreCase(runMode)) {
            return;
        }

        log.info("=== DOCUMENT GENERATOR STARTED ===");
        long startTime = System.currentTimeMillis();

        try {
            String content = Files.readString(Paths.get(filePath));
            int count = Integer.parseInt(content.trim());

            log.info("Generating {} documents from file: {}", count, filePath);

            AtomicInteger successCount = new AtomicInteger(0);
            AtomicInteger errorCount = new AtomicInteger(0);

            for (int i = 0; i < count; i++) {
                try {
                    DocumentCreateRequest request = new DocumentCreateRequest();
                    request.setAuthor("Generator");
                    request.setTitle("Generated Document " + (i + 1));
                    request.setInitiator("GENERATOR");

                    ResponseEntity<DocumentResponse> response = restTemplate.postForEntity(
                            serviceUrl + "/api/documents",
                            request,
                            DocumentResponse.class
                    );

                    if (response.getStatusCode().is2xxSuccessful()) {
                        successCount.incrementAndGet();
                        log.info("Progress: {}/{} documents created", successCount.get(), count);
                    } else {
                        errorCount.incrementAndGet();
                        log.error("Failed to create document {}/{}", i + 1, count);
                    }

                } catch (Exception e) {
                    errorCount.incrementAndGet();
                    log.error("Error creating document {}/{}: {}", i + 1, count, e.getMessage());
                }
            }

            long endTime = System.currentTimeMillis();
            log.info("=== DOCUMENT GENERATOR FINISHED ===");
            log.info("Total requested: {}", count);
            log.info("Successfully created: {}", successCount.get());
            log.info("Failed: {}", errorCount.get());
            log.info("Time taken: {} ms", (endTime - startTime));

        } catch (IOException e) {
            log.error("Failed to read file: {}", filePath, e);
        } catch (NumberFormatException e) {
            log.error("Invalid number format in file: {}", filePath);
        }
    }
}