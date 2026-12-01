package edu.university.helpdesk.domain;

/**
 * SR-06: a missing or too-short resolution note on {@code IN_PROGRESS -> RESOLVED}.
 * Subclass of {@link TicketValidationException} so the REST layer can report the specific
 * {@code RESOLUTION_NOTE_REQUIRED} error code (Form-Based Spec #1).
 */
public class ResolutionNoteRequiredException extends TicketValidationException {
    public ResolutionNoteRequiredException(String message) {
        super(message);
    }
}
