package com.verifyflow.service;

import com.verifyflow.entity.Group;
import com.verifyflow.entity.Subject;

import java.util.List;

public interface ReferenceDataService {
    List<Subject> allSubjects();
    List<Group> allGroups();
    Subject createSubject(String name, String code, String description);
    Group createGroup(String name, String description, Integer year);
}
