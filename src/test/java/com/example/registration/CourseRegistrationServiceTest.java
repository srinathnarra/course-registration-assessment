package com.example.registration;

import org.junit.jupiter.api.Test;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
import static com.example.registration.RegistrationResult.Status.*;

class CourseRegistrationServiceTest {
    private Learner eligible(String id) { return new Learner(id, true); }

    @Test void enrollsWhenCapacityIsAvailable() {
        var service = new CourseRegistrationService(2);
        assertEquals(ENROLLED, service.enroll(eligible("A")).status());
        assertEquals(1, service.availableSeats());
    }

    @Test void waitlistsWhenCourseIsFull() {
        var service = new CourseRegistrationService(1);
        service.enroll(eligible("A"));
        assertEquals(WAITLISTED, service.enroll(eligible("B")).status());
        assertEquals(java.util.List.of("B"), service.waitlistedLearnerIds());
    }

    @Test void duplicateEnrollmentDoesNotCreateDuplicateRecords() {
        var service = new CourseRegistrationService(1);
        service.enroll(eligible("A"));
        assertEquals(ALREADY_REGISTERED, service.enroll(eligible("A")).status());
        service.enroll(eligible("B"));
        assertEquals(ALREADY_REGISTERED, service.enroll(eligible("B")).status());
        assertEquals(1, service.enrolledLearnerIds().size());
        assertEquals(1, service.waitlistedLearnerIds().size());
    }

    @Test void promotesEarliestEligibleInFifoOrder() {
        var service = new CourseRegistrationService(1);
        service.enroll(eligible("A")); service.enroll(eligible("B")); service.enroll(eligible("C"));
        assertEquals(DROPPED_AND_PROMOTED, service.drop("A").status());
        assertEquals(java.util.List.of("B"), service.enrolledLearnerIds());
        assertEquals(java.util.List.of("C"), service.waitlistedLearnerIds());
    }

    @Test void rejectsNullEnrollmentRequest() {
        var service = new CourseRegistrationService(1);
        assertEquals(INVALID_REQUEST, service.enroll(null).status());
        assertEquals(1, service.availableSeats());
        assertTrue(service.enrolledLearnerIds().isEmpty());
    }

    @Test void rejectsPrerequisiteFailure() {
        var service = new CourseRegistrationService(2);
        assertEquals(PREREQUISITE_NOT_MET, service.enroll(new Learner("X", false)).status());
        assertTrue(service.enrolledLearnerIds().isEmpty());
    }

    @Test void skipsButRetainsIneligibleWaitlistedLearner() {
        var service = new CourseRegistrationService(1);
        service.enroll(eligible("A"));
        service.enroll(eligible("B"));
        service.enroll(eligible("C"));
        assertEquals(STATUS_UPDATED, service.updatePrerequisiteStatus("B", false).status()); // Eligibility can change while waiting.
        assertEquals(DROPPED_AND_PROMOTED, service.drop("A").status());
        assertEquals(java.util.List.of("C"), service.enrolledLearnerIds());
        assertEquals(java.util.List.of("B"), service.waitlistedLearnerIds());
    }

    @Test void handlesInvalidAndRepeatedDrops() {
        var service = new CourseRegistrationService(1);
        assertEquals(INVALID_REQUEST, service.drop(" ").status());
        assertEquals(NOT_ENROLLED, service.drop("missing").status());
        service.enroll(eligible("A"));
        assertEquals(DROPPED_NO_PROMOTION, service.drop("A").status());
        assertEquals(NOT_ENROLLED, service.drop("A").status());
        assertEquals(1, service.availableSeats());
    }

    @Test void concurrentEnrollmentsNeverExceedCapacity() throws Exception {
        int capacity = 10, requests = 100;
        var service = new CourseRegistrationService(capacity);
        var pool = Executors.newFixedThreadPool(12);
        var start = new CountDownLatch(1);
        try {
            var tasks = java.util.stream.IntStream.range(0, requests)
                .<Callable<RegistrationResult>>mapToObj(i -> () -> { start.await(); return service.enroll(eligible("L" + i)); }).toList();
            var futures = tasks.stream().map(pool::submit).toList();
            start.countDown();
            for (var future : futures) future.get(5, TimeUnit.SECONDS);
            assertEquals(capacity, service.enrolledLearnerIds().size());
            assertEquals(requests - capacity, service.waitlistedLearnerIds().size());
            assertEquals(0, service.availableSeats());
        } finally { pool.shutdownNow(); }
    }
}
