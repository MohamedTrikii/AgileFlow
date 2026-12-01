# AgileFlow — Engineering standards

These are the rules every PR follows. They apply the course *Conception agile de solutions d’entreprise* (2026–2027) to our stack, as **six steps in a fixed order**:

| Step | Name | Question |
|---|---|---|
| 1 | Agile approach and specification | What value, which acceptance criteria? |
| 2 | Design | Who knows, who decides, who acts? Is the structure good? |
| 3 | Clean code | Can a new reader understand it? |
| 4 | Errors | Does every failure give a clear, consistent answer? |
| 5 | Tests | Are success, refusal and limit cases proven? |
| 6 | Security | Can it be abused? |

Work on an issue follows this order, and **every commit says which step it belongs to** (see *Git, commits and review*). The reviewer checks the steps in the same order; the PR template links here.

> Three rules sum it up: **diagnose before treating** · **keep the smallest design that meets the current need** · **a minimum scope never means minimum quality**.

---

## Step 1 — Agile approach and specification

| Rule | In practice |
|---|---|
| Deliver working increments | Each sprint ends with something that runs on `docker compose up` and is demoed at the review. No "almost done" branches carried over silently. |
| Small batches | One issue = one branch = one PR. A PR should be reviewable in under 30 minutes; split it otherwise. |
| Feedback early | Open the PR as soon as one acceptance criterion works (draft PR), not at the end of the sprint. |
| Planning is continuous | The plan may change at Planning / Review; the backlog order (by value) is the reference, not the original list. |
| MVP ≠ low quality | R1 is a production release: security, data integrity, error handling and tests are never cut to save time. Cut **scope**, not quality. |
| Retrospective actions | Each retrospective produces at most 3 actions, each with an owner and an issue. |

### From requirement to code (spec-driven)

Follow the loop **Analyse → Specify → Implement → Evaluate → Refine**.

1. **Analyse**: before coding, re-read the issue. Unclear rule → ask the PO or the lead; never decide a business rule alone in code.
2. **Specify**: every user story has testable acceptance criteria (Definition of Ready). Each criterion covers the success case **and** the refusal / limit cases.
3. **Implement** the smallest design that satisfies the criteria.
4. **Evaluate**: each acceptance criterion maps to at least one automated test. Tick a criterion in the issue only after you have verified it.
5. **Refine**: if the spec was wrong, update the issue first, then the code.

**AI-assisted code** follows the same gate: give the tool the issue and its acceptance criteria as context, and review everything it produces against them, beyond the happy path (missing cases, rules, security, unwanted assumptions). Code that "seems to work" is not validated code. The author is responsible for every line of their PR.
