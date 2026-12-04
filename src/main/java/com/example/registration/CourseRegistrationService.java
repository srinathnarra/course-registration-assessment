package com.example.registration;

import java.util.*;

/** Thread-safe, in-memory implementation for one course offering. */
public final class CourseRegistrationService {
    private final int capacity;
    private final LinkedHashMap<String, Learner> enrolled = new LinkedHashMap<>();
    private final LinkedHashMap<String, Learner> waitlist = new LinkedHashMap<>();

    public CourseRegistrationService(int capacity) {
        if (capacity <= 0) throw new IllegalArgumentException("Capacity must be greater than zero");
        this.capacity = capacity;
    }

    public synchronized RegistrationResult enroll(Learner learner) {
        if (learner == null) return result(RegistrationResult.Status.INVALID_REQUEST, "Learner is required");
        if (enrolled.containsKey(learner.id()) || waitlist.containsKey(learner.id()))
            return result(RegistrationResult.Status.ALREADY_REGISTERED, "Learner is already enrolled or waitlisted");
        if (!learner.prerequisiteSatisfied())
            return result(RegistrationResult.Status.PREREQUISITE_NOT_MET, "Prerequisite is not satisfied");
        if (enrolled.size() < capacity) {
            enrolled.put(learner.id(), learner);
            return result(RegistrationResult.Status.ENROLLED, "Enrollment successful");
        }
        waitlist.put(learner.id(), learner);
        return result(RegistrationResult.Status.WAITLISTED, "Course is full; learner added to waitlist");
    }

    public synchronized RegistrationResult drop(String learnerId) {
        if (learnerId == null || learnerId.isBlank())
            return result(RegistrationResult.Status.INVALID_REQUEST, "Learner id must not be blank");
        if (enrolled.remove(learnerId) == null)
            return result(RegistrationResult.Status.NOT_ENROLLED, "Learner is not currently enrolled");

        boolean promoted = promoteEarliestEligible();
        return promoted
            ? result(RegistrationResult.Status.DROPPED_AND_PROMOTED, "Enrollment dropped; earliest eligible waitlisted learner promoted")
            : result(RegistrationResult.Status.DROPPED_NO_PROMOTION, "Enrollment dropped; no eligible learner was waiting");
    }

    /** Updates the prerequisite snapshot held for a learner; useful when eligibility changes while waiting. */
    public synchronized RegistrationResult updatePrerequisiteStatus(String learnerId, boolean satisfied) {
        if (learnerId == null || learnerId.isBlank())
            return result(RegistrationResult.Status.INVALID_REQUEST, "Learner id must not be blank");
        if (!waitlist.containsKey(learnerId))
            return result(RegistrationResult.Status.NOT_ENROLLED, "Learner is not waitlisted");
        waitlist.put(learnerId, new Learner(learnerId, satisfied));
        return result(RegistrationResult.Status.STATUS_UPDATED, "Prerequisite status updated");
    }

    /** Ineligible entries are skipped for this promotion attempt but remain in their original queue position. */
    private boolean promoteEarliestEligible() {
        Iterator<Map.Entry<String, Learner>> iterator = waitlist.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, Learner> entry = iterator.next();
            if (entry.getValue().prerequisiteSatisfied()) {
                enrolled.put(entry.getKey(), entry.getValue());
                iterator.remove();
                return true;
            }
        }
        return false;
    }

    public synchronized List<String> enrolledLearnerIds() { return List.copyOf(enrolled.keySet()); }
    public synchronized List<String> waitlistedLearnerIds() { return List.copyOf(waitlist.keySet()); }
    public synchronized int availableSeats() { return capacity - enrolled.size(); }
    public int capacity() { return capacity; }

    private RegistrationResult result(RegistrationResult.Status status, String message) {
        return new RegistrationResult(status, message);
    }
}
