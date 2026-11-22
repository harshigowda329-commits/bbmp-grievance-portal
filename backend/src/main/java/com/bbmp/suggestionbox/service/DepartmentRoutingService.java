package com.bbmp.suggestionbox.service;

import com.bbmp.suggestionbox.entity.*;
import com.bbmp.suggestionbox.exception.ResourceNotFoundException;
import com.bbmp.suggestionbox.repository.DepartmentAssignmentRepository;
import com.bbmp.suggestionbox.repository.DepartmentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DepartmentRoutingService {

    private static final Logger logger = LoggerFactory.getLogger(DepartmentRoutingService.class);

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private DepartmentAssignmentRepository departmentAssignmentRepository;

    /**
     * Automatic Department Routing:
     * Analyzes Category, Subcategory, and Ward to assign the appropriate Municipal Department.
     */
    @Transactional
    public Department autoRouteDepartment(Suggestion suggestion, Subcategory subcategory) {
        Department targetDept = subcategory.getDefaultDepartment();

        // Fallback safety check if subcategory default department isn't set
        if (targetDept == null) {
            targetDept = departmentRepository.findByCode("DEPT_ROADS")
                    .orElseGet(() -> departmentRepository.findAll().stream().findFirst()
                            .orElseThrow(() -> new ResourceNotFoundException("No active department found in system.")));
        }

        DepartmentAssignment assignment = new DepartmentAssignment();
        assignment.setSuggestion(suggestion);
        assignment.setFromDepartment(null);
        assignment.setToDepartment(targetDept);
        assignment.setAssignedByUser(null); // Auto-routed by system engine
        assignment.setAssignmentType(DepartmentAssignment.AssignmentType.AUTO_ROUTED);
        assignment.setAssignmentReason("Auto-routed by system rules based on Category '" +
                suggestion.getCategory().getName() + "' and Subcategory '" + subcategory.getName() + "'.");

        departmentAssignmentRepository.save(assignment);
        logger.info("Suggestion {} auto-routed to Department {}", suggestion.getTrackingId(), targetDept.getName());

        return targetDept;
    }

    /**
     * Manual Reassignment by Official or Admin
     */
    @Transactional
    public void reassignDepartment(Suggestion suggestion, Long newDepartmentId, User assignedByUser, String reason) {
        Department targetDept = departmentRepository.findById(newDepartmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Target department not found with id: " + newDepartmentId));

        Department previousDept = suggestion.getCurrentDepartment();

        DepartmentAssignment assignment = new DepartmentAssignment();
        assignment.setSuggestion(suggestion);
        assignment.setFromDepartment(previousDept);
        assignment.setToDepartment(targetDept);
        assignment.setAssignedByUser(assignedByUser);
        assignment.setAssignmentType(DepartmentAssignment.AssignmentType.MANUAL_REASSIGNED);
        assignment.setAssignmentReason(reason != null && !reason.isBlank() ? reason : "Reassigned by " + assignedByUser.getFullName());

        departmentAssignmentRepository.save(assignment);
        suggestion.setCurrentDepartment(targetDept);
        suggestion.setCurrentStatus(Suggestion.Status.ASSIGNED);

        logger.info("Suggestion {} manually reassigned from {} to {} by {}",
                suggestion.getTrackingId(),
                previousDept != null ? previousDept.getName() : "None",
                targetDept.getName(),
                assignedByUser.getFullName());
    }
}
