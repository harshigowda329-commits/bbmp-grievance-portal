package com.bbmp.suggestionbox.repository;

import com.bbmp.suggestionbox.entity.DepartmentAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DepartmentAssignmentRepository extends JpaRepository<DepartmentAssignment, Long> {
    List<DepartmentAssignment> findBySuggestionIdOrderByAssignedAtDesc(Long suggestionId);
}
