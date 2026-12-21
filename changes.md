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
| 2026-12-21 | Claude (applied by Soumesh) | Judge scoring | Step 11: marks per entry (token + category). `POST /api/judge/reviews` now needs `categoryId`. New `GET /api/judge/entries` and `GET /api/judge/me`. Old `GET /api/judge/tokens` removed. `reviews` table recreated (SQL run by Soumesh) | entity/Review, entity/User, repository/ReviewRepository, server/JudgeService, controller/JudgeController |
| 2026-12-21 | Claude (applied by Soumesh) | Auth and CORS | Step 12: CORS for the React app (`app.cors.allowed-origins`). Admin can log in on the Individual button | config/SecurityConfig, server/AuthService, resources/application.yml |
| 2026-12-21 | Claude (applied by Soumesh) | Registration | Step 13: form details (name, contact person, mobile, telephone, address, declaration) stored on participants and payments. `GET /api/participant/me`. Individual and organization requests take those fields | entity/Participant, entity/Payment, server/RegistrationService, server/PaymentService, server/PaymentWebhookService, server/RegistrationQueryService, controller/ParticipantController |
| 2026-12-21 | Claude (applied by Soumesh) | Admin judges | Step 14: judge id and name, duplicate judge check (409), remove judge, assign categories by id, `GET /api/admin/stats` | server/AdminService, server/AdminStatsService, controller/AdminController, controller/AdminStatsController, repository/UserRepository, repository/EntryRepository, repository/ReviewRepository |
| 2026-12-21 | Claude (applied by Soumesh) | Admin registrations | Step 15: `GET /api/admin/registrations`, edit `PUT /api/admin/registrations/{token}`. Deleting an institution also frees it to register again. Removing a category deletes its marks | server/AdminTokenService, controller/AdminRegistrationController, repository/ReviewRepository |
| 2026-12-21 | Claude (applied by Soumesh) | Results | Step 16: `GET /api/admin/results/entries` (per entry, with each judge's marks and rank). By-category results count only that category's marks | server/AdminEntryResultsService, controller/AdminEntryResultsController, repository/ReviewRepository |
| 2026-12-21 | Claude (applied by Soumesh) | Testing | Postman collection for judge scoring (15 requests with automatic checks) | postman/flower-exhibition.postman_collection.json |
| 2026-12-21 | Claude (applied by Soumesh) | Repo | Added the React frontend under `frontend/` (copy of C:\plant, UI unchanged). `node_modules`, `dist` and `.env` are git-ignored, `.env.example` added | frontend/, .gitignore, README.md |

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

## Done: categories (Steps 1 to 6)

Category list, categories on registration, categories on payment, judge categories, judge sees only matching tokens, winners per category.

## Open items

- Second judge averaging test.
- Load test and the full Postman test collection.
- Switch email to SES or SendGrid, then deployment (cloud still to be chosen).
