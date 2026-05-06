package com.verifyflow.service;

import com.verifyflow.entity.Group;
import com.verifyflow.entity.Subject;
import com.verifyflow.repository.GroupRepository;
import com.verifyflow.repository.SubjectRepository;
import com.verifyflow.service.impl.ReferenceDataServiceImpl;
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
class ReferenceDataServiceImplTest {

    @Mock SubjectRepository subjectRepository;
    @Mock GroupRepository groupRepository;

    @InjectMocks ReferenceDataServiceImpl service;

    @Test
    void allSubjects_delegatesToRepository() {
        List<Subject> list = List.of(Subject.builder().id(1L).build());
        when(subjectRepository.findAll()).thenReturn(list);

        assertThat(service.allSubjects()).isEqualTo(list);
    }

    @Test
    void allGroups_delegatesToRepository() {
        List<Group> list = List.of(Group.builder().id(1L).build());
        when(groupRepository.findAll()).thenReturn(list);

        assertThat(service.allGroups()).isEqualTo(list);
    }

    @Test
    void createSubject_buildsAndSaves() {
        when(subjectRepository.save(any(Subject.class))).thenAnswer(i -> i.getArgument(0));

        Subject result = service.createSubject("Базы данных", "DB-101", "описание");

        ArgumentCaptor<Subject> captor = ArgumentCaptor.forClass(Subject.class);
        verify(subjectRepository).save(captor.capture());
        assertThat(captor.getValue().getName()).isEqualTo("Базы данных");
        assertThat(captor.getValue().getCode()).isEqualTo("DB-101");
        assertThat(captor.getValue().getDescription()).isEqualTo("описание");
        assertThat(result).isNotNull();
    }

    @Test
    void createGroup_buildsAndSaves() {
        when(groupRepository.save(any(Group.class))).thenAnswer(i -> i.getArgument(0));

        Group result = service.createGroup("11-405", "группа", 2026);

        ArgumentCaptor<Group> captor = ArgumentCaptor.forClass(Group.class);
        verify(groupRepository).save(captor.capture());
        assertThat(captor.getValue().getName()).isEqualTo("11-405");
        assertThat(captor.getValue().getAcademicYear()).isEqualTo(2026);
        assertThat(result).isNotNull();
    }
}
