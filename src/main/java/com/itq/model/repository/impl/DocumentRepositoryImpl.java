package com.itq.model.repository.impl;

import com.itq.model.entity.Document;
import com.itq.model.entity.DocumentStatus;
import com.itq.model.repository.DocumentRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class DocumentRepositoryImpl implements DocumentRepository {

    @PersistenceContext
    private EntityManager em;

    @Override
    @Transactional
    public Document save(Document document) {
        if (document.getId() == null) {
            em.persist(document);
            return document;
        } else {
            return em.merge(document);
        }
    }

    @Override
    public Optional<Document> findById(Long id) {
        return Optional.ofNullable(em.find(Document.class, id));
    }

    @Override
    public Optional<Document> findByIdWithHistory(Long id) {
        TypedQuery<Document> query = em.createQuery(
                "SELECT DISTINCT d FROM Document d LEFT JOIN FETCH d.history WHERE d.id = :id",
                Document.class);
        query.setParameter("id", id);
        return query.getResultStream().findFirst();
    }

    @Override
    public Optional<Document> findByIdWithLock(Long id) {
        return Optional.ofNullable(em.find(Document.class, id, LockModeType.PESSIMISTIC_WRITE));
    }

    @Override
    public List<Document> findAll() {
        return em.createQuery("SELECT d FROM Document d ORDER BY d.createdAt DESC", Document.class)
                .getResultList();
    }

    @Override
    public List<Document> findAllWithHistoryByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return em.createQuery(
                        "SELECT DISTINCT d FROM Document d LEFT JOIN FETCH d.history WHERE d.id IN :ids",
                        Document.class)
                .setParameter("ids", ids)
                .getResultList();
    }

    @Override
    public Page<Document> findAllWithHistoryByIds(List<Long> ids, Pageable pageable) {
        if (ids == null || ids.isEmpty()) {
            return new PageImpl<>(List.of(), pageable, 0);
        }

        String jpql = "SELECT DISTINCT d FROM Document d LEFT JOIN FETCH d.history WHERE d.id IN :ids";

        if (pageable.getSort().isSorted()) {
            Sort.Order order = pageable.getSort().iterator().next();
            jpql += " ORDER BY d." + order.getProperty() + " " + order.getDirection().name();
        }

        TypedQuery<Document> query = em.createQuery(jpql, Document.class);
        query.setParameter("ids", ids);
        query.setFirstResult((int) pageable.getOffset());
        query.setMaxResults(pageable.getPageSize());

        TypedQuery<Long> countQuery = em.createQuery(
                "SELECT COUNT(d) FROM Document d WHERE d.id IN :ids", Long.class);
        countQuery.setParameter("ids", ids);

        List<Document> documents = query.getResultList();
        Long total = countQuery.getSingleResult();

        return new PageImpl<>(documents, pageable, total);
    }

    @Override
    public List<Document> findByStatusWithLock(DocumentStatus status, Pageable pageable) {
        return em.createQuery(
                        "SELECT d FROM Document d WHERE d.status = :status ORDER BY d.createdAt",
                        Document.class)
                .setParameter("status", status)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .setFirstResult((int) pageable.getOffset())
                .setMaxResults(pageable.getPageSize())
                .getResultList();
    }

    @Override
    public List<Document> searchByFilters(DocumentStatus status, String author,
                                          LocalDateTime fromDate, LocalDateTime toDate) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<Document> cq = cb.createQuery(Document.class);
        Root<Document> root = cq.from(Document.class);
        root.fetch("history", JoinType.LEFT);
        cq.select(root).distinct(true);

        List<Predicate> predicates = buildPredicates(cb, root, status, author, fromDate, toDate);

        if (!predicates.isEmpty()) {
            cq.where(predicates.toArray(new Predicate[0]));
        }

        cq.orderBy(cb.desc(root.get("createdAt")));

        return em.createQuery(cq).getResultList();
    }

    @Override
    public Page<Document> searchByFilters(DocumentStatus status, String author,
                                          LocalDateTime fromDate, LocalDateTime toDate,
                                          Pageable pageable) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<Document> cq = cb.createQuery(Document.class);
        Root<Document> root = cq.from(Document.class);

        List<Predicate> predicates = buildPredicates(cb, root, status, author, fromDate, toDate);

        if (!predicates.isEmpty()) {
            cq.where(predicates.toArray(new Predicate[0]));
        }

        if (pageable.getSort().isSorted()) {
            List<jakarta.persistence.criteria.Order> orders = new ArrayList<>();
            pageable.getSort().forEach(order -> {
                if (order.isAscending()) {
                    orders.add(cb.asc(root.get(order.getProperty())));
                } else {
                    orders.add(cb.desc(root.get(order.getProperty())));
                }
            });
            cq.orderBy(orders);
        }

        TypedQuery<Document> query = em.createQuery(cq);
        query.setFirstResult((int) pageable.getOffset());
        query.setMaxResults(pageable.getPageSize());

        CriteriaQuery<Long> countQuery = cb.createQuery(Long.class);
        Root<Document> countRoot = countQuery.from(Document.class);
        countQuery.select(cb.count(countRoot));

        List<Predicate> countPredicates = buildPredicates(cb, countRoot, status, author, fromDate, toDate);
        if (!countPredicates.isEmpty()) {
            countQuery.where(countPredicates.toArray(new Predicate[0]));
        }

        Long total = em.createQuery(countQuery).getSingleResult();
        List<Document> documents = query.getResultList();

        return new PageImpl<>(documents, pageable, total);
    }

    private List<Predicate> buildPredicates(CriteriaBuilder cb, Root<?> root,
                                            DocumentStatus status, String author,
                                            LocalDateTime fromDate, LocalDateTime toDate) {
        List<Predicate> predicates = new ArrayList<>();

        if (status != null) {
            predicates.add(cb.equal(root.get("status"), status));
        }
        if (author != null && !author.isEmpty()) {
            predicates.add(cb.like(cb.lower(root.get("author")),
                    "%" + author.toLowerCase() + "%"));
        }
        if (fromDate != null) {
            predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), fromDate));
        }
        if (toDate != null) {
            predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), toDate));
        }

        return predicates;
    }

    @Override
    public boolean existsById(Long id) {
        Long count = em.createQuery("SELECT COUNT(d) FROM Document d WHERE d.id = :id", Long.class)
                .setParameter("id", id)
                .getSingleResult();
        return count > 0;
    }

    @Override
    @Transactional
    public void deleteAll() {
        em.createQuery("DELETE FROM Registry").executeUpdate();
        em.createQuery("DELETE FROM History").executeUpdate();
        em.createQuery("DELETE FROM Document").executeUpdate();
    }
}