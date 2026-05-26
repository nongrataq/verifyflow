package com.verifyflow.service;

import com.verifyflow.mongo.AuditEvent;
import com.verifyflow.mongo.AuditEventRepository;
import com.verifyflow.service.impl.AuditServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuditServiceImplTest {

    @Mock AuditEventRepository repository;

    @InjectMocks AuditServiceImpl service;

    @Test
    void record_savesEventWithAllFields() {
        when(repository.save(any(AuditEvent.class))).thenAnswer(i -> i.getArgument(0));

        service.record("LOGIN", 5L, "petr", "Успешный вход");

        ArgumentCaptor<AuditEvent> captor = ArgumentCaptor.forClass(AuditEvent.class);
        verify(repository).save(captor.capture());
        AuditEvent saved = captor.getValue();
        assertThat(saved.getAction()).isEqualTo("LOGIN");
        assertThat(saved.getUserId()).isEqualTo(5L);
        assertThat(saved.getUsername()).isEqualTo("petr");
        assertThat(saved.getDetails()).isEqualTo("Успешный вход");
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    @Test
    void record_whenMongoFails_doesNotThrow() {
        when(repository.save(any(AuditEvent.class))).thenThrow(new RuntimeException("mongo down"));

        assertThatCode(() -> service.record("LOGIN", 1L, "user", "x"))
                .doesNotThrowAnyException();
    }

    @Test
    void recent_returnsEventsFromRepository() {
        List<AuditEvent> events = List.of(AuditEvent.builder().action("LOGIN").build());
        when(repository.findAllByOrderByCreatedAtDesc(any())).thenReturn(events);

        assertThat(service.recent(10)).isEqualTo(events);
    }

    @Test
    void recent_whenMongoFails_returnsEmptyList() {
        when(repository.findAllByOrderByCreatedAtDesc(any())).thenThrow(new RuntimeException("mongo down"));

        assertThat(service.recent(10)).isEmpty();
    }

    @Test
    void forUser_returnsEventsFromRepository() {
        List<AuditEvent> events = List.of(AuditEvent.builder().userId(3L).build());
        when(repository.findByUserIdOrderByCreatedAtDesc(3L)).thenReturn(events);

        assertThat(service.forUser(3L)).isEqualTo(events);
    }

    @Test
    void forUser_whenMongoFails_returnsEmptyList() {
        when(repository.findByUserIdOrderByCreatedAtDesc(any())).thenThrow(new RuntimeException("down"));

        assertThat(service.forUser(1L)).isEmpty();
    }
}
