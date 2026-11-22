package com.bbmp.suggestionbox.service;

import com.bbmp.suggestionbox.entity.Suggestion;
import com.bbmp.suggestionbox.entity.SuggestionImage;
import com.bbmp.suggestionbox.exception.BadRequestException;
import com.bbmp.suggestionbox.repository.SuggestionImageRepository;
import com.bbmp.suggestionbox.util.ExifMetadataExtractor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.*;

@Service
public class FileStorageService {

    private static final Logger logger = LoggerFactory.getLogger(FileStorageService.class);
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp");
    private static final Set<String> ALLOWED_MIME_TYPES = Set.of("image/jpeg", "image/png", "image/webp");
    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024; // 10MB
    private static final int MAX_IMAGES_PER_SUGGESTION = 5;

    @Value("${app.upload.dir:./uploads}")
    private String uploadDir;

    @Autowired
    private SuggestionImageRepository suggestionImageRepository;

    @Transactional
    public SuggestionImage storeImage(MultipartFile file, Suggestion suggestion) {
        if (file.isEmpty()) {
            throw new BadRequestException("Uploaded file is empty");
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BadRequestException("File exceeds maximum allowed size of 10MB");
        }

        // Limit count: max 5 images per suggestion
        List<SuggestionImage> existingImages = suggestionImageRepository.findBySuggestionId(suggestion.getId());
        if (existingImages.size() >= MAX_IMAGES_PER_SUGGESTION) {
            throw new BadRequestException("Maximum " + MAX_IMAGES_PER_SUGGESTION + " images allowed per grievance.");
        }

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null) originalFilename = "image.jpg";

        String extension = getFileExtension(originalFilename).toLowerCase();
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BadRequestException("Invalid file type: " + extension + ". Allowed formats: JPG, JPEG, PNG, WEBP");
        }

        String contentType = file.getContentType();
        if (contentType != null && !ALLOWED_MIME_TYPES.contains(contentType.toLowerCase())) {
            throw new BadRequestException("Invalid MIME type: " + contentType);
        }

        // Strict Magic Bytes Content Signature Validation
        validateImageSignature(file);

        try {
            // Ensure directory exists outside public root
            Path uploadPath = Paths.get(uploadDir).toAbsolutePath().normalize();
            Files.createDirectories(uploadPath);

            // Generate safe unique filename
            String storedFileName = UUID.randomUUID().toString() + "_" + sanitizeFileName(originalFilename);
            Path targetLocation = uploadPath.resolve(storedFileName);

            // Copy file to target location
            Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);

            // Extract EXIF Metadata safely
            ExifMetadataExtractor.ExifData exifData = ExifMetadataExtractor.extract(targetLocation.toFile());

            SuggestionImage image = new SuggestionImage();
            image.setSuggestion(suggestion);
            image.setOriginalFileName(originalFilename);
            image.setStoredFileName(storedFileName);
            image.setFilePath("/api/suggestions/" + suggestion.getId() + "/images/" + storedFileName);
            image.setFileSizeBytes(file.getSize());
            image.setMimeType(contentType != null ? contentType : "image/jpeg");

            if (exifData.isHasGps()) {
                image.setExifLatitude(exifData.getLatitude());
                image.setExifLongitude(exifData.getLongitude());
                image.setHasExifGps(true);
            }
            if (exifData.getDateTimeOriginal() != null) {
                image.setExifDateTime(exifData.getDateTimeOriginal());
            }

            SuggestionImage saved = suggestionImageRepository.save(image);
            logger.info("Stored validated image {} (GPS: {}) for grievance {}",
                    storedFileName, exifData.isHasGps(), suggestion.getTrackingId());
            return saved;
        } catch (IOException ex) {
            throw new BadRequestException("Failed to store file: " + ex.getMessage());
        }
    }

    /**
     * Inspects magic bytes (header signature) to ensure uploaded file is truly an image.
     */
    public void validateImageSignature(MultipartFile file) {
        try (InputStream is = file.getInputStream()) {
            byte[] header = new byte[12];
            int read = is.read(header);
            if (read < 4) {
                throw new BadRequestException("Uploaded file is too small or corrupted.");
            }

            // JPEG Signature: FF D8 FF
            boolean isJpeg = (header[0] == (byte) 0xFF && header[1] == (byte) 0xD8 && header[2] == (byte) 0xFF);

            // PNG Signature: 89 50 4E 47 0D 0A 1A 0A
            boolean isPng = (header[0] == (byte) 0x89 && header[1] == (byte) 0x50 &&
                             header[2] == (byte) 0x4E && header[3] == (byte) 0x47);

            // WEBP Signature: RIFF....WEBP
            boolean isWebp = (read >= 12 &&
                             header[0] == 'R' && header[1] == 'I' && header[2] == 'F' && header[3] == 'F' &&
                             header[8] == 'W' && header[9] == 'E' && header[10] == 'B' && header[11] == 'P');

            if (!isJpeg && !isPng && !isWebp) {
                throw new BadRequestException("Invalid file format. Uploaded file signature does not match real JPEG, PNG, or WEBP content.");
            }
        } catch (IOException e) {
            throw new BadRequestException("Failed to read image signature: " + e.getMessage());
        }
    }

    private String getFileExtension(String filename) {
        int dotIndex = filename.lastIndexOf('.');
        return (dotIndex == -1) ? "" : filename.substring(dotIndex + 1);
    }

    private String sanitizeFileName(String filename) {
        return filename.replaceAll("[^a-zA-Z0-9.-]", "_");
    }

    public List<SuggestionImage> getImagesForSuggestion(Long suggestionId) {
        return suggestionImageRepository.findBySuggestionId(suggestionId);
    }
}
