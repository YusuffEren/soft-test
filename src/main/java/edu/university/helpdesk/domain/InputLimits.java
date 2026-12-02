package edu.university.helpdesk.domain;

/**
 * Maximum lengths for free text and user IDs. They match the persistence columns (SR-10), so over-long input is
 * rejected as a validation error before any state changes, instead of failing at commit.
 */
public final class InputLimits {

    public static final int MAX_NOTE_LENGTH = 1000;
    public static final int MAX_USER_ID_LENGTH = 255;

    private InputLimits() {
    }

    /** Throws {@link TicketValidationException} when a non-null value is longer than {@code max} after trimming. */
    public static String requireMaxLength(String value, String fieldName, int max) {
        if (value != null && value.trim().length() > max) {
            throw new TicketValidationException(fieldName + " must be at most " + max + " characters");
        }
        return value;
    }
}
