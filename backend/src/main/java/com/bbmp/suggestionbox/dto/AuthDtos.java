package com.bbmp.suggestionbox.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class AuthDtos {

    public static class SendOtpRequest {
        @NotBlank(message = "Mobile number is required")
        @Pattern(regexp = "^[6-9]\\d{9}$", message = "Please enter a valid 10-digit Indian mobile number")
        private String mobileNumber;

        public SendOtpRequest() {}
        public SendOtpRequest(String mobileNumber) { this.mobileNumber = mobileNumber; }

        public String getMobileNumber() { return mobileNumber; }
        public void setMobileNumber(String mobileNumber) { this.mobileNumber = mobileNumber; }
    }

    public static class VerifyOtpRequest {
        @NotBlank(message = "Mobile number is required")
        @Pattern(regexp = "^[6-9]\\d{9}$", message = "Please enter a valid 10-digit Indian mobile number")
        private String mobileNumber;

        @NotBlank(message = "OTP is required")
        @Pattern(regexp = "^\\d{6}$", message = "OTP must be exactly 6 digits")
        private String otp;

        private String fullName;
        private String email;
        private String locality;
        private Integer wardNumber;
        private String preferredLanguage;

        public VerifyOtpRequest() {}

        public String getMobileNumber() { return mobileNumber; }
        public void setMobileNumber(String mobileNumber) { this.mobileNumber = mobileNumber; }

        public String getOtp() { return otp; }
        public void setOtp(String otp) { this.otp = otp; }

        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }

        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }

        public String getLocality() { return locality; }
        public void setLocality(String locality) { this.locality = locality; }

        public Integer getWardNumber() { return wardNumber; }
        public void setWardNumber(Integer wardNumber) { this.wardNumber = wardNumber; }

        public String getPreferredLanguage() { return preferredLanguage; }
        public void setPreferredLanguage(String preferredLanguage) { this.preferredLanguage = preferredLanguage; }
    }

    public static class OfficialLoginRequest {
        @NotBlank(message = "Email or mobile is required")
        private String identifier;

        @NotBlank(message = "Password is required")
        private String password;

        public OfficialLoginRequest() {}

        public String getIdentifier() { return identifier; }
        public void setIdentifier(String identifier) { this.identifier = identifier; }

        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
    }

    public static class AuthResponse {
        private String token;
        private String tokenType = "Bearer";
        private Long userId;
        private String mobileNumber;
        private String fullName;
        private String email;
        private String role;
        private Integer wardNumber;
        private String departmentName;
        private String devMockOtp; // Only populated in dev mode for testing convenience

        public AuthResponse() {}

        public String getToken() { return token; }
        public void setToken(String token) { this.token = token; }

        public String getTokenType() { return tokenType; }
        public void setTokenType(String tokenType) { this.tokenType = tokenType; }

        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }

        public String getMobileNumber() { return mobileNumber; }
        public void setMobileNumber(String mobileNumber) { this.mobileNumber = mobileNumber; }

        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }

        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }

        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }

        public Integer getWardNumber() { return wardNumber; }
        public void setWardNumber(Integer wardNumber) { this.wardNumber = wardNumber; }

        public String getDepartmentName() { return departmentName; }
        public void setDepartmentName(String departmentName) { this.departmentName = departmentName; }

        public String getDevMockOtp() { return devMockOtp; }
        public void setDevMockOtp(String devMockOtp) { this.devMockOtp = devMockOtp; }
    }

    public static class UserProfileDto {
        private Long id;
        private String mobileNumber;
        private String fullName;
        private String email;
        private String locality;
        private Integer wardNumber;
        private String preferredLanguage;
        private String role;

        public UserProfileDto() {}

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }

        public String getMobileNumber() { return mobileNumber; }
        public void setMobileNumber(String mobileNumber) { this.mobileNumber = mobileNumber; }

        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }

        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }

        public String getLocality() { return locality; }
        public void setLocality(String locality) { this.locality = locality; }

        public Integer getWardNumber() { return wardNumber; }
        public void setWardNumber(Integer wardNumber) { this.wardNumber = wardNumber; }

        public String getPreferredLanguage() { return preferredLanguage; }
        public void setPreferredLanguage(String preferredLanguage) { this.preferredLanguage = preferredLanguage; }

        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }
    }
}
