package com.verifyflow.service.impl;

import com.verifyflow.entity.Group;
import com.verifyflow.entity.Subject;
import com.verifyflow.repository.GroupRepository;
import com.verifyflow.repository.SubjectRepository;
import com.verifyflow.service.ReferenceDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class ReferenceDataServiceImpl implements ReferenceDataService {

    private final SubjectRepository subjectRepository;
    private final GroupRepository groupRepository;

    @Override
    @Transactional(readOnly = true)
    @Cacheable("subjects")
    public List<Subject> allSubjects() {
        return subjectRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable("groups")
    public List<Group> allGroups() {
        return groupRepository.findAll();
    }

    @Override
    @CacheEvict(value = "subjects", allEntries = true)
    public Subject createSubject(String name, String code, String description) {
        Subject s = Subject.builder().name(name).code(code).description(description).build();
        return subjectRepository.save(s);
    }

    @Override
    @CacheEvict(value = "groups", allEntries = true)
    public Group createGroup(String name, String description, Integer year) {
        Group g = Group.builder().name(name).description(description).academicYear(year).build();
        return groupRepository.save(g);
    }
}
