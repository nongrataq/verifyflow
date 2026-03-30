package com.verifyflow.service;

import com.verifyflow.dto.CommentDto;
import com.verifyflow.entity.Comment;

import java.util.List;

public interface CommentService {
    Comment add(Long submissionId, Long authorId, String content);
    List<Comment> findBySubmission(Long submissionId);
    CommentDto toDto(Comment c);
    void delete(Long id, Long requesterId);
}
