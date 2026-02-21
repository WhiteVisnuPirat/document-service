package com.itq.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.itq.model.dto.BatchActionRequest;
import com.itq.model.dto.DocumentCreateRequest;
import com.itq.model.dto.DocumentResponse;
import com.itq.model.entity.Document;
import com.itq.model.entity.DocumentStatus;
import com.itq.model.repository.DocumentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class DocumentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private DocumentRepository documentRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Document draftDoc1;
    private Document draftDoc2;
    private Document submittedDoc;

    @BeforeEach
    void setUp() {
        documentRepository.deleteAll();

        draftDoc1 = documentRepository.save(Document.builder()
                .uniqueNumber("TEST-DRAFT-001")
                .author("Иванов Иван")
                .title("Черновик 1")
                .status(DocumentStatus.DRAFT)
                .build());

        draftDoc2 = documentRepository.save(Document.builder()
                .uniqueNumber("TEST-DRAFT-002")
                .author("Сидоров Сидор")
                .title("Черновик 2")
                .status(DocumentStatus.DRAFT)
                .build());

        submittedDoc = documentRepository.save(Document.builder()
                .uniqueNumber("TEST-SUBMITTED-001")
                .author("Петров Петр")
                .title("Отправленный документ")
                .status(DocumentStatus.SUBMITTED)
                .build());
    }

    @Test
    void createDocument_ShouldReturnCreatedDocument() throws Exception {
        DocumentCreateRequest request = new DocumentCreateRequest();
        request.setAuthor("Козлов Козёл");
        request.setTitle("Новый документ");
        request.setInitiator("test-user");

        mockMvc.perform(post("/api/documents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.uniqueNumber").exists())
                .andExpect(jsonPath("$.author").value("Козлов Козёл"))
                .andExpect(jsonPath("$.title").value("Новый документ"))
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.createdAt").exists())
                .andExpect(jsonPath("$.updatedAt").exists())
                .andExpect(jsonPath("$.history").isArray())
                .andExpect(jsonPath("$.history").isNotEmpty()) // история не пустая
                .andExpect(jsonPath("$.history[0].action").value("CREATE"));
    }

    @Test
    void createDocument_WithEmptyFields_ShouldReturnBadRequest() throws Exception {
        DocumentCreateRequest request = new DocumentCreateRequest();
        request.setAuthor("");
        request.setTitle("");
        request.setInitiator("");

        mockMvc.perform(post("/api/documents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void createDocument_ShouldGenerateUniqueNumber() throws Exception {
        DocumentCreateRequest request1 = new DocumentCreateRequest();
        request1.setAuthor("Автор 1");
        request1.setTitle("Документ 1");
        request1.setInitiator("test-user-1");

        DocumentCreateRequest request2 = new DocumentCreateRequest();
        request2.setAuthor("Автор 2");
        request2.setTitle("Документ 2");
        request2.setInitiator("test-user-2");

        MvcResult result1 = mockMvc.perform(post("/api/documents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request1)))
                .andExpect(status().isCreated())
                .andReturn();

        MvcResult result2 = mockMvc.perform(post("/api/documents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request2)))
                .andExpect(status().isCreated())
                .andReturn();

        String number1 = objectMapper.readTree(result1.getResponse().getContentAsString()).get("uniqueNumber").asText();
        String number2 = objectMapper.readTree(result2.getResponse().getContentAsString()).get("uniqueNumber").asText();

        assertThat(number1).isNotBlank();
        assertThat(number2).isNotBlank();
        assertThat(number1).isNotEqualTo(number2);
    }

    @Test
    void getDocumentById_ShouldReturnDocument() throws Exception {
        mockMvc.perform(get("/api/documents/{id}", draftDoc1.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(draftDoc1.getId()))
                .andExpect(jsonPath("$.uniqueNumber").value("TEST-DRAFT-001"))
                .andExpect(jsonPath("$.author").value("Иванов Иван"))
                .andExpect(jsonPath("$.title").value("Черновик 1"))
                .andExpect(jsonPath("$.status").value("DRAFT"));
    }

    @Test
    void getDocumentById_WithNonExistingId_ShouldReturnNotFound() throws Exception {
        Long nonExistingId = 999999L;

        mockMvc.perform(get("/api/documents/{id}", nonExistingId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(404))
                .andExpect(jsonPath("$.message").value("Document not found with id: " + nonExistingId));
    }

    @Test
    void getDocumentsByIds_ShouldReturnDocuments() throws Exception {
        mockMvc.perform(get("/api/documents")
                        .param("ids", draftDoc1.getId().toString(), submittedDoc.getId().toString())
                        .param("page", "0")
                        .param("size", "20")
                        .param("sortBy", "createdAt")
                        .param("sortDirection", "ASC"))  // ASC вместо DESC
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].id").value(draftDoc1.getId()))
                .andExpect(jsonPath("$.content[1].id").value(submittedDoc.getId()))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.last").value(true));
    }

    @Test
    void getDocumentsByIds_WithMixedIds_ShouldReturnOnlyExisting() throws Exception {
        mockMvc.perform(get("/api/documents")
                        .param("ids", draftDoc1.getId().toString(), "999999")
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(draftDoc1.getId()))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void getDocumentsByIds_WithEmptyList_ShouldReturnEmptyList() throws Exception {
        mockMvc.perform(get("/api/documents")
                        .param("ids", "")
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void submitDocuments_WithValidIds_ShouldSubmitAll() throws Exception {
        List<Long> ids = Arrays.asList(draftDoc1.getId(), draftDoc2.getId());
        BatchActionRequest request = BatchActionRequest.builder()
                .ids(ids)
                .initiator("test-user")
                .build();

        mockMvc.perform(post("/api/documents/submit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].status").value("SUCCESS"))
                .andExpect(jsonPath("$[1].status").value("SUCCESS"));

        Document updated1 = documentRepository.findById(draftDoc1.getId()).get();
        Document updated2 = documentRepository.findById(draftDoc2.getId()).get();
        assertThat(updated1.getStatus()).isEqualTo(DocumentStatus.SUBMITTED);
        assertThat(updated2.getStatus()).isEqualTo(DocumentStatus.SUBMITTED);
    }

    @Test
    void submitDocuments_WithMixedStatuses_ShouldReturnPartialSuccess() throws Exception {
        List<Long> ids = Arrays.asList(draftDoc1.getId(), submittedDoc.getId(), 999999L);
        BatchActionRequest request = BatchActionRequest.builder()
                .ids(ids)
                .initiator("test-user")
                .build();

        mockMvc.perform(post("/api/documents/submit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].status").value("SUCCESS"))
                .andExpect(jsonPath("$[1].status").value("CONFLICT"))
                .andExpect(jsonPath("$[2].status").value("NOT_FOUND"));

        Document updated = documentRepository.findById(draftDoc1.getId()).get();
        assertThat(updated.getStatus()).isEqualTo(DocumentStatus.SUBMITTED);
    }

    @Test
    void approveDocuments_WithValidIds_ShouldApproveAll() throws Exception {
        Document submittedDoc2 = documentRepository.save(Document.builder()
                .uniqueNumber("TEST-SUBMITTED-002")
                .author("Козлов Козёл")
                .title("Для утверждения 2")
                .status(DocumentStatus.SUBMITTED)
                .build());

        List<Long> ids = Arrays.asList(submittedDoc.getId(), submittedDoc2.getId());
        BatchActionRequest request = BatchActionRequest.builder()
                .ids(ids)
                .initiator("test-user")
                .build();

        mockMvc.perform(post("/api/documents/approve")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].status").value("SUCCESS"))
                .andExpect(jsonPath("$[1].status").value("SUCCESS"));

        Document approved1 = documentRepository.findById(submittedDoc.getId()).get();
        Document approved2 = documentRepository.findById(submittedDoc2.getId()).get();
        assertThat(approved1.getStatus()).isEqualTo(DocumentStatus.APPROVED);
        assertThat(approved2.getStatus()).isEqualTo(DocumentStatus.APPROVED);
    }

    @Test
    void approveDocuments_WithMixedStatuses_ShouldReturnPartialSuccess() throws Exception {
        List<Long> ids = Arrays.asList(draftDoc1.getId(), submittedDoc.getId(), 999999L);
        BatchActionRequest request = BatchActionRequest.builder()
                .ids(ids)
                .initiator("test-user")
                .build();

        mockMvc.perform(post("/api/documents/approve")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].status").value("CONFLICT"))
                .andExpect(jsonPath("$[1].status").value("SUCCESS"))
                .andExpect(jsonPath("$[2].status").value("NOT_FOUND"));

        Document unchangedDraft = documentRepository.findById(draftDoc1.getId()).get();
        assertThat(unchangedDraft.getStatus()).isEqualTo(DocumentStatus.DRAFT);

        Document approved = documentRepository.findById(submittedDoc.getId()).get();
        assertThat(approved.getStatus()).isEqualTo(DocumentStatus.APPROVED);
    }

    @Test
    void searchDocuments_ByStatus_ShouldReturnFiltered() throws Exception {
        mockMvc.perform(get("/api/documents/search")
                        .param("status", "DRAFT")
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].status").value("DRAFT"))
                .andExpect(jsonPath("$.content[1].status").value("DRAFT"))
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void searchDocuments_ByDateRange_ShouldFilterOldDocuments() throws Exception {
        Document oldDoc = documentRepository.save(Document.builder()
                .uniqueNumber("TEST-OLD-001")
                .author("Старый автор")
                .title("Старый документ")
                .status(DocumentStatus.DRAFT)
                .build());

        jdbcTemplate.update("UPDATE documents SET created_at = ? WHERE id = ?",
                java.sql.Timestamp.valueOf(LocalDateTime.now().minusDays(10)), oldDoc.getId());

        mockMvc.perform(get("/api/documents/search")
                        .param("fromDate", LocalDateTime.now().minusDays(5).toString())
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(3)))
                .andExpect(jsonPath("$.totalElements").value(3));
    }

    @Test
    void searchDocuments_WithMultipleFilters_ShouldReturnIntersection() throws Exception {
        mockMvc.perform(get("/api/documents/search")
                        .param("status", "DRAFT")
                        .param("author", "Иван")
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].author").value("Иванов Иван"))
                .andExpect(jsonPath("$.content[0].status").value("DRAFT"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void searchDocuments_WithNoFilters_ShouldReturnAll() throws Exception {
        mockMvc.perform(get("/api/documents/search")
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(3)))
                .andExpect(jsonPath("$.totalElements").value(3));
    }
}