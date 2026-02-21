package com.itq.model.repository.impl;

import com.itq.model.entity.Registry;
import com.itq.model.repository.RegistryRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
public class RegistryRepositoryImpl implements RegistryRepository {

    @PersistenceContext
    private EntityManager em;

    @Override
    @Transactional
    public Registry save(Registry registry) {
        if (registry.getId() == null) {
            em.persist(registry);
            return registry;
        } else {
            return em.merge(registry);
        }
    }

    @Override
    public Optional<Registry> findByDocumentId(Long documentId) {
        List<Registry> results = em.createQuery(
                        "SELECT r FROM Registry r WHERE r.documentId = :documentId", Registry.class)
                .setParameter("documentId", documentId)
                .getResultList();
        return results.stream().findFirst();
    }

    @Override
    public boolean existsByDocumentId(Long documentId) {
        Long count = em.createQuery(
                        "SELECT COUNT(r) FROM Registry r WHERE r.documentId = :documentId", Long.class)
                .setParameter("documentId", documentId)
                .getSingleResult();
        return count > 0;
    }

    @Override
    public List<Registry> findAllByDocumentId(Long documentId) {
        return em.createQuery(
                        "SELECT r FROM Registry r WHERE r.documentId = :documentId ORDER BY r.approvedAt DESC",
                        Registry.class)
                .setParameter("documentId", documentId)
                .getResultList();
    }
}