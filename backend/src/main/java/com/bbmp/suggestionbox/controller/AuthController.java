package com.bbmp.suggestionbox.controller;

import com.bbmp.suggestionbox.dto.ApiResponse;
import com.bbmp.suggestionbox.dto.AuthDtos;
import com.bbmp.suggestionbox.security.UserPrincipal;
import com.bbmp.suggestionbox.service.AuthService;
import com.bbmp.suggestionbox.service.OtpService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private OtpService otpService;

    @Autowired
    private AuthService authService;

    @PostMapping("/send-otp")
    public ResponseEntity<ApiResponse<OtpService.OtpResult>> sendOtp(@Valid @RequestBody AuthDtos.SendOtpRequest request) {
        OtpService.OtpResult result = otpService.generateAndSendOtp(request.getMobileNumber());
        return ResponseEntity.ok(ApiResponse.success("OTP sent successfully to +91-" + request.getMobileNumber(), result));
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<ApiResponse<AuthDtos.AuthResponse>> verifyOtp(@Valid @RequestBody AuthDtos.VerifyOtpRequest request) {
        AuthDtos.AuthResponse authResponse = authService.loginOrRegisterCitizenWithOtp(request);
        return ResponseEntity.ok(ApiResponse.success("Mobile number verified successfully. Welcome to BBMP Citizen Portal.", authResponse));
    }

    @PostMapping("/login-official")
    public ResponseEntity<ApiResponse<AuthDtos.AuthResponse>> loginOfficial(@Valid @RequestBody AuthDtos.OfficialLoginRequest request) {
        AuthDtos.AuthResponse authResponse = authService.loginOfficial(request);
        return ResponseEntity.ok(ApiResponse.success("Official login successful. Welcome " + authResponse.getFullName(), authResponse));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<AuthDtos.UserProfileDto>> getCurrentUser(@AuthenticationPrincipal UserPrincipal currentUser) {
        if (currentUser == null) {
            return ResponseEntity.status(401).body(ApiResponse.error("Not authenticated"));
        }
        AuthDtos.UserProfileDto profile = authService.getUserProfile(currentUser.getId());
        return ResponseEntity.ok(ApiResponse.success(profile));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout() {
        return ResponseEntity.ok(ApiResponse.success("Logged out successfully.", null));
    }
}
