# Application flow

This diagram shows the service workflow for one course offering. The implementation is in `CourseRegistrationService`.

## Enrollment flow

```mermaid
flowchart TD
    A["Learner submits enrollment request"] --> B{"Learner already enrolled or waitlisted?"}
    B -- Yes --> C["Return ALREADY_REGISTERED"]
    B -- No --> D{"Prerequisite satisfied?"}
    D -- No --> E["Return PREREQUISITE_NOT_MET"]
    D -- Yes --> F{"Available seat?"}
    F -- Yes --> G["Add learner to enrolled"]
    G --> H["Return ENROLLED"]
    F -- No --> I["Append learner to FIFO waitlist"]
    I --> J["Return WAITLISTED"]
```

## Drop and promotion flow

```mermaid
flowchart TD
    A["Learner submits drop request"] --> B{"Valid learner ID?"}
    B -- No --> C["Return INVALID_REQUEST"]
    B -- Yes --> D{"Currently enrolled?"}
    D -- No --> E["Return NOT_ENROLLED; state unchanged"]
    D -- Yes --> F["Remove learner from enrolled"]
    F --> G["Scan waitlist from oldest to newest"]
    G --> H{"Eligible learner found?"}
    H -- No --> I["Leave seat available"]
    I --> J["Return DROPPED_NO_PROMOTION"]
    H -- Yes --> K["Promote earliest eligible learner"]
    K --> L["Remove promoted learner from waitlist"]
    L --> M["Return DROPPED_AND_PROMOTED"]
```

## Ineligible learner policy

- A learner who does not satisfy the prerequisite at initial enrollment is rejected.
- If a learner already on the waitlist becomes ineligible, that learner is skipped during a promotion attempt but retained at the same position in the waitlist.
- The scan continues until the earliest eligible learner is found. If none is eligible, the seat remains open.

## State and concurrency

- `enrolled` and `waitlist` are insertion-ordered maps keyed by learner ID.
- The map keys prevent duplicate registration; waitlist insertion order provides FIFO behavior.
- Service operations that read or mutate shared registration state are synchronized on the service instance. This protects a single JVM instance; a multi-instance deployment would require transactional database coordination.

## Example

For capacity 2, if A and B are enrolled and C, D, E are waiting in that order, dropping A promotes C. The state becomes enrolled = [B, C] and waitlist = [D, E].
