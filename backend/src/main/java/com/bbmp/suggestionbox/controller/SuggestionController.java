package com.bbmp.suggestionbox.controller;

import com.bbmp.suggestionbox.dto.ApiResponse;
import com.bbmp.suggestionbox.dto.SuggestionDtos;
import com.bbmp.suggestionbox.entity.Category;
import com.bbmp.suggestionbox.entity.Subcategory;
import com.bbmp.suggestionbox.entity.Suggestion;
import com.bbmp.suggestionbox.entity.User;
import com.bbmp.suggestionbox.entity.Ward;
import com.bbmp.suggestionbox.exception.ResourceNotFoundException;
import com.bbmp.suggestionbox.exception.UnauthorizedException;
import com.bbmp.suggestionbox.repository.CategoryRepository;
import com.bbmp.suggestionbox.repository.SubcategoryRepository;
import com.bbmp.suggestionbox.repository.SuggestionRepository;
import com.bbmp.suggestionbox.repository.WardRepository;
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
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/suggestions")
public class SuggestionController {

    @Autowired
    private SuggestionService suggestionService;

    @Autowired
    private SuggestionRepository suggestionRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private SubcategoryRepository subcategoryRepository;

    @Autowired
    private WardRepository wardRepository;

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<SuggestionDtos.SuggestionResponse>> createSuggestion(
            @Valid @RequestBody SuggestionDtos.CreateSuggestionRequest request,
            @AuthenticationPrincipal UserPrincipal currentUser,
            HttpServletRequest servletRequest) {

        String ipAddress = servletRequest.getRemoteAddr();
        SuggestionDtos.SuggestionResponse response = suggestionService.createSuggestion(request, currentUser.getId(), ipAddress);
        return ResponseEntity.ok(ApiResponse.success("Suggestion registered successfully! Your tracking ID is " + response.getTrackingId(), response));
    }

    @GetMapping("/track/{trackingId}")
    public ResponseEntity<ApiResponse<SuggestionDtos.SuggestionResponse>> trackSubmission(
            @PathVariable String trackingId,
            @AuthenticationPrincipal UserPrincipal currentUser) {

        Suggestion s = suggestionRepository.findByTrackingId(trackingId)
                .orElseThrow(() -> new ResourceNotFoundException("Submission not found with tracking ID: " + trackingId));

        boolean isStaff = currentUser != null && (currentUser.getRole() == User.Role.ADMIN ||
                currentUser.getRole() == User.Role.SUPER_ADMIN ||
                currentUser.getRole() == User.Role.DEPARTMENT_OFFICER);

        boolean isOwner = currentUser != null && s.getCitizen().getId().equals(currentUser.getId());

        // Private submission protection
        if (s.getPrivacyLevel() == Suggestion.PrivacyLevel.PRIVATE && !isStaff && !isOwner) {
            throw new UnauthorizedException("This submission is private and can only be viewed by the submitting citizen or BBMP officials.");
        }

        SuggestionDtos.SuggestionResponse response = suggestionService.getByTrackingId(trackingId, isStaff || isOwner);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<SuggestionDtos.SuggestionResponse>> getById(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal currentUser) {

        Suggestion s = suggestionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Submission not found with id: " + id));

        boolean isStaff = currentUser.getRole() == User.Role.ADMIN ||
                currentUser.getRole() == User.Role.SUPER_ADMIN ||
                currentUser.getRole() == User.Role.DEPARTMENT_OFFICER;

        boolean isOwner = s.getCitizen().getId().equals(currentUser.getId());

        if (!isStaff && !isOwner) {
            throw new UnauthorizedException("Access Denied: You do not have permission to view this complaint.");
        }

        SuggestionDtos.SuggestionResponse response = suggestionService.getById(id, isStaff || isOwner);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * Privacy-safe public feed returning coarse location DTO with functional category, ward, and status filters.
     */
    @GetMapping("/public")
    public ResponseEntity<ApiResponse<Page<SuggestionDtos.PublicSuggestionResponse>>> getPublicFeed(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Integer wardNumber,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {

        Sort sort = sortDir.equalsIgnoreCase("asc") ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<SuggestionDtos.PublicSuggestionResponse> result = suggestionService.getPublicSuggestions(categoryId, wardNumber, status, pageable);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @GetMapping("/categories")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getCategories() {
        List<Category> list = categoryRepository.findAll();
        List<Map<String, Object>> response = list.stream().map(c -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", c.getId());
            map.put("code", c.getCode());
            map.put("name", c.getName());
            map.put("description", c.getDescription());
            map.put("iconName", c.getIconName());
            List<Subcategory> subcats = subcategoryRepository.findByCategoryId(c.getId());
            map.put("subcategories", subcats.stream().map(s -> {
                Map<String, Object> subMap = new HashMap<>();
                subMap.put("id", s.getId());
                subMap.put("name", s.getName());
                subMap.put("roadClassification", s.getRoadClassification());
                subMap.put("priorityLevel", s.getPriorityLevel().name());
                subMap.put("defaultDepartmentName", s.getDefaultDepartment() != null ? s.getDefaultDepartment().getName() : null);
                return subMap;
            }).toList());
            return map;
        }).toList();

        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/wards")
    public ResponseEntity<ApiResponse<List<Ward>>> getWards() {
        List<Ward> list = wardRepository.findAll();
        return ResponseEntity.ok(ApiResponse.success(list));
    }
}
