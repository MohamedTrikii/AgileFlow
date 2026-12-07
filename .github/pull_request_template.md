## Linked issue
Closes #

## What changed
-

## How to test
1. `docker compose up -d --build`
2.

## Screenshots
<!-- Required for any UI change. Delete this section otherwise. -->

## Checklist — the six steps, in order ([standards](../docs/engineering-standards.md))
- [ ] **1. Agile & specification**: every acceptance criterion of the issue is met and checked on `docker compose up`; the spec in `docs/specs/` names a test per criterion and `docs/traceability.md` has the item's row (CI: *Requirements traceability*)
- [ ] **2. Design**: rules live in the object that owns them; no needless abstraction; layers respected (api → application → domain)
- [ ] **3. Clean code**: domain names, small functions, no magic values, no dead code; lint and format pass
- [ ] **4. Errors**: `ApiError` contract and right status codes; UI has loading / error / empty states
- [ ] **5. Tests**: success, refusal and limit cases tested; each acceptance criterion has a test; CI green
- [ ] **6. Security**: server-side validation and authorisation; no secret committed; nothing sensitive logged or returned
- [ ] Every commit follows Conventional Commits, references the issue and has its `Step: n/6` trailer
- [ ] Swagger updated (if the API changed)
- [ ] Reviewed and approved by another member (never the author)
