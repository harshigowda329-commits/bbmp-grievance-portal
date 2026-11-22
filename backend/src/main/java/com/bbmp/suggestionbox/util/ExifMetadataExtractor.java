package com.bbmp.suggestionbox.util;

import com.drew.imaging.ImageMetadataReader;
import com.drew.metadata.Metadata;
import com.drew.metadata.exif.ExifSubIFDDirectory;
import com.drew.metadata.exif.GpsDirectory;
import com.drew.lang.GeoLocation;

import java.io.File;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.Date;

public class ExifMetadataExtractor {

    public static class ExifData {
        private BigDecimal latitude;
        private BigDecimal longitude;
        private String dateTimeOriginal;
        private boolean hasGps = false;

        public ExifData() {}

        public BigDecimal getLatitude() { return latitude; }
        public void setLatitude(BigDecimal latitude) { this.latitude = latitude; }

        public BigDecimal getLongitude() { return longitude; }
        public void setLongitude(BigDecimal longitude) { this.longitude = longitude; }

        public String getDateTimeOriginal() { return dateTimeOriginal; }
        public void setDateTimeOriginal(String dateTimeOriginal) { this.dateTimeOriginal = dateTimeOriginal; }

        public boolean isHasGps() { return hasGps; }
        public void setHasGps(boolean hasGps) { this.hasGps = hasGps; }
    }

    public static ExifData extract(InputStream inputStream) {
        ExifData result = new ExifData();
        try {
            Metadata metadata = ImageMetadataReader.readMetadata(inputStream);
            GpsDirectory gpsDir = metadata.getFirstDirectoryOfType(GpsDirectory.class);
            if (gpsDir != null) {
                GeoLocation geoLocation = gpsDir.getGeoLocation();
                if (geoLocation != null && !geoLocation.isZero()) {
                    result.setLatitude(BigDecimal.valueOf(geoLocation.getLatitude()));
                    result.setLongitude(BigDecimal.valueOf(geoLocation.getLongitude()));
                    result.setHasGps(true);
                }
            }

            ExifSubIFDDirectory exifSubIFDDirectory = metadata.getFirstDirectoryOfType(ExifSubIFDDirectory.class);
            if (exifSubIFDDirectory != null) {
                Date date = exifSubIFDDirectory.getDateOriginal();
                if (date != null) {
                    result.setDateTimeOriginal(date.toString());
                }
            }
        } catch (Throwable ignored) {
            // Never fail if image has no EXIF or unsupported format
        }
        return result;
    }

    public static ExifData extract(File file) {
        ExifData result = new ExifData();
        try {
            Metadata metadata = ImageMetadataReader.readMetadata(file);
            GpsDirectory gpsDir = metadata.getFirstDirectoryOfType(GpsDirectory.class);
            if (gpsDir != null) {
                GeoLocation geoLocation = gpsDir.getGeoLocation();
                if (geoLocation != null && !geoLocation.isZero()) {
                    result.setLatitude(BigDecimal.valueOf(geoLocation.getLatitude()));
                    result.setLongitude(BigDecimal.valueOf(geoLocation.getLongitude()));
                    result.setHasGps(true);
                }
            }
        } catch (Throwable ignored) {
            // Fallback gracefully
        }
        return result;
    }
}
