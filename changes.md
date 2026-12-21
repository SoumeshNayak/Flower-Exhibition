# Changes log - Flower Exhibition backend

Keep one entry per change, newest at the bottom of each section.

**Author rule:** write `Claude` when Claude wrote the code or the change, and `Soumesh` when you wrote or changed it yourself. If Claude wrote it and you applied it, write `Claude (applied by Soumesh)`.

| Date | Author | Area | Change | Files |
|---|---|---|---|---|
| 2026-12-20 | Claude (applied by Soumesh) | Categories | Step 1: Category entity, repository, service, `GET /api/categories`, seed SQL (45 rows) | entity/Category, repository/CategoryRepository, server/CategoryService, controller/CategoryController, sql/categories-seed.sql |
| 2026-12-20 | Claude (applied by Soumesh) | Categories | Step 2: individual registration requires `categoryIds`, saved in `entry_categories` (API change) | entity/Entry, server/RegistrationService, controller/ParticipantController |
| 2026-12-20 | Claude (applied by Soumesh) | Categories | Step 3: organization order requires `categoryIds`, saved on Payment in `payment_categories` and copied to the entry by the webhook (API change) | entity/Payment, repository/PaymentRepository, server/PaymentService, server/PaymentWebhookService, controller/ParticipantController |
| 2026-12-20 | Claude (applied by Soumesh) | Categories | Step 4: admin assigns categories to judges (`judge_categories`). `PUT /api/admin/judges/categories` replaces a judge's whole set; `GET /api/admin/judges` now lists each judge's categories | entity/User, server/AdminService, controller/AdminController |
| 2026-12-20 | Claude (applied by Soumesh) | Categories | Step 5: judges see and score only tokens in their own categories (403 "This token is not in your categories" otherwise). New `GET /api/judge/tokens` | repository/EntryRepository, server/JudgeService, controller/JudgeController |
| 2026-12-20 | Claude (applied by Soumesh) | Categories | Step 6: winners per category. New `GET /api/admin/results/by-category` ranks tokens inside each category (equal averages share a rank); overall results unchanged | repository/ReviewRepository, server/AdminResultsService, controller/AdminController |
| 2026-12-21 | Claude (applied by Soumesh) | Admin tokens | Step 7: admin deletes a token. `DELETE /api/admin/tokens/{token}` removes the entry, its reviews and its categories. Participant and payment data stay | repository/ReviewRepository, server/AdminTokenService, controller/AdminTokenController |
| 2026-12-21 | Claude (applied by Soumesh) | Admin tokens | Step 8: admin edits a token's categories. `PUT /api/admin/tokens/{token}/categories` replaces the whole set (at least one category) | server/AdminTokenService, controller/AdminTokenController |
| 2026-12-21 | Soumesh | Categories | Step 9: added the 21 missing categories (classes E, K, L, M, N, O, P) so the list matches the frontend. Total is now 66 | sql/categories-seed-2.sql |
| 2026-12-21 | Claude (applied by Soumesh) | Judge scoring | Step 10: marks can be decimals in steps of 0.5 (0 to 10). `reviews.score` is now DOUBLE (SQL run by Soumesh) | entity/Review, controller/JudgeController, server/JudgeService |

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
