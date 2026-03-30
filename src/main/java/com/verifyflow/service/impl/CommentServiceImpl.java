package com.verifyflow.service.impl;

import com.verifyflow.dto.CommentDto;
import com.verifyflow.entity.Comment;
import com.verifyflow.entity.Submission;
import com.verifyflow.entity.User;
import com.verifyflow.exception.BusinessException;
import com.verifyflow.exception.ResourceNotFoundException;
import com.verifyflow.repository.CommentRepository;
import com.verifyflow.repository.SubmissionRepository;
import com.verifyflow.repository.UserRepository;
import com.verifyflow.service.CommentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class CommentServiceImpl implements CommentService {

    private final CommentRepository commentRepository;
    private final SubmissionRepository submissionRepository;
    private final UserRepository userRepository;

    @Override
    public Comment add(Long submissionId, Long authorId, String content) {
        if (content == null || content.isBlank()) {
            throw new BusinessException("Комментарий не может быть пустым");
        }
        Submission submission = submissionRepository.findById(submissionId)
                .orElseThrow(() -> ResourceNotFoundException.of("Submission", submissionId));
        User author = userRepository.findById(authorId)
                .orElseThrow(() -> ResourceNotFoundException.of("User", authorId));

        Comment c = Comment.builder()
                .submission(submission)
                .author(author)
                .content(content)
                .build();
        return commentRepository.save(c);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Comment> findBySubmission(Long submissionId) {
        return commentRepository.findBySubmissionIdOrderByCreatedAtAsc(submissionId);
    }

    @Override
    public CommentDto toDto(Comment c) {
        return CommentDto.builder()
                .id(c.getId())
                .submissionId(c.getSubmission().getId())
                .authorName(c.getAuthor().getFullName())
                .content(c.getContent())
                .createdAt(c.getCreatedAt())
                .build();
    }

    @Override
    public void delete(Long id, Long requesterId) {
        Comment c = commentRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Comment", id));
        if (!c.getAuthor().getId().equals(requesterId)) {
            throw new BusinessException("Можно удалять только свои комментарии");
        }
        commentRepository.delete(c);
    }
}
