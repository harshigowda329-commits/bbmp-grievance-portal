package com.bbmp.suggestionbox.controller;

import com.bbmp.suggestionbox.dto.ApiResponse;
import com.bbmp.suggestionbox.dto.AuthDtos;
import com.bbmp.suggestionbox.dto.SuggestionDtos;
import com.bbmp.suggestionbox.entity.Notification;
import com.bbmp.suggestionbox.security.UserPrincipal;
import com.bbmp.suggestionbox.service.AuthService;
import com.bbmp.suggestionbox.service.NotificationService;
import com.bbmp.suggestionbox.service.SuggestionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/citizens")
@PreAuthorize("isAuthenticated()")
public class CitizenController {

    @Autowired
    private AuthService authService;

    @Autowired
    private SuggestionService suggestionService;

    @Autowired
    private NotificationService notificationService;

    @GetMapping("/profile")
    public ResponseEntity<ApiResponse<AuthDtos.UserProfileDto>> getProfile(@AuthenticationPrincipal UserPrincipal currentUser) {
        AuthDtos.UserProfileDto profile = authService.getUserProfile(currentUser.getId());
        return ResponseEntity.ok(ApiResponse.success(profile));
    }

    @PutMapping("/profile")
    public ResponseEntity<ApiResponse<AuthDtos.UserProfileDto>> updateProfile(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @RequestBody AuthDtos.UserProfileDto updateDto) {
        AuthDtos.UserProfileDto updated = authService.updateUserProfile(currentUser.getId(), updateDto);
        return ResponseEntity.ok(ApiResponse.success("Profile updated successfully", updated));
    }

    @GetMapping("/submissions")
    public ResponseEntity<ApiResponse<List<SuggestionDtos.SuggestionResponse>>> getMySubmissions(
            @AuthenticationPrincipal UserPrincipal currentUser) {
        List<SuggestionDtos.SuggestionResponse> list = suggestionService.getCitizenSubmissions(currentUser.getId());
        return ResponseEntity.ok(ApiResponse.success(list));
    }

    @GetMapping("/notifications")
    public ResponseEntity<ApiResponse<List<Notification>>> getNotifications(@AuthenticationPrincipal UserPrincipal currentUser) {
        List<Notification> list = notificationService.getUserNotifications(currentUser.getId());
        return ResponseEntity.ok(ApiResponse.success(list));
    }

    @PutMapping("/notifications/{id}/read")
    public ResponseEntity<ApiResponse<Void>> markNotificationRead(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable Long id) {
        notificationService.markAsRead(id, currentUser.getId());
        return ResponseEntity.ok(ApiResponse.success("Marked as read", null));
    }

    @PutMapping("/notifications/read-all")
    public ResponseEntity<ApiResponse<Void>> markAllNotificationsRead(@AuthenticationPrincipal UserPrincipal currentUser) {
        notificationService.markAllAsRead(currentUser.getId());
        return ResponseEntity.ok(ApiResponse.success("All notifications marked as read", null));
    }
}
