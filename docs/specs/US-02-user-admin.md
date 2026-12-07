# US-02 — User administration and system roles (#17)

**Story:** As an administrator, I want to create, edit and deactivate users and set their system role.
**Owner:** Amina (built) · Mohamed (spec written afterwards, TS-09) · **Sprint 1** · 5 pts · Epic E2 Identity & access

> Written in Sprint 3 from the issue, the code and its tests, so that every delivered story has a spec
> (TS-09, #83). It describes the behaviour as delivered.

## Scope
In: list, read, create and edit user accounts; the system role; deactivate and reactivate; the *Users* page
(table and form).
Out: project roles inside a team (US-04); a user changing their own password; deleting an account (history is
kept, an account is only deactivated).

## Data
| Field | Rule |
|---|---|
| `email` | required, a valid email, at most 254 characters, stored trimmed and in lower case, unique (any case) |
| `fullName` | required, at most 120 characters, trimmed |
| `password` | required on creation, 8–128 characters; optional on edit (blank keeps the current one); stored only as a BCrypt hash |
| `role` | required: `ADMIN`, `OPERATOR` or `FINANCE` (system role; project roles are separate) |
| `active` | `true` on creation; deactivation keeps the account and its history |

## API
| Method and path | Result |
|---|---|
| `GET /api/users` | `200`, every account |
| `GET /api/users/{id}` | `200`, or `404` |
| `POST /api/users` | `201`, the new active account |
| `PUT /api/users/{id}` | `200`, profile, role and optionally password |
| `PATCH /api/users/{id}/deactivate` · `/activate` | `200`, `active` changed |

## Who may do what
Every endpoint is for an administrator only (`@PreAuthorize("hasRole('ADMIN')")`). The *Users* menu item and route
are shown to an administrator only (US-06).

## Behaviour (acceptance criteria → tests)
| # | Given / when | Then | Tests |
|---|---|---|---|
| 1 | No token; a signed-in non-administrator | `401`; `403` on read and write | `UserApiIntegrationTest.unauthenticatedAndNonAdminCallsAreRefused` |
| 2 | Admin creates a user with a valid body | `201`, `active = true`, the role as given | `UserApiIntegrationTest.adminCanCreateEditDeactivateAndReactivateUsers` |
| 3 | Email `  Lina@AgileFlow.io ` | stored as `lina@agileflow.io`; the password only as a BCrypt hash | `AppUserTest.emailIsStoredTrimmedAndLowerCase`, `UserServiceTest.createUserHashesPasswordAndNormalizesEmail`, `AuthApiIntegrationTest.onlyTheBcryptHashIsStored` |
| 4 | Email already used, on create or on edit | `409`, field `email` | `UserApiIntegrationTest.adminCanCreateEditDeactivateAndReactivateUsers`, `UserServiceTest.updateUserRejectsEmailUsedByAnotherAccount` |
| 5 | Blank email, password and full name | `400` with the three fields | `UserApiIntegrationTest.adminCanCreateEditDeactivateAndReactivateUsers` |
| 6 | Edit with a password shorter than 8 characters | `400`, field `password` | `UserServiceTest.updateUserRejectsTooShortOptionalPassword` |
| 7 | Admin edits the full name and the role | `200`, both changed | `UserApiIntegrationTest.adminCanCreateEditDeactivateAndReactivateUsers`, `AppUserTest.updateProfileNormalizesEmailAndTrimsName` |
| 8 | A deactivated user signs in with the right password | `401`, the same message as a wrong password | `UserApiIntegrationTest.adminCanCreateEditDeactivateAndReactivateUsers`, `AuthServiceTest.deactivatedUserIsRefusedEvenWithTheRightPassword`, `AppUserTest.newUserCanLogInUntilDeactivated` |
| 9 | The admin deactivates their own account | `409` | `UserServiceTest.deactivateUserRejectsSelfDeactivation` |
| 10 | Reactivate | `200`, `active = true`, sign-in works again | `UserApiIntegrationTest.adminCanCreateEditDeactivateAndReactivateUsers` |
| 11 | *Users* page | table of accounts, create form, deactivate action; error with retry, empty state | `users-page.spec.ts` |
