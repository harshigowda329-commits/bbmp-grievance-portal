package com.bbmp.suggestionbox.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "suggestion_images")
public class SuggestionImage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "suggestion_id", nullable = false)
    @JsonIgnore
    private Suggestion suggestion;

    @Column(name = "original_file_name", nullable = false, length = 255)
    private String originalFileName;

    @Column(name = "stored_file_name", nullable = false, unique = true, length = 255)
    private String storedFileName;

    @Column(name = "file_path", nullable = false, length = 500)
    private String filePath;

    @Column(name = "file_size_bytes", nullable = false)
    private Long fileSizeBytes;

    @Column(name = "mime_type", nullable = false, length = 50)
    private String mimeType;

    @Column(name = "exif_latitude", precision = 10, scale = 8)
    private BigDecimal exifLatitude;

    @Column(name = "exif_longitude", precision = 11, scale = 8)
    private BigDecimal exifLongitude;

    @Column(name = "exif_date_time", length = 50)
    private String exifDateTime;

    @Column(name = "has_exif_gps", nullable = false)
    private Boolean hasExifGps = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public SuggestionImage() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Suggestion getSuggestion() { return suggestion; }
    public void setSuggestion(Suggestion suggestion) { this.suggestion = suggestion; }

    public String getOriginalFileName() { return originalFileName; }
    public void setOriginalFileName(String originalFileName) { this.originalFileName = originalFileName; }

    public String getStoredFileName() { return storedFileName; }
    public void setStoredFileName(String storedFileName) { this.storedFileName = storedFileName; }

    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }

    public Long getFileSizeBytes() { return fileSizeBytes; }
    public void setFileSizeBytes(Long fileSizeBytes) { this.fileSizeBytes = fileSizeBytes; }

    public String getMimeType() { return mimeType; }
    public void setMimeType(String mimeType) { this.mimeType = mimeType; }

    public BigDecimal getExifLatitude() { return exifLatitude; }
    public void setExifLatitude(BigDecimal exifLatitude) { this.exifLatitude = exifLatitude; }

    public BigDecimal getExifLongitude() { return exifLongitude; }
    public void setExifLongitude(BigDecimal exifLongitude) { this.exifLongitude = exifLongitude; }

    public String getExifDateTime() { return exifDateTime; }
    public void setExifDateTime(String exifDateTime) { this.exifDateTime = exifDateTime; }

    public Boolean getHasExifGps() { return hasExifGps; }
    public void setHasExifGps(Boolean hasExifGps) { this.hasExifGps = hasExifGps; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
