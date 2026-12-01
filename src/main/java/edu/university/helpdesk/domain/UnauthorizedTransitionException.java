package edu.university.helpdesk.domain;

public class UnauthorizedTransitionException extends RuntimeException {
    public UnauthorizedTransitionException(String message) {
        super(message);
    }
}
