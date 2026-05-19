package com.verifyflow.service;

import com.verifyflow.mongo.AuditEvent;

import java.util.List;

public interface AuditService {

    void record(String action, Long userId, String username, String details);

    List<AuditEvent> recent(int limit);

    List<AuditEvent> forUser(Long userId);
}
