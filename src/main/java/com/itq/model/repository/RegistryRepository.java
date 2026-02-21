package com.itq.model.repository;

import com.itq.model.entity.Registry;

import java.util.List;
import java.util.Optional;

public interface RegistryRepository {

    Registry save(Registry registry);

    Optional<Registry> findByDocumentId(Long documentId);

    boolean existsByDocumentId(Long documentId);

    List<Registry> findAllByDocumentId(Long documentId);
}