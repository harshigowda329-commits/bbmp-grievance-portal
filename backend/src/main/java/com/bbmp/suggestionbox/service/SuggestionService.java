package com.bbmp.suggestionbox.service;

import com.bbmp.suggestionbox.dto.OfficialDtos;
import com.bbmp.suggestionbox.dto.SuggestionDtos;
import com.bbmp.suggestionbox.entity.*;
import com.bbmp.suggestionbox.exception.BadRequestException;
import com.bbmp.suggestionbox.exception.ResourceNotFoundException;
import com.bbmp.suggestionbox.repository.*;
import com.bbmp.suggestionbox.util.TrackingIdGenerator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class SuggestionService {

    @Autowired
    private SuggestionRepository suggestionRepository;

    @Autowired
    private SuggestionLocationRepository suggestionLocationRepository;

    @Autowired
    private SuggestionImageRepository suggestionImageRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private SubcategoryRepository subcategoryRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private DepartmentRoutingService departmentRoutingService;

    @Autowired
    private StatusHistoryRepository statusHistoryRepository;

    @Autowired
    private OfficialResponseRepository officialResponseRepository;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private AuditLogService auditLogService;

    @Transactional
    public SuggestionDtos.SuggestionResponse createSuggestion(SuggestionDtos.CreateSuggestionRequest request, Long citizenId, String ipAddress) {
        User citizen = userRepository.findById(citizenId)
                .orElseThrow(() -> new ResourceNotFoundException("Citizen not found"));

        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with ID: " + request.getCategoryId()));

        Subcategory subcategory = subcategoryRepository.findById(request.getSubcategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Subcategory not found with ID: " + request.getSubcategoryId()));

        Suggestion suggestion = new Suggestion();
        suggestion.setTrackingId(TrackingIdGenerator.generate());
        suggestion.setSubmissionType(request.getSubmissionType() != null ? request.getSubmissionType() : Suggestion.SubmissionType.CIVIC_COMPLAINT);
        suggestion.setTitle(request.getTitle().trim());
        suggestion.setDescription(request.getDescription().trim());
        suggestion.setCategory(category);
        suggestion.setSubcategory(subcategory);
        suggestion.setCitizen(citizen);
        suggestion.setIsAnonymous(Boolean.TRUE.equals(request.getIsAnonymous()));
        suggestion.setPrivacyLevel(request.getPrivacyLevel() != null ? request.getPrivacyLevel() : Suggestion.PrivacyLevel.PUBLIC);
        suggestion.setCurrentStatus(Suggestion.Status.SUBMITTED);

        // Derive priority based on subcategory priority level
        suggestion.setPriority(Suggestion.Priority.valueOf(subcategory.getPriorityLevel().name()));

        Suggestion savedSuggestion = suggestionRepository.save(suggestion);

        // Save Location
        SuggestionLocation location = new SuggestionLocation();
        location.setSuggestion(savedSuggestion);
        location.setLatitude(request.getLatitude());
        location.setLongitude(request.getLongitude());
        location.setLocality(request.getLocality().trim());
        location.setWardNumber(request.getWardNumber());
        location.setStreet(request.getStreet() != null ? request.getStreet().trim() : null);
        location.setLandmark(request.getLandmark() != null ? request.getLandmark().trim() : null);
        location.setAddressText(request.getAddressText());
        if (request.getLocationSource() != null) {
            try {
                location.setSource(SuggestionLocation.LocationSource.valueOf(request.getLocationSource()));
            } catch (Exception ignored) {}
        }
        suggestionLocationRepository.save(location);
        savedSuggestion.setLocation(location);

        // Auto-route department based on category and subcategory
        Department assignedDept = departmentRoutingService.autoRouteDepartment(savedSuggestion, subcategory);
        savedSuggestion.setCurrentDepartment(assignedDept);
        savedSuggestion.setCurrentStatus(Suggestion.Status.ASSIGNED);
        savedSuggestion = suggestionRepository.save(savedSuggestion);

        // Record Initial Status History
        StatusHistory history = new StatusHistory();
        history.setSuggestion(savedSuggestion);
        history.setPreviousStatus(null);
        history.setNewStatus("SUBMITTED");
        history.setChangedByUser(citizen);
        history.setPublicRemark("Grievance registered with BBMP central portal.");
        statusHistoryRepository.save(history);

        StatusHistory routeHistory = new StatusHistory();
        routeHistory.setSuggestion(savedSuggestion);
        routeHistory.setPreviousStatus("SUBMITTED");
        routeHistory.setNewStatus("ASSIGNED");
        routeHistory.setChangedByUser(null);
        routeHistory.setPublicRemark("Automatically routed to " + assignedDept.getName() + " for field verification.");
        statusHistoryRepository.save(routeHistory);

        // Send In-app & SMS Notification to Citizen
        notificationService.sendNotification(
                citizen,
                savedSuggestion.getId(),
                "Grievance Registered - " + savedSuggestion.getTrackingId(),
                "Your grievance has been registered with Tracking ID: " +
                        savedSuggestion.getTrackingId() + " and routed to " + assignedDept.getName() + ".",
                Notification.Channel.IN_APP
        );

        auditLogService.logAction(citizen, "CREATE_SUGGESTION", "Suggestion", savedSuggestion.getTrackingId(),
                "Submitted grievance in Ward " + request.getWardNumber(), ipAddress);

        return mapToResponse(savedSuggestion, false);
    }

    public SuggestionDtos.SuggestionResponse getByTrackingId(String trackingId, boolean isStaffView) {
        Suggestion suggestion = suggestionRepository.findByTrackingId(trackingId)
                .orElseThrow(() -> new ResourceNotFoundException("Submission not found with tracking ID: " + trackingId));
        return mapToResponse(suggestion, isStaffView);
    }

    public SuggestionDtos.SuggestionResponse getById(Long id, boolean isStaffView) {
        Suggestion suggestion = suggestionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Submission not found with id: " + id));
        return mapToResponse(suggestion, isStaffView);
    }

    public List<SuggestionDtos.SuggestionResponse> getCitizenSubmissions(Long citizenId) {
        List<Suggestion> list = suggestionRepository.findByCitizenIdOrderByCreatedAtDesc(citizenId);
        return list.stream().map(s -> mapToResponse(s, false)).collect(Collectors.toList());
    }

    /**
     * Privacy-safe public feed with fully functional filters for category, ward, and status.
     */
    public Page<SuggestionDtos.PublicSuggestionResponse> getPublicSuggestions(
            Long categoryId, Integer wardNumber, String statusStr, Pageable pageable) {

        Suggestion.Status status = null;
        if (statusStr != null && !statusStr.isBlank()) {
            try {
                status = Suggestion.Status.valueOf(statusStr.toUpperCase());
            } catch (IllegalArgumentException ignored) {}
        }

        Page<Suggestion> page = suggestionRepository.findPublicWithFilters(
                List.of(Suggestion.PrivacyLevel.PUBLIC, Suggestion.PrivacyLevel.ANONYMOUS_PUBLIC),
                categoryId, wardNumber, status, pageable);

        return page.map(this::mapToPublicResponse);
    }

    public Page<SuggestionDtos.SuggestionResponse> getDepartmentSuggestions(Long departmentId, Pageable pageable) {
        Page<Suggestion> page = suggestionRepository.findByCurrentDepartmentId(departmentId, pageable);
        return page.map(s -> mapToResponse(s, true));
    }

    public Page<SuggestionDtos.SuggestionResponse> getAllSuggestions(Pageable pageable) {
        Page<Suggestion> page = suggestionRepository.findAll(pageable);
        return page.map(s -> mapToResponse(s, true));
    }

    /**
     * Validates status lifecycle transitions according to BBMP civic redressal workflow.
     */
    public void validateStatusTransition(Suggestion.Status current, Suggestion.Status target) {
        if (current == target) return;
        boolean valid = switch (current) {
            case SUBMITTED -> target == Suggestion.Status.UNDER_REVIEW || target == Suggestion.Status.ASSIGNED || target == Suggestion.Status.REJECTED;
            case UNDER_REVIEW -> target == Suggestion.Status.ASSIGNED || target == Suggestion.Status.IN_PROGRESS || target == Suggestion.Status.REJECTED;
            case ASSIGNED -> target == Suggestion.Status.IN_PROGRESS || target == Suggestion.Status.UNDER_REVIEW || target == Suggestion.Status.REJECTED;
            case IN_PROGRESS -> target == Suggestion.Status.RESOLVED || target == Suggestion.Status.UNDER_REVIEW || target == Suggestion.Status.REJECTED;
            case RESOLVED -> target == Suggestion.Status.REOPENED;
            case REJECTED -> target == Suggestion.Status.REOPENED;
            case REOPENED -> target == Suggestion.Status.UNDER_REVIEW || target == Suggestion.Status.ASSIGNED || target == Suggestion.Status.IN_PROGRESS;
        };
        if (!valid) {
            throw new BadRequestException("Invalid status transition from " + current + " to " + target);
        }
    }

    @Transactional
    public SuggestionDtos.SuggestionResponse updateStatus(
            Long suggestionId, OfficialDtos.UpdateStatusRequest request, User officer, String ipAddress) {

        Suggestion suggestion = suggestionRepository.findById(suggestionId)
                .orElseThrow(() -> new ResourceNotFoundException("Suggestion not found with ID: " + suggestionId));

        Suggestion.Status previousStatus = suggestion.getCurrentStatus();
        Suggestion.Status newStatus = request.getNewStatus();

        // Enforce valid status transition lifecycle
        validateStatusTransition(previousStatus, newStatus);

        suggestion.setCurrentStatus(newStatus);
        if (newStatus == Suggestion.Status.RESOLVED) {
            suggestion.setResolvedAt(LocalDateTime.now());
        }

        suggestionRepository.save(suggestion);

        // Record Status History
        StatusHistory history = new StatusHistory();
        history.setSuggestion(suggestion);
        history.setPreviousStatus(previousStatus.name());
        history.setNewStatus(newStatus.name());
        history.setChangedByUser(officer);
        history.setPublicRemark(request.getPublicRemark());
        history.setInternalRemark(request.getInternalRemark());
        statusHistoryRepository.save(history);

        // Notify Citizen
        String publicStatusLabel = getPublicStatusLabel(newStatus.name());
        String msg = "Your grievance " + suggestion.getTrackingId() + " status is now " + publicStatusLabel + ".";
        if (request.getPublicRemark() != null && !request.getPublicRemark().isBlank()) {
            msg += " Remark: " + request.getPublicRemark();
        }

        notificationService.sendNotification(
                suggestion.getCitizen(),
                suggestion.getId(),
                "Status Updated: " + suggestion.getTrackingId(),
                msg,
                Notification.Channel.IN_APP
        );

        auditLogService.logAction(officer, "UPDATE_STATUS", "Suggestion", suggestion.getTrackingId(),
                "Status changed from " + previousStatus + " to " + newStatus, ipAddress);

        return mapToResponse(suggestion, true);
    }

    /**
     * Reassigns department, records assignment audit, updates timeline, and notifies citizen.
     */
    @Transactional
    public SuggestionDtos.SuggestionResponse reassignDepartment(
            Long suggestionId, Long newDepartmentId, User officer, String reason, String ipAddress) {

        Suggestion suggestion = suggestionRepository.findById(suggestionId)
                .orElseThrow(() -> new ResourceNotFoundException("Suggestion not found with ID: " + suggestionId));

        Department previousDept = suggestion.getCurrentDepartment();
        Department targetDept = departmentRepository.findById(newDepartmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Target department not found with ID: " + newDepartmentId));

        if (previousDept != null && previousDept.getId().equals(targetDept.getId())) {
            throw new BadRequestException("Suggestion is already assigned to " + targetDept.getName());
        }

        departmentRoutingService.reassignDepartment(suggestion, newDepartmentId, officer, reason);
        suggestion = suggestionRepository.save(suggestion);

        // Record Timeline entry
        StatusHistory history = new StatusHistory();
        history.setSuggestion(suggestion);
        history.setPreviousStatus(suggestion.getCurrentStatus().name());
        history.setNewStatus("ASSIGNED");
        history.setChangedByUser(officer);
        history.setPublicRemark("Reassigned to " + targetDept.getName() + " for field action.");
        history.setInternalRemark(reason != null && !reason.isBlank() ? reason : "Reassigned by " + officer.getFullName());
        statusHistoryRepository.save(history);

        // Send Notification to Citizen
        notificationService.sendNotification(
                suggestion.getCitizen(),
                suggestion.getId(),
                "Department Reassigned: " + suggestion.getTrackingId(),
                "Your grievance has been transferred to " + targetDept.getName() + ". " + (reason != null ? reason : ""),
                Notification.Channel.IN_APP
        );

        auditLogService.logAction(officer, "REASSIGN_DEPARTMENT", "Suggestion", suggestion.getTrackingId(),
                "Reassigned from " + (previousDept != null ? previousDept.getName() : "None") + " to " + targetDept.getName(), ipAddress);

        return mapToResponse(suggestion, true);
    }

    @Transactional
    public void addOfficialResponse(
            Long suggestionId, OfficialDtos.AddOfficialResponseRequest request, User officer, String ipAddress) {

        Suggestion suggestion = suggestionRepository.findById(suggestionId)
                .orElseThrow(() -> new ResourceNotFoundException("Suggestion not found"));

        OfficialResponse response = new OfficialResponse();
        response.setSuggestion(suggestion);
        response.setOfficer(officer);
        response.setResponseText(request.getResponseText());
        response.setIsPublic(request.getIsPublic() != null ? request.getIsPublic() : true);

        officialResponseRepository.save(response);

        if (response.getIsPublic()) {
            notificationService.sendNotification(
                    suggestion.getCitizen(),
                    suggestion.getId(),
                    "Official Response Added: " + suggestion.getTrackingId(),
                    "Official " + officer.getFullName() + " replied: " + request.getResponseText(),
                    Notification.Channel.IN_APP
            );
        }

        auditLogService.logAction(officer, "ADD_OFFICIAL_RESPONSE", "Suggestion", suggestion.getTrackingId(),
                "Response added by " + officer.getFullName(), ipAddress);
    }

    /**
     * Maps Suggestion to safe, coarse Public response (no street, landmark, coordinates, or EXIF GPS).
     */
    public SuggestionDtos.PublicSuggestionResponse mapToPublicResponse(Suggestion s) {
        SuggestionDtos.PublicSuggestionResponse dto = new SuggestionDtos.PublicSuggestionResponse();
        dto.setTrackingId(s.getTrackingId());
        dto.setSubmissionType(s.getSubmissionType().name());
        dto.setTitle(s.getTitle());
        dto.setDescription(s.getDescription());
        dto.setCategoryName(s.getCategory() != null ? s.getCategory().getName() : "");
        dto.setSubcategoryName(s.getSubcategory() != null ? s.getSubcategory().getName() : "");
        dto.setRoadClassification(s.getSubcategory() != null ? s.getSubcategory().getRoadClassification() : null);
        dto.setCurrentStatus(s.getCurrentStatus().name());
        dto.setPublicStatusLabel(getPublicStatusLabel(s.getCurrentStatus().name()));
        dto.setPriority(s.getPriority().name());
        dto.setDepartmentName(s.getCurrentDepartment() != null ? s.getCurrentDepartment().getName() : "Pending Assignment");
        dto.setCitizenName("Concerned Citizen"); // Privacy mask
        dto.setCreatedAt(s.getCreatedAt());
        dto.setResolvedAt(s.getResolvedAt());

        // Safe Coarse Location: Locality and Ward only
        if (s.getLocation() != null) {
            dto.setLocality(s.getLocation().getLocality());
            dto.setWardNumber(s.getLocation().getWardNumber());
        }

        // Public responses only
        List<OfficialResponse> responses = officialResponseRepository.findBySuggestionIdAndIsPublicTrueOrderByCreatedAtDesc(s.getId());
        List<SuggestionDtos.OfficialResponseDto> responseDtos = responses.stream().map(r -> {
            SuggestionDtos.OfficialResponseDto rDto = new SuggestionDtos.OfficialResponseDto();
            rDto.setId(r.getId());
            rDto.setOfficerName(r.getOfficer().getFullName());
            rDto.setResponseText(r.getResponseText());
            rDto.setCreatedAt(r.getCreatedAt());
            return rDto;
        }).collect(Collectors.toList());
        dto.setOfficialResponses(responseDtos);

        // Timeline (Public entries only)
        List<StatusHistory> histories = statusHistoryRepository.findBySuggestionIdOrderByCreatedAtAsc(s.getId());
        List<SuggestionDtos.StatusTimelineItem> timeline = histories.stream().map(h -> {
            SuggestionDtos.StatusTimelineItem item = new SuggestionDtos.StatusTimelineItem();
            item.setStatus(h.getNewStatus());
            item.setPublicLabel(getPublicStatusLabel(h.getNewStatus()));
            item.setChangedBy(h.getChangedByUser() != null ? h.getChangedByUser().getFullName() : "System Engine");
            item.setPublicRemark(h.getPublicRemark());
            item.setInternalRemark(null); // Never leak internal remarks publicly
            item.setTimestamp(h.getCreatedAt());
            return item;
        }).collect(Collectors.toList());
        dto.setTimeline(timeline);

        return dto;
    }

    public SuggestionDtos.SuggestionResponse mapToResponse(Suggestion s, boolean isStaffView) {
        SuggestionDtos.SuggestionResponse dto = new SuggestionDtos.SuggestionResponse();
        dto.setId(s.getId());
        dto.setTrackingId(s.getTrackingId());
        dto.setSubmissionType(s.getSubmissionType().name());
        dto.setTitle(s.getTitle());
        dto.setDescription(s.getDescription());
        dto.setCategoryName(s.getCategory() != null ? s.getCategory().getName() : "");
        dto.setSubcategoryName(s.getSubcategory() != null ? s.getSubcategory().getName() : "");
        dto.setRoadClassification(s.getSubcategory() != null ? s.getSubcategory().getRoadClassification() : null);
        dto.setCurrentStatus(s.getCurrentStatus().name());
        dto.setPublicStatusLabel(getPublicStatusLabel(s.getCurrentStatus().name()));
        dto.setPriority(s.getPriority().name());
        dto.setDepartmentName(s.getCurrentDepartment() != null ? s.getCurrentDepartment().getName() : "Pending Assignment");
        dto.setAssignedOfficerName(s.getAssignedOfficer() != null ? s.getAssignedOfficer().getFullName() : null);
        dto.setAnonymous(s.getIsAnonymous());
        dto.setPrivacyLevel(s.getPrivacyLevel().name());
        dto.setCreatedAt(s.getCreatedAt());
        dto.setResolvedAt(s.getResolvedAt());

        // Privacy control: mask citizen name for non-staff or anonymous
        if (s.getIsAnonymous() || !isStaffView) {
            dto.setCitizenName("Concerned Citizen");
        } else {
            dto.setCitizenName(s.getCitizen() != null ? s.getCitizen().getFullName() : "Citizen");
        }

        // Location: coarse vs precise based on authorization
        if (s.getLocation() != null) {
            dto.setLocality(s.getLocation().getLocality());
            dto.setWardNumber(s.getLocation().getWardNumber());
            if (isStaffView) {
                dto.setStreet(s.getLocation().getStreet());
                dto.setLandmark(s.getLocation().getLandmark());
                dto.setLatitude(s.getLocation().getLatitude());
                dto.setLongitude(s.getLocation().getLongitude());
            }
        }

        // Images: Expose EXIF GPS coordinates only to authorized staff
        List<SuggestionImage> images = suggestionImageRepository.findBySuggestionId(s.getId());
        List<SuggestionDtos.ImageDto> imageDtos = images.stream().map(img -> {
            SuggestionDtos.ImageDto imgDto = new SuggestionDtos.ImageDto();
            imgDto.setId(img.getId());
            imgDto.setOriginalFileName(img.getOriginalFileName());
            imgDto.setStoredFileName(img.getStoredFileName());
            imgDto.setFileUrl(img.getFilePath());
            imgDto.setFileSizeBytes(img.getFileSizeBytes());
            if (isStaffView) {
                imgDto.setExifLatitude(img.getExifLatitude());
                imgDto.setExifLongitude(img.getExifLongitude());
                imgDto.setHasExifGps(img.getHasExifGps());
            }
            return imgDto;
        }).collect(Collectors.toList());
        dto.setImages(imageDtos);

        // Official Responses
        List<OfficialResponse> responses = isStaffView ?
                officialResponseRepository.findBySuggestionIdOrderByCreatedAtDesc(s.getId()) :
                officialResponseRepository.findBySuggestionIdAndIsPublicTrueOrderByCreatedAtDesc(s.getId());

        List<SuggestionDtos.OfficialResponseDto> responseDtos = responses.stream().map(r -> {
            SuggestionDtos.OfficialResponseDto rDto = new SuggestionDtos.OfficialResponseDto();
            rDto.setId(r.getId());
            rDto.setOfficerName(r.getOfficer().getFullName());
            rDto.setResponseText(r.getResponseText());
            rDto.setCreatedAt(r.getCreatedAt());
            return rDto;
        }).collect(Collectors.toList());
        dto.setOfficialResponses(responseDtos);

        // Timeline
        List<StatusHistory> histories = statusHistoryRepository.findBySuggestionIdOrderByCreatedAtAsc(s.getId());
        List<SuggestionDtos.StatusTimelineItem> timeline = histories.stream().map(h -> {
            SuggestionDtos.StatusTimelineItem item = new SuggestionDtos.StatusTimelineItem();
            item.setStatus(h.getNewStatus());
            item.setPublicLabel(getPublicStatusLabel(h.getNewStatus()));
            item.setChangedBy(h.getChangedByUser() != null ? h.getChangedByUser().getFullName() : "System Engine");
            item.setPublicRemark(h.getPublicRemark());
            if (isStaffView) {
                item.setInternalRemark(h.getInternalRemark());
            }
            item.setTimestamp(h.getCreatedAt());
            return item;
        }).collect(Collectors.toList());
        dto.setTimeline(timeline);

        return dto;
    }

    public static String getPublicStatusLabel(String status) {
        if (status == null) return "Submitted";
        return switch (status) {
            case "SUBMITTED" -> "Submitted";
            case "UNDER_REVIEW" -> "Under Review";
            case "ASSIGNED" -> "Department Assigned";
            case "IN_PROGRESS" -> "In Progress";
            case "RESOLVED" -> "Resolved";
            case "REJECTED" -> "Closed";
            case "REOPENED" -> "Reopened";
            default -> status;
        };
    }
}
