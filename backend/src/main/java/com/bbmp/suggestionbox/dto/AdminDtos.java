package com.bbmp.suggestionbox.dto;

import java.util.Map;

public class AdminDtos {

    public static class DashboardStatsDto {
        private long totalSubmissions;
        private long submittedCount;
        private long underReviewCount;
        private long assignedCount;
        private long inProgressCount;
        private long resolvedCount;
        private long rejectedCount;
        private long highPriorityCount;
        private Map<String, Long> categoryWiseCount;
        private Map<String, Long> departmentWiseCount;
        private Map<String, Long> wardWiseCount;

        public DashboardStatsDto() {}

        public long getTotalSubmissions() { return totalSubmissions; }
        public void setTotalSubmissions(long totalSubmissions) { this.totalSubmissions = totalSubmissions; }

        public long getSubmittedCount() { return submittedCount; }
        public void setSubmittedCount(long submittedCount) { this.submittedCount = submittedCount; }

        public long getUnderReviewCount() { return underReviewCount; }
        public void setUnderReviewCount(long underReviewCount) { this.underReviewCount = underReviewCount; }

        public long getAssignedCount() { return assignedCount; }
        public void setAssignedCount(long assignedCount) { this.assignedCount = assignedCount; }

        public long getInProgressCount() { return inProgressCount; }
        public void setInProgressCount(long inProgressCount) { this.inProgressCount = inProgressCount; }

        public long getResolvedCount() { return resolvedCount; }
        public void setResolvedCount(long resolvedCount) { this.resolvedCount = resolvedCount; }

        public long getRejectedCount() { return rejectedCount; }
        public void setRejectedCount(long rejectedCount) { this.rejectedCount = rejectedCount; }

        public long getHighPriorityCount() { return highPriorityCount; }
        public void setHighPriorityCount(long highPriorityCount) { this.highPriorityCount = highPriorityCount; }

        public Map<String, Long> getCategoryWiseCount() { return categoryWiseCount; }
        public void setCategoryWiseCount(Map<String, Long> categoryWiseCount) { this.categoryWiseCount = categoryWiseCount; }

        public Map<String, Long> getDepartmentWiseCount() { return departmentWiseCount; }
        public void setDepartmentWiseCount(Map<String, Long> departmentWiseCount) { this.departmentWiseCount = departmentWiseCount; }

        public Map<String, Long> getWardWiseCount() { return wardWiseCount; }
        public void setWardWiseCount(Map<String, Long> wardWiseCount) { this.wardWiseCount = wardWiseCount; }
    }

    public static class CreateDepartmentRequest {
        private String code;
        private String name;
        private String description;
        private String contactEmail;
        private String contactPhone;
        private String nodalOfficerName;

        public CreateDepartmentRequest() {}

        public String getCode() { return code; }
        public void setCode(String code) { this.code = code; }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public String getContactEmail() { return contactEmail; }
        public void setContactEmail(String contactEmail) { this.contactEmail = contactEmail; }

        public String getContactPhone() { return contactPhone; }
        public void setContactPhone(String contactPhone) { this.contactPhone = contactPhone; }

        public String getNodalOfficerName() { return nodalOfficerName; }
        public void setNodalOfficerName(String nodalOfficerName) { this.nodalOfficerName = nodalOfficerName; }
    }

    public static class CreateCategoryRequest {
        private String code;
        private String name;
        private String description;
        private String iconName;

        public CreateCategoryRequest() {}

        public String getCode() { return code; }
        public void setCode(String code) { this.code = code; }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public String getIconName() { return iconName; }
        public void setIconName(String iconName) { this.iconName = iconName; }
    }

    public static class CreateWardRequest {
        private Integer wardNumber;
        private String wardName;
        private String zoneName;
        private String pincode;
        private String officeAddress;

        public CreateWardRequest() {}

        public Integer getWardNumber() { return wardNumber; }
        public void setWardNumber(Integer wardNumber) { this.wardNumber = wardNumber; }

        public String getWardName() { return wardName; }
        public void setWardName(String wardName) { this.wardName = wardName; }

        public String getZoneName() { return zoneName; }
        public void setZoneName(String zoneName) { this.zoneName = zoneName; }

        public String getPincode() { return pincode; }
        public void setPincode(String pincode) { this.pincode = pincode; }

        public String getOfficeAddress() { return officeAddress; }
        public void setOfficeAddress(String officeAddress) { this.officeAddress = officeAddress; }
    }

    public static class UserSummaryDto {
        private Long id;
        private String mobileNumber;
        private String fullName;
        private String email;
        private String role;
        private String locality;
        private Integer wardNumber;
        private Boolean isActive;
        private java.time.LocalDateTime createdAt;

        public UserSummaryDto() {}

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }

        public String getMobileNumber() { return mobileNumber; }
        public void setMobileNumber(String mobileNumber) { this.mobileNumber = mobileNumber; }

        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }

        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }

        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }

        public String getLocality() { return locality; }
        public void setLocality(String locality) { this.locality = locality; }

        public Integer getWardNumber() { return wardNumber; }
        public void setWardNumber(Integer wardNumber) { this.wardNumber = wardNumber; }

        public Boolean getIsActive() { return isActive; }
        public void setIsActive(Boolean isActive) { this.isActive = isActive; }

        public java.time.LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(java.time.LocalDateTime createdAt) { this.createdAt = createdAt; }
    }
}
