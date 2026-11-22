package com.bbmp.suggestionbox.controller;

import com.bbmp.suggestionbox.dto.AdminDtos;
import com.bbmp.suggestionbox.dto.ApiResponse;
import com.bbmp.suggestionbox.entity.*;
import com.bbmp.suggestionbox.repository.*;
import com.bbmp.suggestionbox.service.AuditLogService;
import com.bbmp.suggestionbox.service.ReportingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasAnyRole('DEPARTMENT_OFFICER', 'ADMIN', 'SUPER_ADMIN')")
public class AdminController {

    @Autowired
    private ReportingService reportingService;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private SubcategoryRepository subcategoryRepository;

    @Autowired
    private WardRepository wardRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AuditLogService auditLogService;

    @GetMapping("/dashboard")
    public ResponseEntity<ApiResponse<AdminDtos.DashboardStatsDto>> getDashboardStats() {
        AdminDtos.DashboardStatsDto stats = reportingService.getDashboardStats();
        return ResponseEntity.ok(ApiResponse.success(stats));
    }

    @GetMapping("/reports")
    public ResponseEntity<ApiResponse<AdminDtos.DashboardStatsDto>> getReports() {
        AdminDtos.DashboardStatsDto stats = reportingService.getDashboardStats();
        return ResponseEntity.ok(ApiResponse.success(stats));
    }

    @GetMapping("/reports/export-csv")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<byte[]> exportCsv() {
        byte[] csvData = reportingService.generateSubmissionsCsv();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=BBMP_Grievances_Report.csv")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csvData);
    }

    // Departments Management
    @GetMapping("/departments")
    public ResponseEntity<ApiResponse<List<Department>>> getDepartments() {
        return ResponseEntity.ok(ApiResponse.success(departmentRepository.findAll()));
    }

    @PostMapping("/departments")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<Department>> createDepartment(@RequestBody AdminDtos.CreateDepartmentRequest req) {
        Department dept = new Department(req.getCode(), req.getName(), req.getDescription());
        dept.setContactEmail(req.getContactEmail());
        dept.setContactPhone(req.getContactPhone());
        dept.setNodalOfficerName(req.getNodalOfficerName());
        Department saved = departmentRepository.save(dept);
        return ResponseEntity.ok(ApiResponse.success("Department created successfully", saved));
    }

    // Categories Management
    @GetMapping("/categories")
    public ResponseEntity<ApiResponse<List<Category>>> getCategories() {
        return ResponseEntity.ok(ApiResponse.success(categoryRepository.findAll()));
    }

    @PostMapping("/categories")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<Category>> createCategory(@RequestBody AdminDtos.CreateCategoryRequest req) {
        Category cat = new Category(req.getCode(), req.getName(), req.getDescription());
        if (req.getIconName() != null) cat.setIconName(req.getIconName());
        Category saved = categoryRepository.save(cat);
        return ResponseEntity.ok(ApiResponse.success("Category created successfully", saved));
    }

    // Wards Management
    @GetMapping("/wards")
    public ResponseEntity<ApiResponse<List<Ward>>> getWards() {
        return ResponseEntity.ok(ApiResponse.success(wardRepository.findAll()));
    }

    @PostMapping("/wards")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<Ward>> createWard(@RequestBody AdminDtos.CreateWardRequest req) {
        Ward ward = new Ward(req.getWardNumber(), req.getWardName(), req.getZoneName(), req.getPincode());
        ward.setOfficeAddress(req.getOfficeAddress());
        Ward saved = wardRepository.save(ward);
        return ResponseEntity.ok(ApiResponse.success("Ward added successfully", saved));
    }

    // Users Management - Returns secure UserSummaryDto with NO password hashes
    @GetMapping("/users")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<List<AdminDtos.UserSummaryDto>>> getUsers() {
        List<AdminDtos.UserSummaryDto> safeUsers = userRepository.findAll().stream().map(u -> {
            AdminDtos.UserSummaryDto dto = new AdminDtos.UserSummaryDto();
            dto.setId(u.getId());
            dto.setMobileNumber(u.getMobileNumber());
            dto.setFullName(u.getFullName());
            dto.setEmail(u.getEmail());
            dto.setRole(u.getRole() != null ? u.getRole().name() : null);
            dto.setLocality(u.getLocality());
            dto.setWardNumber(u.getWardNumber());
            dto.setIsActive(u.getIsActive());
            dto.setCreatedAt(u.getCreatedAt());
            return dto;
        }).collect(Collectors.toList());

        return ResponseEntity.ok(ApiResponse.success(safeUsers));
    }

    // Audit Logs
    @GetMapping("/audit-logs")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<Page<AuditLog>>> getAuditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<AuditLog> logs = auditLogService.getAuditLogs(pageable);
        return ResponseEntity.ok(ApiResponse.success(logs));
    }
}
