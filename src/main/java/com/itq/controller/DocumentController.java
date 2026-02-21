package com.itq.controller;

import com.itq.model.dto.*;
import com.itq.model.entity.DocumentStatus;
import com.itq.service.DocumentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;

    @PostMapping
    public ResponseEntity<DocumentResponse> createDocument(@Valid @RequestBody DocumentCreateRequest request) {
        DocumentResponse response = documentService.createDocument(request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    public ResponseEntity<DocumentResponse> getDocumentById(@PathVariable Long id) {
        DocumentResponse response = documentService.getDocumentById(id);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<DocumentPageResponse> getDocumentsByIds(
            @RequestParam List<Long> ids,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDirection) {

        DocumentPageResponse responses = documentService.getDocumentsByIds(ids, page, size, sortBy, sortDirection);
        return ResponseEntity.ok(responses);
    }

    @PostMapping("/submit")
    public ResponseEntity<List<BatchResult>> submitDocuments(@Valid @RequestBody BatchActionRequest request) {
        List<BatchResult> results = documentService.submitDocuments(request.getIds(), request.getInitiator());
        return ResponseEntity.ok(results);
    }

    @PostMapping("/approve")
    public ResponseEntity<List<BatchResult>> approveDocuments(@Valid @RequestBody BatchActionRequest request) {
        List<BatchResult> results = documentService.approveDocuments(request.getIds(), request.getInitiator());
        return ResponseEntity.ok(results);
    }

    @GetMapping("/search")
    public ResponseEntity<DocumentPageResponse> searchDocuments(
            @RequestParam(required = false) DocumentStatus status,
            @RequestParam(required = false) String author,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime toDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDirection) {

        DocumentPageResponse responses = documentService.searchDocuments(
                status, author, fromDate, toDate, page, size, sortBy, sortDirection);
        return ResponseEntity.ok(responses);
    }
}