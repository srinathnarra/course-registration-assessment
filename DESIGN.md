# Design specification

## Service boundary

`CourseRegistrationService` owns one course offering's enrollment state. It exposes `enroll`, `drop`, `updatePrerequisiteStatus`, and read-only state queries. No web layer or persistence layer is required for this assessment fallback.

## Data model

- `Learner(id, prerequisiteSatisfied)`: stable learner identifier and current eligibility snapshot.
- `enrolled`: insertion-ordered map keyed by learner ID.
- `waitlist`: insertion-ordered map keyed by learner ID. Insertion order is FIFO.
- `RegistrationResult`: status enum plus human-readable message. Drop outcomes distinguish whether promotion occurred; prerequisite updates have their own result status.

## Invariants

1. `0 <= enrolled.size() <= capacity`.
2. A learner ID occurs in at most one collection.
3. Only learners whose prerequisite is satisfied are accepted by `enroll`.
4. Waitlist order is preserved unless an eligible learner is promoted and removed.
5. A drop of a non-enrolled learner does not change state.
6. A successful drop removes exactly one enrolled learner and promotes at most one eligible waitlisted learner.

## Workflow and policy

**Enroll:** validate learner; reject duplicate ID; reject unsatisfied prerequisite; add to enrolled if a seat is available, otherwise append to waitlist.

**Drop:** validate ID; remove only if enrolled; scan waitlist from oldest to newest; promote the first learner whose current prerequisite flag is true. Ineligible entries are skipped but retained in their original position. If no eligible entry exists, leave the seat open.

**Eligibility changes:** `updatePrerequisiteStatus` updates the stored snapshot for a waitlisted learner only. This makes the skip-and-retain policy observable even though a learner must be eligible when initially waitlisted. Enrolled learners are not modified by this test-support operation; policy for a prerequisite becoming invalid after enrollment is outside this bounded slice.

## Concurrency / persistence

All state-changing and state-reading methods are synchronized on the service instance. This serializes operations and prevents two simultaneous enrollments from consuming the same final seat. It is intentionally a single-JVM strategy. A database-backed implementation should use a transaction and an appropriate row lock/optimistic version check around capacity and queue changes. A distributed deployment must not rely on Java intrinsic locks.

## Tradeoffs

The implementation favors a small, understandable service slice. LinkedHashMap gives uniqueness by learner ID and stable insertion order. The in-memory model is suitable for the assessment prototype, not production persistence. Prerequisite status is a simplified boolean rather than a call to an external academic system.
