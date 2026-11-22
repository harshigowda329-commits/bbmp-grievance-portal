package com.bbmp.suggestionbox.dto;

import com.bbmp.suggestionbox.entity.Suggestion;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class OfficialDtos {

    public static class UpdateStatusRequest {
        @NotNull(message = "New status is required")
        private Suggestion.Status newStatus;

        private String publicRemark;
        private String internalRemark; // Internal notes strictly for department personnel

        public UpdateStatusRequest() {}

        public Suggestion.Status getNewStatus() { return newStatus; }
        public void setNewStatus(Suggestion.Status newStatus) { this.newStatus = newStatus; }

        public String getPublicRemark() { return publicRemark; }
        public void setPublicRemark(String publicRemark) { this.publicRemark = publicRemark; }

        public String getInternalRemark() { return internalRemark; }
        public void setInternalRemark(String internalRemark) { this.internalRemark = internalRemark; }
    }

    public static class AssignDepartmentRequest {
        @NotNull(message = "Target department ID is required")
        private Long departmentId;

        private Long assignedOfficerId;

        private String reason;

        public AssignDepartmentRequest() {}

        public Long getDepartmentId() { return departmentId; }
        public void setDepartmentId(Long departmentId) { this.departmentId = departmentId; }

        public Long getAssignedOfficerId() { return assignedOfficerId; }
        public void setAssignedOfficerId(Long assignedOfficerId) { this.assignedOfficerId = assignedOfficerId; }

        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }

    public static class AddOfficialResponseRequest {
        @NotBlank(message = "Response text cannot be empty")
        private String responseText;

        private Boolean isPublic = true;

        public AddOfficialResponseRequest() {}

        public String getResponseText() { return responseText; }
        public void setResponseText(String responseText) { this.responseText = responseText; }

        public Boolean getIsPublic() { return isPublic; }
        public void setIsPublic(Boolean isPublic) { this.isPublic = isPublic; }
    }
}
