package com.verifyflow.mongo;

import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface AuditEventRepository extends MongoRepository<AuditEvent, String> {

    List<AuditEvent> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<AuditEvent> findByActionOrderByCreatedAtDesc(String action);

    List<AuditEvent> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
