# Course Registration Assessment

A Java 17 in-memory course registration service demonstrating enrollment, capacity management, duplicate prevention, prerequisite validation, FIFO waitlist promotion, safe drops, and concurrent access control.

## Requirements
- Java 17+
- Maven 3.9+

## Run tests
```bash
mvn test
```

## Project behavior
- Learners with satisfied prerequisites enroll while seats remain.
- When the offering is full, eligible learners join a FIFO waitlist.
- Duplicate enrollment is rejected.
- Dropping an enrolled learner frees a seat and promotes the earliest eligible waitlisted learner.
- Ineligible waitlisted learners are skipped but retained in their original queue position; they can be promoted if they become eligible before a later seat opens.
- Invalid and repeated drops do not change enrollment state.
- Public state-changing operations are synchronized to protect the in-memory offering from concurrent updates.

## Documentation
- [Application flow diagrams](docs/application-flow.md) – enrollment, dropping, FIFO promotion, and the ineligible-learner policy.
- [Design specification](DESIGN.md) – service boundary, invariants, concurrency, and tradeoffs.
- [AI usage record](AI-USE.md) – prompts, decisions, and verification notes.
