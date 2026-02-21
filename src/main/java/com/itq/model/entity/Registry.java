package com.itq.model.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "registry")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Registry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "document_id", nullable = false, unique = true)
    private Long documentId;

    @Column(name = "approved_by", nullable = false)
    private String approvedBy;

    @CreationTimestamp
    @Column(name = "approved_at", nullable = false)
    private LocalDateTime approvedAt;

    @Column(name = "registry_number", unique = true, nullable = false)
    private String registryNumber;
}