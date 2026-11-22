package com.bbmp.suggestionbox.service;

import com.bbmp.suggestionbox.entity.Suggestion;
import com.bbmp.suggestionbox.entity.SuggestionImage;
import com.bbmp.suggestionbox.exception.BadRequestException;
import com.bbmp.suggestionbox.repository.SuggestionImageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class ImageUploadSecurityTest {

    @Mock
    private SuggestionImageRepository suggestionImageRepository;

    @InjectMocks
    private FileStorageService fileStorageService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(fileStorageService, "uploadDir", "./uploads");
    }

    @Test
    @DisplayName("Valid JPEG magic byte signature (FF D8 FF) is accepted")
    void testValidJpegSignature_Accepted() {
        byte[] jpegBytes = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 16, 'J', 'F', 'I', 'F', 0, 1};
        MockMultipartFile file = new MockMultipartFile("file", "photo.jpg", "image/jpeg", jpegBytes);

        assertDoesNotThrow(() -> fileStorageService.validateImageSignature(file));
    }

    @Test
    @DisplayName("Valid PNG magic byte signature (89 50 4E 47) is accepted")
    void testValidPngSignature_Accepted() {
        byte[] pngBytes = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};
        MockMultipartFile file = new MockMultipartFile("file", "screenshot.png", "image/png", pngBytes);

        assertDoesNotThrow(() -> fileStorageService.validateImageSignature(file));
    }

    @Test
    @DisplayName("Valid WEBP magic byte signature (RIFF...WEBP) is accepted")
    void testValidWebpSignature_Accepted() {
        byte[] webpBytes = new byte[]{'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P'};
        MockMultipartFile file = new MockMultipartFile("file", "image.webp", "image/webp", webpBytes);

        assertDoesNotThrow(() -> fileStorageService.validateImageSignature(file));
    }

    @Test
    @DisplayName("Disguised executable or text file renamed to .jpg is rejected by magic byte detection")
    void testDisguisedFileSignature_Rejected() {
        // Windows PE executable header MZ
        byte[] exeBytes = new byte[]{'M', 'Z', (byte) 0x90, 0x00, 0x03, 0x00, 0x00, 0x00, 0, 0, 0, 0};
        MockMultipartFile fakeFile = new MockMultipartFile("file", "malicious.jpg", "image/jpeg", exeBytes);

        BadRequestException ex = assertThrows(BadRequestException.class, () -> fileStorageService.validateImageSignature(fakeFile));
        assertTrue(ex.getMessage().contains("signature does not match"));
    }

    @Test
    @DisplayName("Maximum 5 images per grievance is strictly enforced")
    void testMaxImagesLimitEnforced() {
        Suggestion suggestion = new Suggestion();
        suggestion.setId(10L);

        List<SuggestionImage> existingImages = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            existingImages.add(new SuggestionImage());
        }
        when(suggestionImageRepository.findBySuggestionId(10L)).thenReturn(existingImages);

        byte[] jpegBytes = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 16, 'J', 'F', 'I', 'F', 0, 1};
        MockMultipartFile sixthFile = new MockMultipartFile("files", "sixth.jpg", "image/jpeg", jpegBytes);

        BadRequestException ex = assertThrows(BadRequestException.class, () ->
                fileStorageService.storeImage(sixthFile, suggestion));
        assertTrue(ex.getMessage().contains("Maximum 5 images allowed"));
    }
}
