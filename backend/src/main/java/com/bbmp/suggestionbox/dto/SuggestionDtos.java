package com.bbmp.suggestionbox.dto;

import com.bbmp.suggestionbox.entity.Suggestion;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class SuggestionDtos {

    public static class CreateSuggestionRequest {
        @NotNull(message = "Submission type is required")
        private Suggestion.SubmissionType submissionType = Suggestion.SubmissionType.CIVIC_COMPLAINT;

        @NotBlank(message = "Title is required")
        @Size(max = 150, message = "Title must not exceed 150 characters")
        private String title;

        @NotBlank(message = "Description is required")
        @Size(min = 3, max = 2000, message = "Description must be between 3 and 2000 characters")
        private String description;

        @NotNull(message = "Category is required")
        private Long categoryId;

        @NotNull(message = "Subcategory is required")
        private Long subcategoryId;

        @NotBlank(message = "Locality is required")
        private String locality;

        @NotNull(message = "Ward number is required")
        private Integer wardNumber;

        private String street;
        private String landmark;
        private String addressText;

        // GPS coordinates
        private BigDecimal latitude;
        private BigDecimal longitude;
        private String locationSource = "BROWSER_GPS"; // BROWSER_GPS, IMAGE_EXIF, MANUAL_PIN, ADDRESS_ENTRY

        private Boolean isAnonymous = false;
        private Suggestion.PrivacyLevel privacyLevel = Suggestion.PrivacyLevel.PUBLIC;

        public CreateSuggestionRequest() {}

        public Suggestion.SubmissionType getSubmissionType() { return submissionType; }
        public void setSubmissionType(Suggestion.SubmissionType submissionType) { this.submissionType = submissionType; }

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public Long getCategoryId() { return categoryId; }
        public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }

        public Long getSubcategoryId() { return subcategoryId; }
        public void setSubcategoryId(Long subcategoryId) { this.subcategoryId = subcategoryId; }

        public String getLocality() { return locality; }
        public void setLocality(String locality) { this.locality = locality; }

        public Integer getWardNumber() { return wardNumber; }
        public void setWardNumber(Integer wardNumber) { this.wardNumber = wardNumber; }

        public String getStreet() { return street; }
        public void setStreet(String street) { this.street = street; }

        public String getLandmark() { return landmark; }
        public void setLandmark(String landmark) { this.landmark = landmark; }

        public String getAddressText() { return addressText; }
        public void setAddressText(String addressText) { this.addressText = addressText; }

        public BigDecimal getLatitude() { return latitude; }
        public void setLatitude(BigDecimal latitude) { this.latitude = latitude; }

        public BigDecimal getLongitude() { return longitude; }
        public void setLongitude(BigDecimal longitude) { this.longitude = longitude; }

        public String getLocationSource() { return locationSource; }
        public void setLocationSource(String locationSource) { this.locationSource = locationSource; }

        public Boolean getIsAnonymous() { return isAnonymous; }
        public void setIsAnonymous(Boolean isAnonymous) { this.isAnonymous = isAnonymous; }

        public Suggestion.PrivacyLevel getPrivacyLevel() { return privacyLevel; }
        public void setPrivacyLevel(Suggestion.PrivacyLevel privacyLevel) { this.privacyLevel = privacyLevel; }
    }

    /**
     * Privacy-safe Coarse Public Grievance DTO.
     * Excludes precise street, landmark, coordinates, and raw photo metadata.
     */
    public static class PublicSuggestionResponse {
        private String trackingId;
        private String submissionType;
        private String title;
        private String description;
        private String categoryName;
        private String subcategoryName;
        private String roadClassification;
        private String currentStatus;
        private String publicStatusLabel;
        private String priority;
        private String departmentName;
        private String citizenName = "Concerned Citizen";
        private String locality; // Coarse location
        private Integer wardNumber; // Coarse location
        private LocalDateTime createdAt;
        private LocalDateTime resolvedAt;
        private List<StatusTimelineItem> timeline;
        private List<OfficialResponseDto> officialResponses;

        public PublicSuggestionResponse() {}

        public String getTrackingId() { return trackingId; }
        public void setTrackingId(String trackingId) { this.trackingId = trackingId; }

        public String getSubmissionType() { return submissionType; }
        public void setSubmissionType(String submissionType) { this.submissionType = submissionType; }

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public String getCategoryName() { return categoryName; }
        public void setCategoryName(String categoryName) { this.categoryName = categoryName; }

        public String getSubcategoryName() { return subcategoryName; }
        public void setSubcategoryName(String subcategoryName) { this.subcategoryName = subcategoryName; }

        public String getRoadClassification() { return roadClassification; }
        public void setRoadClassification(String roadClassification) { this.roadClassification = roadClassification; }

        public String getCurrentStatus() { return currentStatus; }
        public void setCurrentStatus(String currentStatus) { this.currentStatus = currentStatus; }

        public String getPublicStatusLabel() { return publicStatusLabel; }
        public void setPublicStatusLabel(String publicStatusLabel) { this.publicStatusLabel = publicStatusLabel; }

        public String getPriority() { return priority; }
        public void setPriority(String priority) { this.priority = priority; }

        public String getDepartmentName() { return departmentName; }
        public void setDepartmentName(String departmentName) { this.departmentName = departmentName; }

        public String getCitizenName() { return citizenName; }
        public void setCitizenName(String citizenName) { this.citizenName = citizenName; }

        public String getLocality() { return locality; }
        public void setLocality(String locality) { this.locality = locality; }

        public Integer getWardNumber() { return wardNumber; }
        public void setWardNumber(Integer wardNumber) { this.wardNumber = wardNumber; }

        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

        public LocalDateTime getResolvedAt() { return resolvedAt; }
        public void setResolvedAt(LocalDateTime resolvedAt) { this.resolvedAt = resolvedAt; }

        public List<StatusTimelineItem> getTimeline() { return timeline; }
        public void setTimeline(List<StatusTimelineItem> timeline) { this.timeline = timeline; }

        public List<OfficialResponseDto> getOfficialResponses() { return officialResponses; }
        public void setOfficialResponses(List<OfficialResponseDto> officialResponses) { this.officialResponses = officialResponses; }
    }

    /**
     * Detailed Internal & Authorized Response DTO for Owner Citizens, Officers, and Admins.
     */
    public static class SuggestionResponse {
        private Long id;
        private String trackingId;
        private String submissionType;
        private String title;
        private String description;
        private String categoryName;
        private String subcategoryName;
        private String roadClassification;
        private String currentStatus;
        private String publicStatusLabel;
        private String priority;
        private String departmentName;
        private String assignedOfficerName;
        private boolean anonymous;
        private String privacyLevel;
        private String citizenName;
        private String locality;
        private Integer wardNumber;
        private String street;
        private String landmark;
        private BigDecimal latitude;
        private BigDecimal longitude;
        private LocalDateTime createdAt;
        private LocalDateTime resolvedAt;
        private List<ImageDto> images;
        private List<OfficialResponseDto> officialResponses;
        private List<StatusTimelineItem> timeline;

        public SuggestionResponse() {}

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }

        public String getTrackingId() { return trackingId; }
        public void setTrackingId(String trackingId) { this.trackingId = trackingId; }

        public String getSubmissionType() { return submissionType; }
        public void setSubmissionType(String submissionType) { this.submissionType = submissionType; }

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public String getCategoryName() { return categoryName; }
        public void setCategoryName(String categoryName) { this.categoryName = categoryName; }

        public String getSubcategoryName() { return subcategoryName; }
        public void setSubcategoryName(String subcategoryName) { this.subcategoryName = subcategoryName; }

        public String getRoadClassification() { return roadClassification; }
        public void setRoadClassification(String roadClassification) { this.roadClassification = roadClassification; }

        public String getCurrentStatus() { return currentStatus; }
        public void setCurrentStatus(String currentStatus) { this.currentStatus = currentStatus; }

        public String getPublicStatusLabel() { return publicStatusLabel; }
        public void setPublicStatusLabel(String publicStatusLabel) { this.publicStatusLabel = publicStatusLabel; }

        public String getPriority() { return priority; }
        public void setPriority(String priority) { this.priority = priority; }

        public String getDepartmentName() { return departmentName; }
        public void setDepartmentName(String departmentName) { this.departmentName = departmentName; }

        public String getAssignedOfficerName() { return assignedOfficerName; }
        public void setAssignedOfficerName(String assignedOfficerName) { this.assignedOfficerName = assignedOfficerName; }

        public boolean isAnonymous() { return anonymous; }
        public void setAnonymous(boolean anonymous) { this.anonymous = anonymous; }

        public String getPrivacyLevel() { return privacyLevel; }
        public void setPrivacyLevel(String privacyLevel) { this.privacyLevel = privacyLevel; }

        public String getCitizenName() { return citizenName; }
        public void setCitizenName(String citizenName) { this.citizenName = citizenName; }

        public String getLocality() { return locality; }
        public void setLocality(String locality) { this.locality = locality; }

        public Integer getWardNumber() { return wardNumber; }
        public void setWardNumber(Integer wardNumber) { this.wardNumber = wardNumber; }

        public String getStreet() { return street; }
        public void setStreet(String street) { this.street = street; }

        public String getLandmark() { return landmark; }
        public void setLandmark(String landmark) { this.landmark = landmark; }

        public BigDecimal getLatitude() { return latitude; }
        public void setLatitude(BigDecimal latitude) { this.latitude = latitude; }

        public BigDecimal getLongitude() { return longitude; }
        public void setLongitude(BigDecimal longitude) { this.longitude = longitude; }

        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

        public LocalDateTime getResolvedAt() { return resolvedAt; }
        public void setResolvedAt(LocalDateTime resolvedAt) { this.resolvedAt = resolvedAt; }

        public List<ImageDto> getImages() { return images; }
        public void setImages(List<ImageDto> images) { this.images = images; }

        public List<OfficialResponseDto> getOfficialResponses() { return officialResponses; }
        public void setOfficialResponses(List<OfficialResponseDto> officialResponses) { this.officialResponses = officialResponses; }

        public List<StatusTimelineItem> getTimeline() { return timeline; }
        public void setTimeline(List<StatusTimelineItem> timeline) { this.timeline = timeline; }
    }

    public static class ImageDto {
        private Long id;
        private String originalFileName;
        private String storedFileName;
        private String fileUrl;
        private Long fileSizeBytes;
        private BigDecimal exifLatitude;
        private BigDecimal exifLongitude;
        private Boolean hasExifGps;

        public ImageDto() {}

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }

        public String getOriginalFileName() { return originalFileName; }
        public void setOriginalFileName(String originalFileName) { this.originalFileName = originalFileName; }

        public String getStoredFileName() { return storedFileName; }
        public void setStoredFileName(String storedFileName) { this.storedFileName = storedFileName; }

        public String getFileUrl() { return fileUrl; }
        public void setFileUrl(String fileUrl) { this.fileUrl = fileUrl; }

        public Long getFileSizeBytes() { return fileSizeBytes; }
        public void setFileSizeBytes(Long fileSizeBytes) { this.fileSizeBytes = fileSizeBytes; }

        public BigDecimal getExifLatitude() { return exifLatitude; }
        public void setExifLatitude(BigDecimal exifLatitude) { this.exifLatitude = exifLatitude; }

        public BigDecimal getExifLongitude() { return exifLongitude; }
        public void setExifLongitude(BigDecimal exifLongitude) { this.exifLongitude = exifLongitude; }

        public Boolean getHasExifGps() { return hasExifGps; }
        public void setHasExifGps(Boolean hasExifGps) { this.hasExifGps = hasExifGps; }
    }

    public static class OfficialResponseDto {
        private Long id;
        private String officerName;
        private String designation;
        private String departmentName;
        private String responseText;
        private boolean isPublic;
        private LocalDateTime createdAt;

        public OfficialResponseDto() {}

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }

        public String getOfficerName() { return officerName; }
        public void setOfficerName(String officerName) { this.officerName = officerName; }

        public String getDesignation() { return designation; }
        public void setDesignation(String designation) { this.designation = designation; }

        public String getDepartmentName() { return departmentName; }
        public void setDepartmentName(String departmentName) { this.departmentName = departmentName; }

        public String getResponseText() { return responseText; }
        public void setResponseText(String responseText) { this.responseText = responseText; }

        public boolean isPublic() { return isPublic; }
        public void setPublic(boolean aPublic) { isPublic = aPublic; }

        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }

    public static class StatusTimelineItem {
        private String status;
        private String publicLabel;
        private String changedBy;
        private String publicRemark;
        private String internalRemark;
        private LocalDateTime timestamp;

        public StatusTimelineItem() {}

        public StatusTimelineItem(String status, String publicLabel, String changedBy, String publicRemark, String internalRemark, LocalDateTime timestamp) {
            this.status = status;
            this.publicLabel = publicLabel;
            this.changedBy = changedBy;
            this.publicRemark = publicRemark;
            this.internalRemark = internalRemark;
            this.timestamp = timestamp;
        }

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }

        public String getPublicLabel() { return publicLabel; }
        public void setPublicLabel(String publicLabel) { this.publicLabel = publicLabel; }

        public String getChangedBy() { return changedBy; }
        public void setChangedBy(String changedBy) { this.changedBy = changedBy; }

        public String getPublicRemark() { return publicRemark; }
        public void setPublicRemark(String publicRemark) { this.publicRemark = publicRemark; }

        public String getInternalRemark() { return internalRemark; }
        public void setInternalRemark(String internalRemark) { this.internalRemark = internalRemark; }

        public LocalDateTime getTimestamp() { return timestamp; }
        public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
    }
}
