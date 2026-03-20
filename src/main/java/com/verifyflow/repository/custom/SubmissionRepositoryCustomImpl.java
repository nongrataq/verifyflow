package com.verifyflow.repository.custom;

import com.verifyflow.entity.Submission;
import com.verifyflow.entity.Task;
import com.verifyflow.entity.User;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Repository
public class SubmissionRepositoryCustomImpl implements SubmissionRepositoryCustom {

    @PersistenceContext
    private EntityManager em;

    @Override
    public Page<Submission> searchSubmissions(Long taskId, Long studentId, Long teacherId,
                                              Submission.Status status,
                                              LocalDateTime from, LocalDateTime to,
                                              Pageable pageable) {
        CriteriaBuilder cb = em.getCriteriaBuilder();

        // основной запрос
        CriteriaQuery<Submission> cq = cb.createQuery(Submission.class);
        Root<Submission> root = cq.from(Submission.class);
        Join<Submission, Task> task = root.join("task");
        Join<Submission, User> student = root.join("student");

        List<Predicate> preds = buildPredicates(cb, root, task, taskId, studentId, teacherId, status, from, to);
        if (!preds.isEmpty()) cq.where(cb.and(preds.toArray(new Predicate[0])));

        // сортировка
        List<Order> orders = new ArrayList<>();
        if (pageable.getSort().isSorted()) {
            for (Sort.Order so : pageable.getSort()) {
                Path<Object> p = root.get(so.getProperty());
                orders.add(so.isAscending() ? cb.asc(p) : cb.desc(p));
            }
        } else {
            orders.add(cb.desc(root.get("submittedAt")));
        }
        cq.orderBy(orders);

        List<Submission> content = em.createQuery(cq)
                .setFirstResult((int) pageable.getOffset())
                .setMaxResults(pageable.getPageSize())
                .getResultList();

        // подсчёт total
        CriteriaQuery<Long> count = cb.createQuery(Long.class);
        Root<Submission> countRoot = count.from(Submission.class);
        Join<Submission, Task> countTask = countRoot.join("task");
        countRoot.join("student");
        List<Predicate> countPreds = buildPredicates(cb, countRoot, countTask, taskId, studentId, teacherId, status, from, to);
        count.select(cb.count(countRoot));
        if (!countPreds.isEmpty()) count.where(cb.and(countPreds.toArray(new Predicate[0])));
        long total = em.createQuery(count).getSingleResult();

        return new PageImpl<>(content, pageable, total);
    }

    private List<Predicate> buildPredicates(CriteriaBuilder cb, Root<Submission> root,
                                            Join<Submission, Task> task,
                                            Long taskId, Long studentId, Long teacherId,
                                            Submission.Status status,
                                            LocalDateTime from, LocalDateTime to) {
        List<Predicate> preds = new ArrayList<>();
        if (taskId != null)    preds.add(cb.equal(task.get("id"), taskId));
        if (studentId != null) preds.add(cb.equal(root.get("student").get("id"), studentId));
        if (teacherId != null) preds.add(cb.equal(task.get("author").get("id"), teacherId));
        if (status != null)    preds.add(cb.equal(root.get("status"), status));
        if (from != null)      preds.add(cb.greaterThanOrEqualTo(root.get("submittedAt"), from));
        if (to != null)        preds.add(cb.lessThanOrEqualTo(root.get("submittedAt"), to));
        return preds;
    }
}
