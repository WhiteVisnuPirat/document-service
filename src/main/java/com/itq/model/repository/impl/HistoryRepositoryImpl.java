package com.itq.model.repository.impl;

import com.itq.model.entity.History;
import com.itq.model.repository.HistoryRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
public class HistoryRepositoryImpl implements HistoryRepository {

    @PersistenceContext
    private EntityManager em;

    @Override
    public List<History> findByDocumentIdOrderByTimestampAsc(Long documentId) {
        return em.createQuery(
                        "SELECT h FROM History h WHERE h.document.id = :documentId ORDER BY h.timestamp ASC",
                        History.class)
                .setParameter("documentId", documentId)
                .getResultList();
    }

    @Override
    @Transactional
    public void deleteByDocumentId(Long documentId) {
        em.createQuery("DELETE FROM History h WHERE h.document.id = :documentId")
                .setParameter("documentId", documentId)
                .executeUpdate();
    }
}
