package com.bbmp.suggestionbox.service;

import com.bbmp.suggestionbox.entity.*;
import com.bbmp.suggestionbox.repository.DepartmentAssignmentRepository;
import com.bbmp.suggestionbox.repository.DepartmentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class DepartmentRoutingServiceTest {

    @Mock
    private DepartmentRepository departmentRepository;

    @Mock
    private DepartmentAssignmentRepository departmentAssignmentRepository;

    @InjectMocks
    private DepartmentRoutingService departmentRoutingService;

    @Test
    void testAutoRouteDepartment_ToSubcategoryDefault() {
        Department roadsDept = new Department("DEPT_ROADS", "Roads & Infrastructure Department", "Roads maintenance");
        roadsDept.setId(1L);

        Category category = new Category("CAT_ROADS", "Roads", "Roads category");
        Subcategory subcategory = new Subcategory();
        subcategory.setName("Potholes");
        subcategory.setDefaultDepartment(roadsDept);

        Suggestion suggestion = new Suggestion();
        suggestion.setTrackingId("BBMP-2026-000101");
        suggestion.setCategory(category);

        Department assigned = departmentRoutingService.autoRouteDepartment(suggestion, subcategory);

        assertNotNull(assigned);
        assertEquals("DEPT_ROADS", assigned.getCode());
        verify(departmentAssignmentRepository, times(1)).save(any(DepartmentAssignment.class));
    }
}
