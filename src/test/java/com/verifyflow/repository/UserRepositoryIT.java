package com.verifyflow.repository;

import com.verifyflow.dto.StudentErrorStatsDto;
import com.verifyflow.entity.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import com.verifyflow.repository.custom.UserRepositoryCustomImpl;
import com.verifyflow.repository.custom.SubmissionRepositoryCustomImpl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase
@ActiveProfiles("test")
@Import({UserRepositoryCustomImpl.class, SubmissionRepositoryCustomImpl.class})
class UserRepositoryIT {

    @Autowired UserRepository userRepository;
    @Autowired RoleRepository roleRepository;
    @Autowired GroupRepository groupRepository;
    @Autowired TaskRepository taskRepository;
    @Autowired SubjectRepository subjectRepository;
    @Autowired SubmissionRepository submissionRepository;
    @Autowired CheckResultRepository checkResultRepository;

    @Test
    void criteriaQuery_findsStudentsAboveThreshold() {
        // Сохраняем справочники
        Role studentRole = roleRepository.save(Role.builder().name(Role.ROLE_STUDENT).build());
        Role teacherRole = roleRepository.save(Role.builder().name(Role.ROLE_TEACHER).build());
        Group group = groupRepository.save(Group.builder().name("ИВТ-99").build());
        Subject subject = subjectRepository.save(Subject.builder().name("Тест").code("T1").build());

        User teacher = userRepository.save(User.builder()
                .username("t1").email("t@t").passwordHash("x").enabled(true)
                .roles(Set.of(teacherRole)).build());

        User grumpy = userRepository.save(User.builder()
                .username("grumpy").email("g@g").passwordHash("x")
                .firstName("Пётр").lastName("Ошибкин")
                .enabled(true).group(group).roles(Set.of(studentRole)).build());

        User clean = userRepository.save(User.builder()
                .username("clean").email("c@c").passwordHash("x")
                .firstName("Мария").lastName("Грамотная")
                .enabled(true).group(group).roles(Set.of(studentRole)).build());

        Task task = taskRepository.save(Task.builder()
                .title("T").subject(subject).author(teacher).maxScore(100).build());

        // grumpy — 2 работы со средним 100 орфо-ошибок
        saveSubmission(task, grumpy, 100, 120);
        saveSubmission(task, grumpy, 100, 110);
        // clean — 5 орфо-ошибок
        saveSubmission(task, clean, 5, 7);

        List<StudentErrorStatsDto> high = userRepository.findStudentsWithAvgSpellingErrorsAbove(50);

        assertThat(high).hasSize(1);
        assertThat(high.get(0).getUsername()).isEqualTo("grumpy");
        assertThat(high.get(0).getAvgSpellingErrors()).isEqualTo(100.0);
        assertThat(high.get(0).getSubmissionCount()).isEqualTo(2);
        assertThat(high.get(0).getGroupName()).isEqualTo("ИВТ-99");
    }

    private void saveSubmission(Task task, User student, int spelling, int total) {
        Submission s = Submission.builder()
                .task(task).student(student)
                .status(Submission.Status.SUBMITTED)
                .submittedAt(LocalDateTime.now())
                .build();
        Submission saved = submissionRepository.save(s);

        CheckResult cr = CheckResult.builder()
                .submission(saved)
                .totalErrors(total)
                .spellingErrors(spelling)
                .grammarErrors(0).styleErrors(0)
                .textLength(1000).language("ru-RU").details("[]")
                .build();
        checkResultRepository.save(cr);
    }
}
