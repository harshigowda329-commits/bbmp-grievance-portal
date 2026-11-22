package com.bbmp.suggestionbox.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "suggestion_locations")
public class SuggestionLocation {

    public enum LocationSource {
        BROWSER_GPS,
        IMAGE_EXIF,
        MANUAL_PIN,
        ADDRESS_ENTRY
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "suggestion_id", nullable = false)
    @JsonIgnore
    private Suggestion suggestion;

    @Column(precision = 10, scale = 8)
    private BigDecimal latitude;

    @Column(precision = 11, scale = 8)
    private BigDecimal longitude;

    @Column(nullable = false, length = 150)
    private String locality;

    @Column(name = "ward_number", nullable = false)
    private Integer wardNumber;

    @Column(length = 200)
    private String street;

    @Column(length = 200)
    private String landmark;

    @Column(name = "address_text", columnDefinition = "TEXT")
    private String addressText;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private LocationSource source = LocationSource.BROWSER_GPS;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public SuggestionLocation() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Suggestion getSuggestion() { return suggestion; }
    public void setSuggestion(Suggestion suggestion) { this.suggestion = suggestion; }

    public BigDecimal getLatitude() { return latitude; }
    public void setLatitude(BigDecimal latitude) { this.latitude = latitude; }

    public BigDecimal getLongitude() { return longitude; }
    public void setLongitude(BigDecimal longitude) { this.longitude = longitude; }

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

    public LocationSource getSource() { return source; }
    public void setSource(LocationSource source) { this.source = source; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
