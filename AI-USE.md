# AI prompt and use record

This record documents AI assistance used to plan and review the assessment implementation. The implementation and verification decisions remain the candidate's responsibility.

## Activity 1 – task decomposition and design

**Prompt used (summary):** Read the Course-Registration AI-Assisted Assessment and identify the required service behavior, assumptions, invariants, deliverables, and focused tests for a minimal Java implementation.

**AI response (summary):** Implement one offering only; check prerequisites; prevent duplicate learner IDs across enrollment and waitlist; use FIFO order; define what happens to an ineligible learner at the head; make drop/promotion atomic; test normal, duplicate, invalid, and concurrent paths.

**Disposition:** Accepted the scope and invariant checklist. Edited the policy to: reject ineligible learners at initial enrollment; if a previously eligible waitlisted learner later becomes ineligible, skip but retain that learner and promote the next eligible learner.

**Informed:** `README.md`, `DESIGN.md`, `CourseRegistrationService.java`.

## Activity 2 – implementation review

**Prompt used (summary):** Review a synchronized in-memory Java service for capacity safety, duplicate prevention, FIFO promotion, invalid drops, and eligibility changes while waiting. Identify edge cases and focused tests.

**AI response (summary):** Protect all operations that read or mutate shared state with the same lock; scan in insertion order; remove only the learner actually promoted; do not mutate state for invalid or repeated drops; test simultaneous enrollment against a fixed capacity.

**Disposition:** Accepted synchronized service methods, insertion-ordered maps, and a concurrency test. Added an explicit eligibility-update operation so the documented skip-and-retain behavior can be exercised. Kept the single-JVM limitation explicit rather than implying distributed safety.

**Informed:** `CourseRegistrationService.java`, `CourseRegistrationServiceTest.java`, `DESIGN.md`.

## Verification evidence

- Automated JUnit tests are provided for available capacity, full capacity, duplicate requests, FIFO promotion, prerequisite rejection, changed eligibility while waiting, invalid/repeated drops, and concurrent enrollment.
- The environment used to prepare this deliverable had JDK 21 but did not have Maven installed. Therefore `mvn test` could not be executed here. Run `mvn test` in an environment with Maven 3.9+ to obtain the JUnit execution report.
- The code targets Java 17 and uses no Java 21-only language features.

## Human review still required

Before submission, run the Maven tests locally, inspect the diff, and confirm that the chosen eligibility policy matches the assessor's interpretation. No credentials or personal data are used.
