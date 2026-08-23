package com.ticketbooking.util;

import java.security.SecureRandom;
import java.time.Year;

/**
 * Generates human-friendly booking references in the format BK-YYYY-XXXXXX.
 * Uses SecureRandom for unpredictable alphanumeric suffixes.
 */
public class BookingReferenceGenerator {

    private static final String CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"; // Excludes ambiguous chars (I, O, 0, 1)
    private static final int SUFFIX_LENGTH = 6;
    private static final SecureRandom RANDOM = new SecureRandom();

    public static String generate() {
        StringBuilder sb = new StringBuilder("BK-");
        sb.append(Year.now().getValue());
        sb.append("-");
        for (int i = 0; i < SUFFIX_LENGTH; i++) {
            sb.append(CHARS.charAt(RANDOM.nextInt(CHARS.length())));
        }
        return sb.toString();
    }
}
