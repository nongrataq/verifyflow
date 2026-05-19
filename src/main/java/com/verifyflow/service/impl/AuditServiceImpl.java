package com.verifyflow.service.impl;

import com.verifyflow.mongo.AuditEvent;
import com.verifyflow.mongo.AuditEventRepository;
import com.verifyflow.service.AuditService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Collections;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditServiceImpl implements AuditService {

    private final AuditEventRepository repository;

    @Override
    public void record(String action, Long userId, String username, String details) {
        try {
            AuditEvent event = AuditEvent.builder()
                    .action(action)
                    .userId(userId)
                    .username(username)
                    .details(details)
                    .createdAt(Instant.now())
                    .build();
            repository.save(event);
        } catch (Exception e) {
            log.warn("Не удалось записать событие аудита '{}' для пользователя {}: {}", action, username, e.getMessage());
        }
    }

    @Override
    public List<AuditEvent> recent(int limit) {
        try {
            return repository.findAllByOrderByCreatedAtDesc(PageRequest.of(0, limit));
        } catch (Exception e) {
            log.warn("Не удалось прочитать журнал аудита: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    @Override
    public List<AuditEvent> forUser(Long userId) {
        try {
            return repository.findByUserIdOrderByCreatedAtDesc(userId);
        } catch (Exception e) {
            log.warn("Не удалось прочитать журнал аудита для пользователя {}: {}", userId, e.getMessage());
            return Collections.emptyList();
        }
    }
}
