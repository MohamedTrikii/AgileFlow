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

## Step 2 — Design (OOA / OOD)

### Domain first
- Use the **domain vocabulary** from the backlog in class, method and endpoint names (`Project`, `Planning`, `Sprint`, `WorkItem`, `markReady()`, `start()`).
- **Who knows, who decides, who acts**: a business rule lives in the object that holds the information it needs. Invariants are enforced by the entity or the domain service that owns them, never only in the controller or only in the frontend.
  - Example: "end date ≥ start date", "a Done item cannot change", "load ≤ capacity to start a sprint" belong to `Project`, `WorkItem`, `Sprint`.
- **One rule, one place** (single source of truth). The frontend may repeat a validation for user comfort, but the backend is the authority; constants such as limits and patterns are defined once per side.

### Layers and dependencies
```
<feature>/api            → controller + DTOs (HTTP only: no business rule)
<feature>/application    → use cases, transactions, mapping entity ↔ DTO
<feature>/domain         → entities, enums, invariants, domain operations
<feature>/infrastructure → Spring Data repositories, external adapters
common/                  → cross-cutting: config, error handling, security
```
- Dependencies point **inwards**: `api → application → domain`; `infrastructure` implements what `application` needs. The domain never imports Spring MVC or a DTO.
- Entities never leave the application layer; the API speaks DTOs only.
- Features don't reach into another feature's repository; they call its service.
- Frontend: `core/` (API, auth, interceptors), `shared/` (reusable UI), `features/<feature>/` (pages, services, models). A component doesn't call `HttpClient` directly; it goes through a feature service.

### Measure the design (the 5 measures)
| Measure | Question to ask in review |
|---|---|
| Cohesion | Does this class have one clear reason to change? |
| Coupling | If I change a table column, how many files change? (Target: entity, migration, mapping.) |
| Sufficiency | Can the design run every scenario of the story? |
| Completeness | Does each public operation handle all its announced results (success, refusal, limit)? |
| Primitiveness | Does each operation do one domain action, without unrelated side effects? |

### Symptoms → remedy (diagnose before treating)
| Symptom | Evidence in review | Remedy |
|---|---|---|
| Rigidity | A small change touches many files | Move the rule to one owner (SRP) |
| Fragility | A local change breaks a distant test | Separate responsibilities; test observable results |
| Immobility | Reusing a rule drags in controllers or JDBC | Depend on an abstraction (DIP / Repository) |
| Viscosity | The clean path is longer than the hack | Make the extension point easy (OCP) |
| Needless complexity | Interfaces, factories, plug-ins with a single use | Delete them: smallest design that meets today's need |
| Needless repetition | Same constant or condition in several places | Centralise the rule |
| Opacity | `if (t < 15 && !o)` | Name the domain action: `sprint.canStart()` |

**SOLID and patterns are remedies, not defaults.** Introduce Strategy, Observer, Factory, etc. only when a symptom is observed and written in the PR description. Spring Data repositories are our Repository pattern; don't wrap them in another layer "just in case".

## Step 3 — Clean code

### Naming
- Intention-revealing names, in English, from the domain: `remainingHours`, not `rh`; `startSprint()`, not `process()`.
- Booleans read as questions: `isLate()`, `canStart()`, `hasCapacityFor()`.
- Java: `PascalCase` classes, `camelCase` methods/fields, `UPPER_SNAKE_CASE` constants. Angular: kebab-case files, `PascalCase` classes, signals named after the value (`projects`, `loading`), not `projects$Signal`.

### Functions and classes
- A function does one thing at one level of abstraction; aim for ≤ 20 lines, ≤ 3 parameters (otherwise a record / DTO).
- No flag arguments that switch behaviour (`save(project, true)`): write two methods.
- Prefer immutable data: Java `record` for DTOs, `final` fields, `List.copyOf`; TypeScript `readonly`.
- Guard clauses instead of deep nesting.
- No magic numbers or strings: named constants (`MAX_NAME_LENGTH = 120`), enums for states.

### Comments and dead code
- Comments explain **why**, never **what** the code already says. Public API (controllers, services) has a one-line Javadoc/TSDoc.
- No commented-out code, no `System.out`, no `console.log`, no unused imports (lint fails on them). `TODO` only with an issue number: `// TODO(#42): …`.

### Formatting and tooling (enforced by CI)
- Backend: 4 spaces, max line 120, imports without wildcards. `./mvnw verify` must be green with no compiler warnings introduced.
- Frontend: Prettier (`npm run format`), ESLint (`npm run lint`), TypeScript `strict`, no `any` (use `unknown` and narrow it).
- `.editorconfig` at the root: UTF-8, LF line endings.

## Step 4 — Errors

### Backend contract
- Every error response has the same JSON body (`ApiError`): `timestamp, status, error, message, path, fieldErrors[]`, produced only by `GlobalExceptionHandler`.
- Status codes:

| Case | Status | Exception |
|---|---|---|
| Bean Validation on the request body | 400 + `fieldErrors` | `MethodArgumentNotValidException` |
| Business rule broken by the input | 400 (field when known) | `BusinessRuleException` |
| Not authenticated / not allowed | 401 / 403 | Spring Security |
| Resource not found | 404 | `NotFoundException` |
| State conflict (duplicate key, rule on the current state: sprint already active, item Done) | 409 | `ConflictException` |
| Anything unexpected | 500, generic message | logged with stack trace |

- Messages are written for the user ("A project with key AGF already exists"), never a stack trace, SQL or class name.
- Throw domain exceptions from the domain/application layer; controllers don't contain `try/catch`.
- Never swallow an exception (`catch (Exception e) {}`); either handle it meaningfully or let it propagate.
- Validate at the boundary (DTO annotations) **and** enforce invariants in the domain; the database constraints (`NOT NULL`, `UNIQUE`, `CHECK`, `FK`) are the last line of defence.

### Logging
- SLF4J only. `ERROR` = unexpected failure (with stack trace, once, in the handler); `WARN` = handled anomaly; `INFO` = business events (sprint started); `DEBUG` = diagnostics.
- Never log passwords, tokens, full request bodies with personal data, or secrets.

### Frontend
- Every page that loads data has the three states: **loading**, **error (message + Retry)**, **empty (with a call to action)**.
- Backend `fieldErrors` are shown on the matching form fields; other errors in a banner or snackbar.
- Unreachable server (status 0) shows a clear "cannot reach the server" message.

## Step 5 — Tests

### What to test
- **Completeness**: for each public operation with a rule, test the success case, every refusal case and the limit case. Example (start a sprint): load < capacity → started; load = capacity → started (limit); load > capacity → 409 with the gap; another sprint active → 409; not the team lead → 403.
- Each **acceptance criterion** of the issue maps to at least one automated test (unit, integration or component).
- A bug fix starts with a failing test that reproduces it.

### Test pyramid
| Level | Backend | Frontend | When |
|---|---|---|---|
| Unit | JUnit 5 + Mockito / AssertJ on domain and services | Vitest on services, pipes, pure functions | Every business rule |
| Integration | `@SpringBootTest` + **Testcontainers PostgreSQL** (real Flyway migrations, never H2) | Component tests with TestBed + `HttpTestingController` | Every endpoint: success + main errors |
| End-to-end | Manual scenario checklist on `docker compose up` (TS-08) | | Before the sprint review |

### How
- Test names describe behaviour: `startRejectsLoadAboveCapacity()`, `it('shows a 409 from the server on the key field')`.
- Arrange / Act / Assert, one behaviour per test, no logic (`if`, loops) in tests.
- Tests are independent: each cleans its data; no order dependency.
- Assert observable results (HTTP status + body, saved state), not private implementation details.
- No `@Disabled` / `.skip` merged without an issue number.
- CI must be green before merge; a red `main` is fixed before any new work.
