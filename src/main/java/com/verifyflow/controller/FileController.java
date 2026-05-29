package com.verifyflow.controller;

import com.verifyflow.entity.Attachment;
import com.verifyflow.repository.AttachmentRepository;
import com.verifyflow.exception.ResourceNotFoundException;
import com.verifyflow.security.CustomUserDetails;
import com.verifyflow.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Controller
@RequiredArgsConstructor
public class FileController {

    private final AttachmentRepository attachmentRepository;
    private final FileStorageService storage;

    @GetMapping("/files/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<Resource> download(@PathVariable Long id,
                                             @AuthenticationPrincipal CustomUserDetails principal) {
        Attachment att = attachmentRepository.findByIdWithOwner(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Attachment", id));

        Long ownerId = att.getSubmission().getStudent().getId();
        boolean isOwner = principal != null && principal.getId().equals(ownerId);
        boolean isPrivileged = principal != null
                && (principal.getUser().hasRole("ROLE_TEACHER") || principal.getUser().hasRole("ROLE_ADMIN"));
        if (!isOwner && !isPrivileged) {
            return ResponseEntity.status(403).build();
        }

        Resource res = storage.load(att.getStoredFilename());
        String filename = URLEncoder.encode(att.getOriginalFilename(), StandardCharsets.UTF_8).replace("+", "%20");
        String contentType = att.getContentType() != null ? att.getContentType() : MediaType.APPLICATION_OCTET_STREAM_VALUE;

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + filename)
                .header(HttpHeaders.CONTENT_TYPE, contentType)
                .body(res);
    }
}
