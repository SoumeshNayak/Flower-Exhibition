# Changes log - Flower Exhibition backend

Keep one entry per change, newest at the bottom of each section.

**Author rule:** write `Claude` when Claude wrote the code or the change, and `Soumesh` when you wrote or changed it yourself. If Claude wrote it and you applied it, write `Claude (applied by Soumesh)`.

| Date | Author | Area | Change | Files |
|---|---|---|---|---|

## Baseline: built before this log started (up to 2026-12-20)

| Author | Area | What was built |
|---|---|---|
| Claude (applied by Soumesh) | Setup | Spring Boot 3, MySQL, JPA, package layout, `application.yml` with secrets from environment variables |
| Claude (applied by Soumesh) | Login | Email OTP (hashed, 5 min expiry, 5 attempts), JWT with role, `loginAs` USER or JUDGE, admin from `app.admin-emails` |
| Claude (applied by Soumesh) | Security | `JwtAuthFilter`, role rules for `/api/participant`, `/api/judge`, `/api/admin`, 401 vs 403 JSON via `RestSecurityHandlers` |
| Claude (applied by Soumesh) | Errors | `GlobalExceptionHandler`, one JSON error shape |
| Claude (applied by Soumesh) | Admin | Approve, block and list judges; results with average, ranking and ties |
| Claude (applied by Soumesh) | Judge | Search token, score 0-10, edit own score, list own scores, DB re-check that the judge is still APPROVED |
| Claude (applied by Soumesh) | Individual | Registration, 4-digit token from entry id, PDF email, double-click retry |
| Claude (applied by Soumesh) | Organization | Razorpay order (amount = plantCount x fee, set by server), payment link, signed webhook, idempotent `markPaid`, token and email, status endpoint, one open payment per user |

## Planned: categories (not started)

| Step | What |
|---|---|
| 1 | `Category` entity, seed data, `GET /api/categories` |
| 2 | Token categories, individual registration with `categoryIds` |
| 3 | Organization flow: categories on `Payment`, copied to entry by webhook |
| 4 | Admin assigns categories to judges |
| 5 | Judge sees only matching tokens, overlap check on lookup and submit |
| 6 | Winners per category |

## Open items

- Confirm the table name for `Entry` (`plant_entries` in code, `entries` used in earlier SQL tests).
- Failed payment test (`payment.failed`) still to run.
- CORS for the React app.
- Second judge averaging test.
- Switch email to SES or SendGrid, then deployment.
