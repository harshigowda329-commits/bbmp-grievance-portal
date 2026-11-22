package com.bbmp.suggestionbox.controller;

import com.bbmp.suggestionbox.dto.ApiResponse;
import com.bbmp.suggestionbox.dto.OfficialDtos;
import com.bbmp.suggestionbox.dto.SuggestionDtos;
import com.bbmp.suggestionbox.entity.AdminUser;
import com.bbmp.suggestionbox.entity.Suggestion;
import com.bbmp.suggestionbox.entity.User;
import com.bbmp.suggestionbox.exception.ResourceNotFoundException;
import com.bbmp.suggestionbox.exception.UnauthorizedException;
import com.bbmp.suggestionbox.repository.AdminUserRepository;
import com.bbmp.suggestionbox.repository.SuggestionRepository;
import com.bbmp.suggestionbox.repository.UserRepository;
import com.bbmp.suggestionbox.security.UserPrincipal;
import com.bbmp.suggestionbox.service.SuggestionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/official")
@PreAuthorize("hasAnyRole('DEPARTMENT_OFFICER', 'ADMIN', 'SUPER_ADMIN')")
public class OfficialController {

    @Autowired
    private SuggestionService suggestionService;

    @Autowired
    private SuggestionRepository suggestionRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AdminUserRepository adminUserRepository;

    private Long getOfficerDepartmentId(Long userId) {
        Optional<AdminUser> adminUser = adminUserRepository.findByUserId(userId);
        if (adminUser.isPresent() && adminUser.get().getDepartment() != null) {
            return adminUser.get().getDepartment().getId();
        }
        return null;
    }

    private void checkOfficerDepartmentAccess(Long suggestionId, UserPrincipal currentUser) {
        if (currentUser.getRole() == User.Role.DEPARTMENT_OFFICER) {
            Long officerDeptId = getOfficerDepartmentId(currentUser.getId());
            Suggestion s = suggestionRepository.findById(suggestionId)
                    .orElseThrow(() -> new ResourceNotFoundException("Grievance not found with ID: " + suggestionId));
            if (s.getCurrentDepartment() == null || !s.getCurrentDepartment().getId().equals(officerDeptId)) {
                throw new UnauthorizedException("Access Denied: You do not have permission to view or manage complaints outside your assigned department.");
            }
        }
    }

    @GetMapping("/suggestions")
    public ResponseEntity<ApiResponse<Page<SuggestionDtos.SuggestionResponse>>> getOfficialSuggestions(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {

        Sort sort = sortDir.equalsIgnoreCase("asc") ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, size, sort);

        // Strict role boundary: Department Officer can NEVER view other departments' queues
        Long effectiveDeptId = departmentId;
        if (currentUser.getRole() == User.Role.DEPARTMENT_OFFICER) {
            effectiveDeptId = getOfficerDepartmentId(currentUser.getId());
            if (effectiveDeptId == null) {
                return ResponseEntity.ok(ApiResponse.success(Page.empty(pageable)));
            }
        }

        Page<SuggestionDtos.SuggestionResponse> result;
        if (effectiveDeptId != null) {
            result = suggestionService.getDepartmentSuggestions(effectiveDeptId, pageable);
        } else {
            result = suggestionService.getAllSuggestions(pageable);
        }

        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @GetMapping("/suggestions/{id}")
    public ResponseEntity<ApiResponse<SuggestionDtos.SuggestionResponse>> getSuggestionDetails(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal currentUser) {

        checkOfficerDepartmentAccess(id, currentUser);
        SuggestionDtos.SuggestionResponse response = suggestionService.getById(id, true);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PutMapping("/suggestions/{id}/status")
    public ResponseEntity<ApiResponse<SuggestionDtos.SuggestionResponse>> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody OfficialDtos.UpdateStatusRequest request,
            @AuthenticationPrincipal UserPrincipal currentUser,
            HttpServletRequest servletRequest) {

        checkOfficerDepartmentAccess(id, currentUser);
        User officer = userRepository.findById(currentUser.getId()).orElseThrow();
        String ip = servletRequest.getRemoteAddr();

        SuggestionDtos.SuggestionResponse response = suggestionService.updateStatus(id, request, officer, ip);
        return ResponseEntity.ok(ApiResponse.success("Status updated to " + request.getNewStatus(), response));
    }

    @PostMapping("/suggestions/{id}/response")
    public ResponseEntity<ApiResponse<Void>> addOfficialResponse(
            @PathVariable Long id,
            @Valid @RequestBody OfficialDtos.AddOfficialResponseRequest request,
            @AuthenticationPrincipal UserPrincipal currentUser,
            HttpServletRequest servletRequest) {

        checkOfficerDepartmentAccess(id, currentUser);
        User officer = userRepository.findById(currentUser.getId()).orElseThrow();
        String ip = servletRequest.getRemoteAddr();

        suggestionService.addOfficialResponse(id, request, officer, ip);
        return ResponseEntity.ok(ApiResponse.success("Response added and citizen notified.", null));
    }

    @PostMapping("/suggestions/{id}/assign")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<SuggestionDtos.SuggestionResponse>> reassignDepartment(
            @PathVariable Long id,
            @Valid @RequestBody OfficialDtos.AssignDepartmentRequest request,
            @AuthenticationPrincipal UserPrincipal currentUser,
            HttpServletRequest servletRequest) {

        User officer = userRepository.findById(currentUser.getId()).orElseThrow();
        String ip = servletRequest.getRemoteAddr();

        SuggestionDtos.SuggestionResponse response = suggestionService.reassignDepartment(
                id, request.getDepartmentId(), officer, request.getReason(), ip);

        return ResponseEntity.ok(ApiResponse.success("Department reassigned successfully.", response));
    }

    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getOfficialStats(
            @AuthenticationPrincipal UserPrincipal currentUser) {

        Map<String, Object> stats = new HashMap<>();
        stats.put("officerName", currentUser.getUsername());
        stats.put("role", currentUser.getRole().name());
        stats.put("departmentId", getOfficerDepartmentId(currentUser.getId()));

        return ResponseEntity.ok(ApiResponse.success(stats));
    }
}
