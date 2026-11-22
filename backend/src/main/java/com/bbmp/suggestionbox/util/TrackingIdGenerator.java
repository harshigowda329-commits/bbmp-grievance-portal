package com.bbmp.suggestionbox.util;

import java.time.Year;
import java.util.concurrent.ThreadLocalRandom;

public class TrackingIdGenerator {

    /**
     * Generates a unique tracking ID formatted as BBMP-YYYY-XXXXXX
     * e.g., BBMP-2026-849201
     */
    public static String generate() {
        int currentYear = Year.now().getValue();
        int randomNum = ThreadLocalRandom.current().nextInt(100000, 999999);
        return String.format("BBMP-%d-%06d", currentYear, randomNum);
    }
}
