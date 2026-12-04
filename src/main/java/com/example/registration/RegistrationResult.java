package com.example.registration;

public record RegistrationResult(Status status, String message) {
    public enum Status {
        ENROLLED, WAITLISTED, DROPPED_AND_PROMOTED, DROPPED_NO_PROMOTION,
        STATUS_UPDATED, ALREADY_REGISTERED, PREREQUISITE_NOT_MET,
        NOT_ENROLLED, INVALID_REQUEST
    }
}
