package com.example.registration;

/** A learner's prerequisite status is evaluated at the time of each operation. */
public record Learner(String id, boolean prerequisiteSatisfied) {
    public Learner {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("Learner id must not be blank");
    }
}
