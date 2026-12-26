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
| 2026-12-23 | Claude (applied by Soumesh) | Performance | Admin entry results: removed N+1 queries with an entity graph (entries load with participant and categories in one query) and ranking uses averages grouped by category | repository/EntryRepository, server/AdminEntryResultsService |
| 2026-12-23 | Claude (applied by Soumesh) | Logging | Logs are also written to `logs/app.log` with rotation (50 MB files, 7 days, 500 MB cap). SQL is logged through the logger (`org.hibernate.SQL`) in place of `show-sql`. `logs/` is git-ignored | resources/application.yml, .gitignore |
| 2026-12-23 | Claude (applied by Soumesh) | Testing | Added `loadtest/`: `load-all.mjs` (autocannon on all safe endpoints, prints error messages) and `security-checks.mjs` (about 55 single-request security and error-handling checks). Tokens come from environment variables | loadtest/package.json, loadtest/load-all.mjs, loadtest/security-checks.mjs, .gitignore |
| 2026-12-23 | Claude (applied by Soumesh) | Errors | Found by security-checks: wrong content type returned 500. Added handlers: 415 for unsupported content type, 400 for a wrong-type value (for example text in a numeric id) and a missing parameter. Fixed the token test data in security-checks.mjs and added 2 checks | exception/GlobalExceptionHandler, loadtest/security-checks.mjs |
| 2026-12-23 | Claude (applied by Soumesh) | Performance | Admin registrations list: removed N+1 queries (entity graph for participant and categories, paid amounts loaded in one query). Experiment: `server.tomcat.max-keep-alive-requests: -1` to check the ECONNRESET errors seen in the load test | server/RegistrationQueryService, repository/PaymentRepository, resources/application.yml |
| 2026-12-23 | Claude (applied by Soumesh) | Concurrency | Judge scoring: when two saves create the same mark at the same moment, the second now retries once and updates the row instead of returning a conflict (found by the concurrent write test: 9 failures). Judge entries and judge reviews now load categories, entries and marks in one query each. | `JudgeService.java`, `EntryRepository.java`, `ReviewRepository.java` |
| 2026-12-24 | Claude (applied by Soumesh) | Testing | Added `webhook-check.mjs` (same signed webhook sent 21 times: one PAID, one participant, one entry, one email) and `order-double-click.mjs`. | `loadtest/webhook-check.mjs`, `loadtest/order-double-click.mjs` |
| 2026-12-24 | Claude (applied by Soumesh) | Concurrency | Organization order creation: a double-click created 5 Razorpay orders (found by the test). `createOrder` now runs in a transaction and locks the user row first, so a second click waits and gets the same order. | `PaymentService.java`, `UserRepository.java` |
| 2026-12-24 | Claude (applied by Soumesh) | Repository | Frontend moved to its own repository (Flower-Exhibition-Frontend). It is no longer tracked in this repo; `frontend/` is git-ignored and the README points to the new repo. | `.gitignore`, `README.md`, `frontend/` (untracked) |
| 2026-12-24 | Claude (applied by Soumesh) | Testing | Added `register-double-click.mjs` (5 simultaneous individual registrations: one entry, one email; 4 duplicate-key errors were handled by the retry in the controller). No code change needed. | `loadtest/register-double-click.mjs` |
| 2026-12-24 | Claude (applied by Soumesh) | Security | OTP request rate limit: 60 seconds between requests for the same email, 5 per email per hour, 20 per visitor IP per hour (429 when exceeded). Counts are kept in memory. Added `server.forward-headers-strategy: native` so the real visitor IP is used behind the AWS load balancer. | `OtpRateLimiter.java`, `AuthController.java`, `application.yml` |
| 2026-12-25 | Claude (applied by Soumesh) | Security | OTP limit: removed the per-IP rule (visitors share one address on venue Wi-Fi and behind CloudFront, so real users were blocked after 20 requests). Added a whole-site cap of 3000 OTP requests per hour. Per-email rules unchanged. Removed `forward-headers-strategy`. | `OtpRateLimiter.java`, `AuthController.java`, `application.yml`, `loadtest/otp-limit-check.mjs` |
| 2026-12-27 | Claude (applied by Soumesh) | Feature | WhatsApp login step 1: added an optional unique `phone` (10 digits) to `User`, and `UserRepository.findByPhone`. No behaviour change yet. | `User.java`, `UserRepository.java` |
| 2026-12-27 | Claude (applied by Soumesh) | Feature | WhatsApp login step 2: new `WhatsAppService` (`sendOtp`, `sendToken`) with log-only mode when `app.whatsapp.enabled=false` (default). Not called yet. | `WhatsAppService.java`, `application.yml` |
| 2026-12-27 | Claude (applied by Soumesh) | Feature | WhatsApp login step 3: request-otp and verify-otp accept `phone` (10 digits) instead of `email`. A phone maps to the user's email, or a placeholder `<phone>@phone.local` for a new phone user; the OTP goes through `WhatsAppService`. Judge login by phone is refused; emails ending `@phone.local` are refused. | `RequestOtpRequest.java`, `VerifyOtpRequest.java`, `AuthService.java`, `OtpService.java`, `AuthController.java` |
| 2026-12-27 | Claude (applied by Soumesh) | Test | Added `loadtest/phone-login-check.mjs`: 9 refusal checks for phone login (judge by phone, fake `@phone.local` email, both/neither, bad phone, verify without OTP, old email flow). No OTP or WhatsApp message is sent. | `loadtest/phone-login-check.mjs` |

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
