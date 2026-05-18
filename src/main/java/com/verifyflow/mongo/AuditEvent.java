package com.verifyflow.mongo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Document(collection = "audit_log")
public class AuditEvent {

    private static final DateTimeFormatter FMT =
            DateTimeFormatter.ofPattern("dd.MM HH:mm:ss").withZone(ZoneId.systemDefault());

    @Id
    private String id;

    @Indexed
    private String action;

    @Indexed
    private Long userId;

    private String username;

    private String details;

    @Indexed
    private Instant createdAt;

    public String getCreatedAtText() {
        return createdAt != null ? FMT.format(createdAt) : "";
    }
}
