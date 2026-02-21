package com.itq.controller;

import com.itq.model.dto.ConcurrencyTestRequest;
import com.itq.model.dto.ConcurrencyTestResponse;
import com.itq.service.ConcurrencyTestService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
public class ConcurrencyTestController {

    private final ConcurrencyTestService concurrencyTestService;

    @PostMapping("/concurrency-test")
    public ResponseEntity<ConcurrencyTestResponse> testConcurrentApproval(
            @Valid @RequestBody ConcurrencyTestRequest request) {

        ConcurrencyTestResponse response = concurrencyTestService.testConcurrentApproval(request);
        return ResponseEntity.ok(response);
    }
}