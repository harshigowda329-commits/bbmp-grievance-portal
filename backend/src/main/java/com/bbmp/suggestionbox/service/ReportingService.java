package com.bbmp.suggestionbox.service;

import com.bbmp.suggestionbox.dto.AdminDtos;
import com.bbmp.suggestionbox.entity.Suggestion;
import com.bbmp.suggestionbox.repository.SuggestionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class ReportingService {

    @Autowired
    private SuggestionRepository suggestionRepository;

    public AdminDtos.DashboardStatsDto getDashboardStats() {
        AdminDtos.DashboardStatsDto dto = new AdminDtos.DashboardStatsDto();
        dto.setTotalSubmissions(suggestionRepository.count());
        dto.setSubmittedCount(suggestionRepository.countByCurrentStatus(Suggestion.Status.SUBMITTED));
        dto.setUnderReviewCount(suggestionRepository.countByCurrentStatus(Suggestion.Status.UNDER_REVIEW));
        dto.setAssignedCount(suggestionRepository.countByCurrentStatus(Suggestion.Status.ASSIGNED));
        dto.setInProgressCount(suggestionRepository.countByCurrentStatus(Suggestion.Status.IN_PROGRESS));
        dto.setResolvedCount(suggestionRepository.countByCurrentStatus(Suggestion.Status.RESOLVED));
        dto.setRejectedCount(suggestionRepository.countByCurrentStatus(Suggestion.Status.REJECTED));

        // High priority count
        List<Suggestion> all = suggestionRepository.findAll();
        long highPriCount = all.stream().filter(s ->
                s.getPriority() == Suggestion.Priority.HIGH || s.getPriority() == Suggestion.Priority.EMERGENCY).count();
        dto.setHighPriorityCount(highPriCount);

        // Group by Category
        Map<String, Long> categoryMap = new HashMap<>();
        List<Object[]> catRows = suggestionRepository.countGroupByCategory();
        for (Object[] row : catRows) {
            categoryMap.put(String.valueOf(row[0]), (Long) row[1]);
        }
        dto.setCategoryWiseCount(categoryMap);

        // Group by Department
        Map<String, Long> deptMap = new HashMap<>();
        List<Object[]> deptRows = suggestionRepository.countGroupByDepartment();
        for (Object[] row : deptRows) {
            deptMap.put(String.valueOf(row[0]), (Long) row[1]);
        }
        dto.setDepartmentWiseCount(deptMap);

        // Group by Ward
        Map<String, Long> wardMap = new HashMap<>();
        List<Object[]> wardRows = suggestionRepository.countGroupByWard();
        for (Object[] row : wardRows) {
            wardMap.put("Ward " + row[0], (Long) row[1]);
        }
        dto.setWardWiseCount(wardMap);

        return dto;
    }

    public byte[] generateSubmissionsCsv() {
        List<Suggestion> suggestions = suggestionRepository.findAll();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (PrintWriter writer = new PrintWriter(out, true, StandardCharsets.UTF_8)) {
            // Write CSV Header
            writer.println("Tracking ID,Submission Type,Title,Category,Subcategory,Ward,Locality,Status,Priority,Department,Submitted At,Resolved At");

            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

            for (Suggestion s : suggestions) {
                String ward = (s.getLocation() != null && s.getLocation().getWardNumber() != null) ?
                        String.valueOf(s.getLocation().getWardNumber()) : "N/A";
                String locality = (s.getLocation() != null && s.getLocation().getLocality() != null) ?
                        escapeCsv(s.getLocation().getLocality()) : "N/A";
                String dept = (s.getCurrentDepartment() != null) ? escapeCsv(s.getCurrentDepartment().getName()) : "Unassigned";
                String createdAt = s.getCreatedAt().format(formatter);
                String resolvedAt = (s.getResolvedAt() != null) ? s.getResolvedAt().format(formatter) : "Pending";

                writer.println(String.format("%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s",
                        s.getTrackingId(),
                        s.getSubmissionType(),
                        escapeCsv(s.getTitle()),
                        escapeCsv(s.getCategory().getName()),
                        escapeCsv(s.getSubcategory().getName()),
                        ward,
                        locality,
                        s.getCurrentStatus(),
                        s.getPriority(),
                        dept,
                        createdAt,
                        resolvedAt
                ));
            }
        }
        return out.toByteArray();
    }

    private String escapeCsv(String data) {
        if (data == null) return "";
        String escaped = data.replaceAll("\"", "\"\"");
        if (escaped.contains(",") || escaped.contains("\n") || escaped.contains("\"")) {
            escaped = "\"" + escaped + "\"";
        }
        return escaped;
    }
}
