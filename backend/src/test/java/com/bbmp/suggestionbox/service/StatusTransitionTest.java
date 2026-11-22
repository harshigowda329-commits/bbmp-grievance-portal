package com.bbmp.suggestionbox.service;

import com.bbmp.suggestionbox.entity.Department;
import com.bbmp.suggestionbox.entity.Suggestion;
import com.bbmp.suggestionbox.entity.User;
import com.bbmp.suggestionbox.exception.BadRequestException;
import com.bbmp.suggestionbox.repository.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class StatusTransitionTest {

    @Mock
    private SuggestionRepository suggestionRepository;
    @Mock
    private SuggestionImageRepository suggestionImageRepository;
    @Mock
    private OfficialResponseRepository officialResponseRepository;
    @Mock
    private DepartmentRepository departmentRepository;
    @Mock
    private StatusHistoryRepository statusHistoryRepository;
    @Mock
    private DepartmentRoutingService departmentRoutingService;
    @Mock
    private NotificationService notificationService;
    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private SuggestionService suggestionService;

    @Test
    @DisplayName("Valid status transitions succeed")
    void testValidTransitions() {
        assertDoesNotThrow(() -> suggestionService.validateStatusTransition(Suggestion.Status.SUBMITTED, Suggestion.Status.UNDER_REVIEW));
        assertDoesNotThrow(() -> suggestionService.validateStatusTransition(Suggestion.Status.UNDER_REVIEW, Suggestion.Status.ASSIGNED));
        assertDoesNotThrow(() -> suggestionService.validateStatusTransition(Suggestion.Status.ASSIGNED, Suggestion.Status.IN_PROGRESS));
        assertDoesNotThrow(() -> suggestionService.validateStatusTransition(Suggestion.Status.IN_PROGRESS, Suggestion.Status.RESOLVED));
        assertDoesNotThrow(() -> suggestionService.validateStatusTransition(Suggestion.Status.RESOLVED, Suggestion.Status.REOPENED));
    }

    @Test
    @DisplayName("Invalid status transitions are rejected")
    void testInvalidTransitions_Rejected() {
        // Cannot jump directly from SUBMITTED to RESOLVED
        assertThrows(BadRequestException.class, () ->
                suggestionService.validateStatusTransition(Suggestion.Status.SUBMITTED, Suggestion.Status.RESOLVED));

        // Cannot move from RESOLVED back to UNDER_REVIEW directly
        assertThrows(BadRequestException.class, () ->
                suggestionService.validateStatusTransition(Suggestion.Status.RESOLVED, Suggestion.Status.UNDER_REVIEW));
    }

    @Test
    @DisplayName("Department reassignment updates assignment, logs audit, and creates history")
    void testDepartmentReassignment_Success() {
        Long suggestionId = 55L;
        User citizen = new User("9876543210", User.Role.CITIZEN);
        citizen.setId(10L);

        Department oldDept = new Department("DEPT_ROADS", "Roads Dept", "Roads");
        oldDept.setId(1L);

        Department newDept = new Department("DEPT_BWSSB", "Bangalore Water Supply", "Water");
        newDept.setId(2L);

        Suggestion suggestion = new Suggestion();
        suggestion.setId(suggestionId);
        suggestion.setTrackingId("BBMP-2026-000055");
        suggestion.setCurrentStatus(Suggestion.Status.ASSIGNED);
        suggestion.setCurrentDepartment(oldDept);
        suggestion.setCitizen(citizen);

        User adminOfficer = new User("admin@bbmp.gov.in", User.Role.ADMIN);
        adminOfficer.setId(1L);
        adminOfficer.setFullName("Admin Officer");

        when(suggestionRepository.findById(suggestionId)).thenReturn(Optional.of(suggestion));
        when(departmentRepository.findById(2L)).thenReturn(Optional.of(newDept));
        when(suggestionRepository.save(any(Suggestion.class))).thenAnswer(i -> i.getArgument(0));

        suggestionService.reassignDepartment(suggestionId, 2L, adminOfficer, "Pipe burst caused road collapse", "127.0.0.1");

        verify(departmentRoutingService, times(1)).reassignDepartment(eq(suggestion), eq(2L), eq(adminOfficer), anyString());
        verify(statusHistoryRepository, times(1)).save(any());
        verify(auditLogService, times(1)).logAction(eq(adminOfficer), eq("REASSIGN_DEPARTMENT"), eq("Suggestion"), eq("BBMP-2026-000055"), anyString(), eq("127.0.0.1"));
        verify(notificationService, times(1)).sendNotification(eq(citizen), eq(suggestionId), anyString(), anyString(), any());
    }

    @Test
    @DisplayName("Reassigning to the currently assigned department is rejected")
    void testDepartmentReassignment_SameDepartment_Rejected() {
        Long suggestionId = 55L;
        Department dept = new Department("DEPT_ROADS", "Roads Dept", "Roads");
        dept.setId(1L);

        Suggestion suggestion = new Suggestion();
        suggestion.setId(suggestionId);
        suggestion.setCurrentDepartment(dept);

        User officer = new User("admin@bbmp.gov.in", User.Role.ADMIN);

        when(suggestionRepository.findById(suggestionId)).thenReturn(Optional.of(suggestion));
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(dept));

        assertThrows(BadRequestException.class, () ->
                suggestionService.reassignDepartment(suggestionId, 1L, officer, "No change", "127.0.0.1"));
    }
}
