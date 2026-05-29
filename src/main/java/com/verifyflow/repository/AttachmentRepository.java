package com.verifyflow.repository;

import com.verifyflow.entity.Attachment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AttachmentRepository extends JpaRepository<Attachment, Long> {
    List<Attachment> findBySubmissionId(Long submissionId);

    @Query("""
           SELECT a FROM Attachment a
             JOIN FETCH a.submission s
             JOIN FETCH s.student
            WHERE a.id = :id
           """)
    Optional<Attachment> findByIdWithOwner(@Param("id") Long id);
}
