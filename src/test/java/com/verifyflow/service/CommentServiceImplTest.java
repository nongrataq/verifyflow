package com.verifyflow.service;

import com.verifyflow.entity.Comment;
import com.verifyflow.entity.Submission;
import com.verifyflow.entity.User;
import com.verifyflow.exception.BusinessException;
import com.verifyflow.exception.ResourceNotFoundException;
import com.verifyflow.repository.CommentRepository;
import com.verifyflow.repository.SubmissionRepository;
import com.verifyflow.repository.UserRepository;
import com.verifyflow.service.impl.CommentServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CommentServiceImplTest {

    @Mock CommentRepository commentRepository;
    @Mock SubmissionRepository submissionRepository;
    @Mock UserRepository userRepository;

    @InjectMocks CommentServiceImpl service;

    @Test
    void add_blankContent_throws() {
        assertThatThrownBy(() -> service.add(1L, 2L, "   "))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("пустым");

        assertThatThrownBy(() -> service.add(1L, 2L, null))
                .isInstanceOf(BusinessException.class);

        verify(commentRepository, never()).save(any());
    }

    @Test
    void add_submissionNotFound_throws() {
        when(submissionRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.add(1L, 2L, "норм комментарий"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void add_authorNotFound_throws() {
        when(submissionRepository.findById(1L)).thenReturn(Optional.of(new Submission()));
        when(userRepository.findById(2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.add(1L, 2L, "норм комментарий"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void add_success() {
        Submission s = Submission.builder().id(1L).build();
        User author = User.builder().id(2L).build();
        when(submissionRepository.findById(1L)).thenReturn(Optional.of(s));
        when(userRepository.findById(2L)).thenReturn(Optional.of(author));
        when(commentRepository.save(any(Comment.class))).thenAnswer(i -> i.getArgument(0));

        Comment c = service.add(1L, 2L, "хорошая работа");

        assertThat(c.getContent()).isEqualTo("хорошая работа");
        assertThat(c.getSubmission()).isSameAs(s);
        assertThat(c.getAuthor()).isSameAs(author);
        verify(commentRepository).save(any(Comment.class));
    }

    @Test
    void delete_notFound_throws() {
        when(commentRepository.findById(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(5L, 2L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void delete_foreignComment_throws() {
        Comment c = Comment.builder().id(5L).author(User.builder().id(99L).build()).build();
        when(commentRepository.findById(5L)).thenReturn(Optional.of(c));

        assertThatThrownBy(() -> service.delete(5L, 2L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("только свои");

        verify(commentRepository, never()).delete(any());
    }

    @Test
    void delete_ownComment_deletes() {
        Comment c = Comment.builder().id(5L).author(User.builder().id(2L).build()).build();
        when(commentRepository.findById(5L)).thenReturn(Optional.of(c));

        service.delete(5L, 2L);

        verify(commentRepository).delete(c);
    }
}
