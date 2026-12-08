# Specification template

Copy this to a new file in `docs/specs/` and fill it in. The first six blocks are the format you
used on Day 5. The last three are required by this project.

Delete the guidance in italics as you go.

---

**Purpose:**

*One paragraph. What this feature is for and who uses it. Not how it is built.*

---

**Conventions and notes**

*Anything that applies across every endpoint below: base path, date and money formats, how
identifiers are formed, what a caller can assume.*

---

**Error response shape**

*The exact JSON body an error returns, with an example. Match what this codebase already does — go
and look before you write this.*

---

**API Endpoints (summary table)**

| Method | Path | Request body | Response body | Status codes / Error codes |
|---|---|---|---|---|
| | | | | |

*Every endpoint. Every status code it can return, with the error code that goes with it.*

---

**Detailed endpoint behavior**

*Per endpoint, numbered steps: what is validated, in what order, what is persisted, what is
returned, and what happens when each rule is broken. Enough that someone could implement it
without asking you a question.*

---

**Out of scope**

*What you are deliberately not building, and why. This protects you.*

---

**Acceptance Criteria**

*Numbered `AC-01`, `AC-02`… Each one Given / When / Then. Each one independently checkable by a
single test. If you cannot see how to test it, it is not written specifically enough yet.*

- **AC-01** — Given … When … Then …

---

**Assumptions & Open Questions**

*Every place the brief did not tell you enough.*

*For an assumption: what you assumed, and why it is safe to proceed on it.*

*For an open question: what you need to know, who can answer it, and what you have done in the
meantime. Include anything the brief asked for that you have concluded cannot or should not be
built — say why.*

*This section is graded. An empty one means you did not read the brief critically.*

| # | Item from the brief | Assumption / Question | Why, and what I did |
|---|---|---|---|
| | | | |

---

**Traceability**

*Every acceptance criterion, and the test that proves it. Fill the test column in as you write the
tests in Task 7.*

| AC | Test |
|---|---|
| AC-01 | |
