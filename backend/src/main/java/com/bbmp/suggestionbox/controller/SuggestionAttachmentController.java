package com.bbmp.suggestionbox.controller;

import com.bbmp.suggestionbox.dto.ApiResponse;
import com.bbmp.suggestionbox.dto.SuggestionDtos;
import com.bbmp.suggestionbox.entity.AdminUser;
import com.bbmp.suggestionbox.entity.Suggestion;
import com.bbmp.suggestionbox.entity.SuggestionImage;
import com.bbmp.suggestionbox.entity.User;
import com.bbmp.suggestionbox.exception.ResourceNotFoundException;
import com.bbmp.suggestionbox.exception.UnauthorizedException;
import com.bbmp.suggestionbox.repository.AdminUserRepository;
import com.bbmp.suggestionbox.repository.SuggestionImageRepository;
import com.bbmp.suggestionbox.repository.SuggestionRepository;
import com.bbmp.suggestionbox.security.UserPrincipal;
import com.bbmp.suggestionbox.service.FileStorageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/suggestions/{id}/images")
public class SuggestionAttachmentController {

    @Autowired
    private FileStorageService fileStorageService;

    @Autowired
    private SuggestionRepository suggestionRepository;

    @Autowired
    private SuggestionImageRepository suggestionImageRepository;

    @Autowired
    private AdminUserRepository adminUserRepository;

    @Value("${app.upload.dir:./uploads}")
    private String uploadDir;

    private boolean isAuthorizedForSuggestion(Suggestion suggestion, UserPrincipal currentUser) {
        if (currentUser == null) return false;
        if (currentUser.getRole() == User.Role.ADMIN || currentUser.getRole() == User.Role.SUPER_ADMIN) {
            return true;
        }
        if (suggestion.getCitizen().getId().equals(currentUser.getId())) {
            return true;
        }
        if (currentUser.getRole() == User.Role.DEPARTMENT_OFFICER) {
            Optional<AdminUser> adminUser = adminUserRepository.findByUserId(currentUser.getId());
            if (adminUser.isPresent() && adminUser.get().getDepartment() != null &&
                suggestion.getCurrentDepartment() != null) {
                return adminUser.get().getDepartment().getId().equals(suggestion.getCurrentDepartment().getId());
            }
        }
        return false;
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<List<SuggestionDtos.ImageDto>>> uploadImages(
            @PathVariable Long id,
            @RequestParam("files") MultipartFile[] files,
            @AuthenticationPrincipal UserPrincipal currentUser) {

        Suggestion suggestion = suggestionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Suggestion not found with id: " + id));

        if (!isAuthorizedForSuggestion(suggestion, currentUser)) {
            throw new UnauthorizedException("Access Denied: You do not have permission to attach images to this grievance.");
        }

        List<SuggestionDtos.ImageDto> uploadedImages = new ArrayList<>();
        for (MultipartFile file : files) {
            SuggestionImage saved = fileStorageService.storeImage(file, suggestion);
            SuggestionDtos.ImageDto dto = new SuggestionDtos.ImageDto();
            dto.setId(saved.getId());
            dto.setOriginalFileName(saved.getOriginalFileName());
            dto.setStoredFileName(saved.getStoredFileName());
            dto.setFileUrl("/api/suggestions/" + id + "/images/" + saved.getStoredFileName());
            dto.setFileSizeBytes(saved.getFileSizeBytes());
            dto.setExifLatitude(saved.getExifLatitude());
            dto.setExifLongitude(saved.getExifLongitude());
            dto.setHasExifGps(saved.getHasExifGps());
            uploadedImages.add(dto);
        }

        return ResponseEntity.ok(ApiResponse.success("Images uploaded and GPS analyzed successfully.", uploadedImages));
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<List<SuggestionDtos.ImageDto>>> getImages(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal currentUser) {

        Suggestion suggestion = suggestionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Suggestion not found with id: " + id));

        if (!isAuthorizedForSuggestion(suggestion, currentUser)) {
            throw new UnauthorizedException("Access Denied: You cannot view images for this grievance.");
        }

        List<SuggestionImage> images = fileStorageService.getImagesForSuggestion(id);
        List<SuggestionDtos.ImageDto> dtos = images.stream().map(img -> {
            SuggestionDtos.ImageDto dto = new SuggestionDtos.ImageDto();
            dto.setId(img.getId());
            dto.setOriginalFileName(img.getOriginalFileName());
            dto.setStoredFileName(img.getStoredFileName());
            dto.setFileUrl("/api/suggestions/" + id + "/images/" + img.getStoredFileName());
            dto.setFileSizeBytes(img.getFileSizeBytes());
            dto.setExifLatitude(img.getExifLatitude());
            dto.setExifLongitude(img.getExifLongitude());
            dto.setHasExifGps(img.getHasExifGps());
            return dto;
        }).toList();

        return ResponseEntity.ok(ApiResponse.success(dtos));
    }

    @GetMapping("/{filename:.+}")
    public ResponseEntity<Resource> serveImage(
            @PathVariable Long id,
            @PathVariable String filename,
            @AuthenticationPrincipal UserPrincipal currentUser) {

        Suggestion suggestion = suggestionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Suggestion not found with id: " + id));

        // Public submissions allow viewing photo; private submissions require owner or staff authorization
        if (suggestion.getPrivacyLevel() == Suggestion.PrivacyLevel.PRIVATE) {
            if (!isAuthorizedForSuggestion(suggestion, currentUser)) {
                throw new UnauthorizedException("Access Denied: Private grievance photo requires authorization.");
            }
        }

        try {
            Path filePath = Paths.get(uploadDir).toAbsolutePath().normalize().resolve(filename);
            Resource resource = new UrlResource(filePath.toUri());

            if (!resource.exists() || !resource.isReadable()) {
                throw new ResourceNotFoundException("Image file not found: " + filename);
            }

            String contentType = "image/jpeg";
            if (filename.toLowerCase().endsWith(".png")) contentType = "image/png";
            else if (filename.toLowerCase().endsWith(".webp")) contentType = "image/webp";

            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType))
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + filename + "\"")
                    .body(resource);
        } catch (Exception e) {
            throw new ResourceNotFoundException("Image could not be retrieved: " + e.getMessage());
        }
    }
}
