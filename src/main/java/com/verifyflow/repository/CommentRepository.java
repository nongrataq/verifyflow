package com.verifyflow.repository;

import com.verifyflow.entity.Comment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CommentRepository extends JpaRepository<Comment, Long> {
    List<Comment> findBySubmissionIdOrderByCreatedAtAsc(Long submissionId);
}
