package edu.university.helpdesk.domain;

public class ReopenLimitExceededException extends RuntimeException {
    public ReopenLimitExceededException(String message) {
        super(message);
    }
}
